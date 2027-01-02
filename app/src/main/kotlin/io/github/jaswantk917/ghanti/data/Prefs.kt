package io.github.jaswantk917.ghanti.data

import android.content.Context
import android.os.Build
import io.github.jaswantk917.ghanti.signals.DeliveryRules
import io.github.jaswantk917.ghanti.signals.ScreenSettings
import io.github.jaswantk917.ghanti.ui.theme.Palette
import io.github.jaswantk917.ghanti.ui.incall.Picks
import io.github.jaswantk917.sheet.AppFont
import io.github.jaswantk917.sheet.DarkMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class Settings(
    val screen: ScreenSettings = ScreenSettings(),
    /** progressive blur under the bars; heavy for Mali GPUs, so on by default only on Pixels */
    val blur: Boolean = Build.MANUFACTURER.equals("Google", ignoreCase = true),
    val palette: Palette = Palette.Ghanti,
    val darkMode: DarkMode = DarkMode.SYSTEM,
    val amoled: Boolean = false,
    val font: AppFont = AppFont.BOLD,
    /** a firm pulse when the other side picks up, a soft one when the call ends */
    val callBuzz: Boolean = true,
    /** which calls Tring Recorder starts on by itself once they connect */
    val autoRecord: AutoRecord = AutoRecord.Off,
    /** the whole call screen's look; Photo only shows for a contact whose own photo is sharp enough */
    val callStyle: CallStyle = CallStyle.Photo,
    /** hide delivery and ride calls from default Recents once they're older than two hours */
    val hideOldDeliveries: Boolean = false,
    /** prefer WhatsApp voice calls by default (falls back to cellular for non-WhatsApp or short/emergency numbers) */
    val whatsAppMode: Boolean = false,
)

enum class CallStyle { Classic, Photo }

enum class AutoRecord {
    Off, Chosen, Strangers, Everyone;

    /**
     * Whether a call records by itself once it connects. A person's own rule ([rules], by the last 10 digits of their
     * number) beats the setting; [Chosen] is the people set to Always and no one else.
     */
    fun wants(number: String, isContact: Boolean, rules: Map<String, RecordRule>): Boolean {
        val rule = number.takeIf { it.isNotBlank() }?.let { rules[DeliveryRules.last10(it)] }
        if (rule != null) return rule == RecordRule.Always
        return when (this) {
            Off, Chosen -> false
            Strangers -> !isContact
            Everyone -> true
        }
    }
}

/** what a person's card says about recording their calls; no rule follows the setting */
enum class RecordRule { Always, Never }

/** what the record choice on a card needs: everyone's rules and the setting they fall back on */
class RecordChoice(val rules: Map<String, RecordRule>, val mode: AutoRecord)

object RecordRules {
    /**
     * The people switched on under "People I pick" before rules: Always, unless they already have a rule. Only while
     * that's the setting: under any other, the old list recorded no one, so it's dropped rather than starting to.
     */
    fun migrate(old: Set<String>, current: Map<String, RecordRule>, mode: AutoRecord): Map<String, RecordRule> =
        if (mode != AutoRecord.Chosen) current else old.filter { it.isNotEmpty() }.associateWith { RecordRule.Always } + current
}

class Prefs(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = context.getSharedPreferences("ghanti_settings", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(read())
    val settings: StateFlow<Settings> = state

    /** contact id to the number a favourite's tap calls, when they have more than one */
    private val usualPrefs = context.getSharedPreferences("ghanti_usual_numbers", Context.MODE_PRIVATE)
    private val usualState = MutableStateFlow(usualPrefs.all.mapNotNull { (k, v) -> k.toLongOrNull()?.let { id -> (v as? String)?.let { id to it } } }.toMap())
    val usual: StateFlow<Map<Long, String>> = usualState

    /** the last 10 digits of a number to that person's rule: Always or Never; anyone else follows the setting */
    private val rulePrefs = context.getSharedPreferences("ghanti_record_rules", Context.MODE_PRIVATE)
    private val ruleState = MutableStateFlow(readRules(context))
    val recordRules: StateFlow<Map<String, RecordRule>> = ruleState

    private fun readRules(context: Context): Map<String, RecordRule> {
        val saved = rulePrefs.all.mapNotNull { (key, value) -> RecordRule.entries.firstOrNull { it.name == value }?.let { key to it } }.toMap()
        // once: the people switched on before rules came in
        val old = context.getSharedPreferences("ghanti_record_numbers", Context.MODE_PRIVATE)
        val chosen = old.getStringSet("numbers", null).orEmpty()
        if (chosen.isEmpty()) return saved
        val rules = RecordRules.migrate(chosen, saved, state.value.autoRecord)
        rulePrefs.edit().apply { rules.forEach { (key, rule) -> putString(key, rule.name) } }.apply()
        old.edit().clear().apply()
        return rules
    }

    /** null: back to following the setting */
    fun setRecordRule(numbers: List<String>, rule: RecordRule?) {
        val keys = numbers.map(DeliveryRules::last10).filter { it.isNotEmpty() }
        val next = if (rule == null) ruleState.value - keys.toSet() else ruleState.value + keys.associateWith { rule }
        rulePrefs.edit().apply { keys.forEach { if (rule == null) remove(it) else putString(it, rule.name) } }.apply()
        ruleState.value = next
    }

    /** the last 10 digits of a number to that person's ignore rule: Always or a recurring Schedule */
    private val ignorePrefs = context.getSharedPreferences("ghanti_ignore_rules", Context.MODE_PRIVATE)
    private val ignoreState = MutableStateFlow(
        ignorePrefs.all.mapNotNull { (key, value) -> IgnoreRules.decode(value as? String)?.let { key to it } }.toMap(),
    )
    val ignoreRules: StateFlow<Map<String, IgnoreRule>> = ignoreState

    /** null: their calls ring as usual again */
    fun setIgnoreRule(numbers: List<String>, rule: IgnoreRule?) {
        val keys = numbers.map(DeliveryRules::last10).filter { it.isNotEmpty() }
        val next = if (rule == null) ignoreState.value - keys.toSet() else ignoreState.value + keys.associateWith { rule }
        ignorePrefs.edit().apply {
            val encoded = rule?.let(IgnoreRules::encode)
            keys.forEach { if (encoded == null) remove(it) else putString(it, encoded) }
        }.apply()
        ignoreState.value = next
    }

    /** the last 10 digits of each number you said not to suggest above Recents */
    private val hiddenFacePrefs = context.getSharedPreferences("ghanti_hidden_faces", Context.MODE_PRIVATE)
    private val hiddenFaceState = MutableStateFlow(hiddenFacePrefs.getStringSet("numbers", null).orEmpty().toSet())
    val hiddenFaces: StateFlow<Set<String>> = hiddenFaceState

    fun setFaceHidden(number: String, hidden: Boolean) {
        val key = DeliveryRules.last10(number)
        val next = if (hidden) hiddenFaceState.value + key else hiddenFaceState.value - key
        hiddenFacePrefs.edit().putStringSet("numbers", next).apply()
        hiddenFaceState.value = next
    }

    /** the last 10 digits of each number a quick tap calls on WhatsApp instead (the contact card's "Call on WhatsApp") */
    private val whatsAppPrefs = context.getSharedPreferences("ghanti_whatsapp_numbers", Context.MODE_PRIVATE)
    private val whatsAppState = MutableStateFlow(whatsAppPrefs.getStringSet("numbers", null).orEmpty().toSet())
    val whatsAppNumbers: StateFlow<Set<String>> = whatsAppState

    fun setCallOnWhatsApp(numbers: List<String>, on: Boolean) {
        val keys = numbers.map(DeliveryRules::last10).filter { it.isNotEmpty() }
        val next = if (on) whatsAppState.value + keys else whatsAppState.value - keys.toSet()
        whatsAppPrefs.edit().putStringSet("numbers", next).apply()
        whatsAppState.value = next
    }

    /** contact id to the picture they show without a photo (a Picks key), picked on their card */
    private val picturePrefs = context.getSharedPreferences("ghanti_pictures", Context.MODE_PRIVATE)
    private val pictureState = MutableStateFlow(picturePrefs.all.mapNotNull { (k, v) -> k.toLongOrNull()?.let { id -> (v as? String)?.let { id to it } } }.toMap())
    val pictures: StateFlow<Map<Long, String>> = pictureState

    /** null goes back to their initial */
    fun setPicture(contactId: Long, key: String?) {
        // the photo it replaces isn't needed any more
        pictureState.value[contactId]?.takeIf { it != key }?.let { Picks.deletePhoto(appContext, it) }
        picturePrefs.edit().apply { if (key == null) remove(contactId.toString()) else putString(contactId.toString(), key) }.apply()
        pictureState.value = if (key == null) pictureState.value - contactId else pictureState.value + (contactId to key)
    }

    /** "expecting a new number": strangers ring out loud until [until]; [hours] is the length you picked */
    data class StrangersRing(val until: Long = 0L, val hours: Int = 0) {
        fun on(now: Long) = until > now
    }

    private val strangersState = MutableStateFlow(StrangersRing(prefs.getLong("strangers_ring_until", 0L), prefs.getInt("strangers_ring_hours", 0)))
    val strangersRing: StateFlow<StrangersRing> = strangersState

    private val expectingSwipeHintState = MutableStateFlow(prefs.getBoolean("hint_expecting_swipe_seen", false))
    val hintExpectingSwipeSeen: StateFlow<Boolean> = expectingSwipeHintState

    fun markExpectingSwipeHintSeen() {
        if (expectingSwipeHintState.value) return
        prefs.edit().putBoolean("hint_expecting_swipe_seen", true).apply()
        expectingSwipeHintState.value = true
    }

    fun setStrangersRing(next: StrangersRing) {
        prefs.edit().putLong("strangers_ring_until", next.until).putInt("strangers_ring_hours", next.hours).apply()
        strangersState.value = next
    }

    fun setUsual(contactId: Long, number: String?) {
        usualPrefs.edit().apply { if (number == null) remove(contactId.toString()) else putString(contactId.toString(), number) }.apply()
        usualState.value = if (number == null) usualState.value - contactId else usualState.value + (contactId to number)
    }

    private fun read() = Settings(
        screen = ScreenSettings(
            silenceUnknown = prefs.getBoolean("silence_unknown", true),
            letDeliveries = prefs.getBoolean("let_deliveries", true),
            repeatCallers = prefs.getBoolean("repeat_callers", true),
        ),
        blur = prefs.getBoolean("blur", Settings().blur),
        palette = Palette.entries.firstOrNull { it.name == prefs.getString("palette", null) } ?: Palette.Ghanti,
        darkMode = DarkMode.entries.firstOrNull { it.name == prefs.getString("dark_mode", null) } ?: DarkMode.SYSTEM,
        amoled = prefs.getBoolean("amoled", false),
        font = AppFont.entries.firstOrNull { it.name == prefs.getString("font", null) } ?: AppFont.BOLD,
        callBuzz = prefs.getBoolean("call_buzz", true),
        autoRecord = AutoRecord.entries.firstOrNull { it.name == prefs.getString("auto_record", null) } ?: AutoRecord.Off,
        callStyle = CallStyle.entries.firstOrNull { it.name == prefs.getString("call_style", null) } ?: CallStyle.Photo,
        hideOldDeliveries = prefs.getBoolean("hide_old_deliveries", false),
        whatsAppMode = prefs.getBoolean("whatsapp_mode", false),
    )

    fun update(change: (Settings) -> Settings) {
        val next = change(state.value)
        prefs.edit()
            .putBoolean("silence_unknown", next.screen.silenceUnknown)
            .putBoolean("let_deliveries", next.screen.letDeliveries)
            .putBoolean("repeat_callers", next.screen.repeatCallers)
            .putBoolean("blur", next.blur)
            .putString("palette", next.palette.name)
            .putString("dark_mode", next.darkMode.name)
            .putBoolean("amoled", next.amoled)
            .putString("font", next.font.name)
            .putBoolean("call_buzz", next.callBuzz)
            .putString("auto_record", next.autoRecord.name)
            .putString("call_style", next.callStyle.name)
            .putBoolean("hide_old_deliveries", next.hideOldDeliveries)
            .putBoolean("whatsapp_mode", next.whatsAppMode)
            .apply()
        state.value = next
    }
}
