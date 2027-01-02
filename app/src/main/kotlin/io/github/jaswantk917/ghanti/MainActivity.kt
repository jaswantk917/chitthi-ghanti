package io.github.jaswantk917.ghanti

import io.github.jaswantk917.ghanti.ui.home.ContactCard
import io.github.jaswantk917.ghanti.data.rememberPictures
import io.github.jaswantk917.ghanti.data.LocalPictures
import io.github.jaswantk917.ghanti.data.WhatsApp
import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.app.role.RoleManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.ContentUris
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.ContactsContract
import android.provider.Settings
import android.telecom.TelecomManager
import android.telephony.TelephonyManager
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.lifecycleScope
import io.github.jaswantk917.block.SystemBlocks
import io.github.jaswantk917.ghanti.data.AutoRecord
import io.github.jaswantk917.ghanti.data.IgnoreRule
import io.github.jaswantk917.ghanti.data.RecordRule
import io.github.jaswantk917.ghanti.data.RecordChoice
import io.github.jaswantk917.ghanti.data.FullPhotos
import io.github.jaswantk917.ghanti.data.Home
import io.github.jaswantk917.ghanti.data.RecentRow
import io.github.jaswantk917.ghanti.data.Recents
import io.github.jaswantk917.ghanti.data.SpecialCode
import io.github.jaswantk917.ghanti.incall.Calls
import io.github.jaswantk917.ghanti.incall.MissedCallReminder
import io.github.jaswantk917.ghanti.incall.Recorder
import io.github.jaswantk917.ghanti.incall.ScreenHandoff
import io.github.jaswantk917.ghanti.signals.DeliveryListener
import io.github.jaswantk917.ghanti.signals.DeliveryRules
import io.github.jaswantk917.ghanti.signals.Signal
import io.github.jaswantk917.ghanti.signals.StrangersRing
import io.github.jaswantk917.ghanti.signals.Strength
import io.github.jaswantk917.ghanti.ui.home.ExpectingSheet
import io.github.jaswantk917.ghanti.ui.home.GhantiOnboardingState
import io.github.jaswantk917.ghanti.ui.home.GhantiWelcome
import io.github.jaswantk917.ghanti.ui.home.HomeActions
import io.github.jaswantk917.ghanti.ui.home.HomeScreen
import io.github.jaswantk917.ghanti.ui.home.ImeiSheet
import io.github.jaswantk917.ghanti.ui.home.KeypadSheet
import io.github.jaswantk917.ghanti.ui.home.SettingsSheet
import io.github.jaswantk917.ghanti.ui.home.Setup
import io.github.jaswantk917.ghanti.ui.theme.GhantiTheme
import io.github.jaswantk917.ghanti.ui.util.Haptic
import io.github.jaswantk917.ghanti.ui.util.LocalBlur
import io.github.jaswantk917.ghanti.ui.util.rememberHaptics
import io.github.jaswantk917.sheet.SaveNumberChoice
import io.github.jaswantk917.sheet.SecondaryPageHost
import io.github.jaswantk917.sheet.TransitionOrigin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed interface GhantiSecondaryRoute {
    data class Settings(val highlight: String? = null) : GhantiSecondaryRoute
}

class MainActivity : ComponentActivity() {
    private val app get() = GhantiApp.instance
    private lateinit var home: Home
    /** null: closed; otherwise what the keypad opens with */
    private var keypad by mutableStateOf<String?>(null)
    private var setup by mutableStateOf(Setup(isPhoneApp = false, screensCalls = false, readsNotifications = false, silencing = true))
    private var pendingCall: String? = null
    private var pendingCallAccount: android.telecom.PhoneAccountHandle? = null
    private var pendingStar: Pair<Long, Boolean>? = null
    /** null: closed; otherwise what *#06# found */
    private var imeis by mutableStateOf<List<String>?>(null)
    /** a number being saved: Tring asks whether it's a new contact or goes to someone you have */
    private var saving by mutableStateOf<String?>(null)
    /** the contact whose card is open, paired with a monotonic token so re-tapping during a fly-home dismiss mounts fresh */
    private var card by mutableStateOf<Long?>(null)
    private var cardToken by mutableLongStateOf(0L)

    private fun openCard(id: Long) {
        cardToken++
        card = id
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        home = Home(this, lifecycleScope)
        handle(intent)
        setContent {
            val settings by app.prefs.settings.collectAsState()
            GhantiTheme(settings.palette, settings.amoled, settings.darkMode, settings.font) {
                CompositionLocalProvider(LocalBlur provides settings.blur, LocalPictures provides rememberPictures()) { Root() }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // contacts that only have their small photo: ask Google for the full ones, a few each time
        FullPhotos.askSome(this)
        MissedCallReminder.seen(this)
        refreshSetup()
        // Play: the call log is read only while this is the phone app
        if (setup.isPhoneApp) home.start()
    }

    override fun onStop() {
        home.stop()
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    /** "dial this number" from anywhere opens the keypad with it typed, never calls by itself */
    private fun handle(intent: Intent?) {
        val data = intent?.data
        when {
            data?.scheme == "tel" -> keypad = data.schemeSpecificPart.orEmpty()
            // Tring++: a recording's contact, on their card
            intent?.action == Intent.ACTION_VIEW && data?.authority == android.provider.ContactsContract.AUTHORITY ->
                data.lastPathSegment?.toLongOrNull()?.let(::openCard)
            // the call log's VIEW and the headset's CALL_BUTTON open the app as it is
            intent?.action == Intent.ACTION_DIAL && data == null -> keypad = ""
        }
    }

    private fun refreshSetup() {
        val roles = getSystemService(RoleManager::class.java)
        setup = Setup(
            isPhoneApp = roles.isRoleHeld(RoleManager.ROLE_DIALER),
            screensCalls = roles.isRoleHeld(RoleManager.ROLE_CALL_SCREENING),
            readsNotifications = packageName in NotificationManagerCompat.getEnabledListenerPackages(this),
            silencing = app.prefs.settings.value.screen.silenceUnknown,
            // 14+: Play grants this only once the calling declaration is approved, and the user can turn it off
            showsOverLock = Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
                getSystemService(NotificationManager::class.java).canUseFullScreenIntent(),
        )
    }

    @Composable
    private fun Root() {
        val haptics = rememberHaptics()
        val state by home.state.collectAsState()
        val settings by app.prefs.settings.collectAsState()
        val signalTick by app.signals.changes.collectAsState()
        var activeRoute by remember { mutableStateOf<GhantiSecondaryRoute?>(null) }
        var routeOrigin by remember { mutableStateOf<TransitionOrigin?>(null) }
        var gearBounds by remember { mutableStateOf<Rect?>(null) }
        var expectingOpen by remember { mutableStateOf(false) }
        val gearContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        val gearContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        val currentGearColors = remember { mutableStateOf(gearContainerColor to gearContentColor) }
        currentGearColors.value = gearContainerColor to gearContentColor
        // what's on its way, rechecked every minute since hints and 2-hour delivery grace expire with time
        var clockNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
        val expecting by produceState(emptyList(), signalTick) {
            while (true) {
                val now = System.currentTimeMillis()
                clockNow = now
                value = withContext(Dispatchers.IO) { DeliveryRules.active(app.signals.current(), now) }
                delay(60_000)
            }
        }

        var declined by remember { mutableStateOf(false) }
        var permTick by remember { mutableStateOf(0) }
        val onboardPrefs = remember { getSharedPreferences("ghanti_onboarding", MODE_PRIVATE) }
        // Show onboarding at least once to every user, including longtime upgraders
        var onboardingDone by remember {
            mutableStateOf(onboardPrefs.getBoolean("done", false))
        }
        val hasPermissions = remember(permTick, setup) {
            wanted.all { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
        }
        val screeningRole = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { refreshSetup() }
        val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            permTick++
            if (setup.isPhoneApp) home.start()
            pendingCall?.let { number ->
                val account = pendingCallAccount
                pendingCall = null
                pendingCallAccount = null
                if (canCall()) place(number, account)
            }
            pendingStar?.let { (contactId, starred) ->
                pendingStar = null
                if (checkSelfPermission(Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                    home.setStarred(contactId, starred) {
                        Toast.makeText(this@MainActivity, "Couldn't update favourites", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    home.reload()
                    Toast.makeText(this@MainActivity, "Allow contacts access to edit favourites", Toast.LENGTH_SHORT).show()
                }
            }
        }
        val role = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            refreshSetup()
            declined = !setup.isPhoneApp
            if (setup.isPhoneApp) {
                haptics.play(Haptic.Success)
                home.start()
            }
        }
        LaunchedEffect(settings.screen.silenceUnknown) { refreshSetup() }
        val memos by app.memos.all.collectAsState()
        LaunchedEffect(memos) { home.reload() }

        val actions = remember {
            object : HomeActions {
                override fun call(number: String) {
                    val waMode = app.prefs.settings.value.whatsAppMode
                    // someone you call on WhatsApp (or global WhatsApp mode): resolve off main thread so taps never stall UI
                    if (WhatsApp.shouldPreferCall(number, waMode, app.prefs.whatsAppNumbers.value)) {
                        lifecycleScope.launch {
                            val row = withContext(Dispatchers.IO) { WhatsApp.forNumber(this@MainActivity, number)?.voice }
                            if (row == null || !WhatsApp.open(this@MainActivity, row)) {
                                if (waMode) Toast.makeText(this@MainActivity, "Not on WhatsApp · calling by phone", Toast.LENGTH_SHORT).show()
                                phoneCall(number)
                            }
                        }
                        return
                    }
                    phoneCall(number)
                }
                override fun phoneCall(number: String) {
                    if (canCall()) place(number) else {
                        pendingCall = number
                        pendingCallAccount = null
                        permissions.launch(arrayOf(Manifest.permission.CALL_PHONE))
                    }
                }
                override fun callWithSim(number: String, handle: android.telecom.PhoneAccountHandle) {
                    if (canCall()) place(number, handle) else {
                        pendingCall = number
                        pendingCallAccount = handle
                        permissions.launch(arrayOf(Manifest.permission.CALL_PHONE))
                    }
                }
                override fun message(number: String) {
                    startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$number")))
                }
                override fun openWhatsAppChat(number: String) {
                    lifecycleScope.launch {
                        val row = withContext(Dispatchers.IO) { WhatsApp.forNumber(this@MainActivity, number)?.chat }
                        val opened = if (row != null) WhatsApp.open(this@MainActivity, row) else WhatsApp.openChat(this@MainActivity, number)
                        if (!opened) Toast.makeText(this@MainActivity, "WhatsApp couldn't open it", Toast.LENGTH_SHORT).show()
                    }
                }
                override fun block(number: String) {
                    lifecycleScope.launch {
                        val done = withContext(Dispatchers.IO) { SystemBlocks.block(this@MainActivity, number) }
                        Toast.makeText(this@MainActivity, if (done) "Blocked. Their calls and SMS won't reach you" else "Couldn't block this number", Toast.LENGTH_SHORT).show()
                    }
                }
                override fun copy(number: String) {
                    getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("number", number))
                    // 13+ shows its own copied chip
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) Toast.makeText(this@MainActivity, "Copied", Toast.LENGTH_SHORT).show()
                }
                override fun addContact(number: String) {
                    saving = number
                }
                override fun openContact(id: Long) { openCard(id) }
                override fun openInContacts(id: Long) {
                    card = null
                    startActivity(Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, id)))
                }
                override fun whatsApp(row: WhatsApp.Row) {
                    if (!WhatsApp.open(this@MainActivity, row)) Toast.makeText(this@MainActivity, "WhatsApp couldn't open it", Toast.LENGTH_SHORT).show()
                }
                override fun setCallOnWhatsApp(numbers: List<String>, on: Boolean) = app.prefs.setCallOnWhatsApp(numbers, on)
                override fun setPicture(contactId: Long, key: String?) = app.prefs.setPicture(contactId, key)
                override fun setStarred(contactId: Long, starred: Boolean) {
                    if (checkSelfPermission(Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                        home.setStarred(contactId, starred) {
                            Toast.makeText(this@MainActivity, "Couldn't update favourites", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        pendingStar = contactId to starred
                        permissions.launch(arrayOf(Manifest.permission.WRITE_CONTACTS))
                    }
                }
                override fun setUsual(contactId: Long, number: String?) = app.prefs.setUsual(contactId, number)
                override fun setRecordRule(numbers: List<String>, rule: RecordRule?) = app.prefs.setRecordRule(numbers, rule)
                override fun setIgnoreRule(numbers: List<String>, rule: IgnoreRule?) = app.prefs.setIgnoreRule(numbers, rule)
                override fun hideFace(number: String, hidden: Boolean) = app.prefs.setFaceHidden(number, hidden)
                override fun saveMemo(number: String, at: Long, label: String?, note: String) = app.memos.save(number, at, label, note)
                override fun delete(row: RecentRow) = deleteEntries(row.group.entries.map { it.id })
                override fun deleteCall(callId: Long) = deleteEntries(listOf(callId))
                override fun deleteEntries(ids: List<Long>) {
                    if (ids.isEmpty()) return
                    lifecycleScope.launch(Dispatchers.IO) { runCatching { Recents.delete(this@MainActivity, ids) } }
                }
                override fun keypad() { keypad = "" }
                override fun settings() {
                    val (bg, ink) = currentGearColors.value
                    routeOrigin = gearBounds?.let {
                        TransitionOrigin(
                            bounds = it,
                            cornerRadius = 22.dp,
                            containerColor = bg,
                            icon = Icons.Outlined.Settings,
                            iconTint = ink,
                            iconSize = 21.dp,
                        )
                    }
                    activeRoute = GhantiSecondaryRoute.Settings()
                }
                override fun openWhatsAppSettings() {
                    routeOrigin = null
                    activeRoute = GhantiSecondaryRoute.Settings(highlight = "whatsapp")
                }
                override fun expecting() { expectingOpen = true }
                override fun makeDefault() {
                    val roles = getSystemService(RoleManager::class.java)
                    if (!setup.isPhoneApp) role.launch(roles.createRequestRoleIntent(RoleManager.ROLE_DIALER))
                    else screeningRole.launch(roles.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
                }
                override fun allowNotifications() = openListenerSettings()
                override fun allowFullScreen() {
                    val app = Uri.parse("package:$packageName")
                    runCatching { startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, app)) }
                        .onFailure { startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)) }
                }
                override fun recentsSeen() {
                    if (!setup.isPhoneApp) return
                    runCatching { getSystemService(TelecomManager::class.java).cancelMissedCallsNotification() }
                    lifecycleScope.launch(Dispatchers.IO) { Recents.markSeen(this@MainActivity) }
                }
            }
        }

        val usual by app.prefs.usual.collectAsState()
        val recordRules by app.prefs.recordRules.collectAsState()
        val hiddenFaces by app.prefs.hiddenFaces.collectAsState()
        val strangersRing by app.prefs.strangersRing.collectAsState()
        val hasRecorder = remember { Recorder.installed(this) }
        val directLaunch = keypad != null || card != null
        if (!setup.isPhoneApp || (!onboardingDone && !directLaunch)) {
            GhantiWelcome(
                state = GhantiOnboardingState(
                    isPhoneApp = setup.isPhoneApp,
                    hasPermissions = hasPermissions,
                    screensCalls = setup.screensCalls,
                    readsNotifications = setup.readsNotifications,
                    callStyle = settings.callStyle,
                    declined = declined,
                ),
                onSelectStyle = { style -> app.prefs.update { it.copy(callStyle = style) } },
                onAskPhoneApp = { role.launch(getSystemService(RoleManager::class.java).createRequestRoleIntent(RoleManager.ROLE_DIALER)) },
                onAskPermissions = {
                    val missing = wanted.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
                    if (missing.isNotEmpty()) permissions.launch(missing.toTypedArray()) else permTick++
                },
                onAskScreening = { screeningRole.launch(getSystemService(RoleManager::class.java).createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)) },
                onAllowNotifications = ::openListenerSettings,
                onFinish = {
                    onboardPrefs.edit().putBoolean("done", true).apply()
                    onboardingDone = true
                    home.start()
                },
            )
            return
        }
        val screeningCall by Calls.screening.collectAsState()
        Box(Modifier.fillMaxSize()) {
            SecondaryPageHost(
                activeRoute = activeRoute,
                origin = routeOrigin,
                onDismissRequest = { activeRoute = null },
                blurEnabled = settings.blur,
                rootContent = { rootModifier, airborneRoute ->
                    HomeScreen(
                        state, setup, expecting, usual, actions,
                        record = RecordChoice(recordRules, settings.autoRecord).takeIf { hasRecorder },
                        hiddenFaces = hiddenFaces,
                        strangersRingUntil = strangersRing.until,
                        hideOldDeliveries = settings.hideOldDeliveries,
                        whatsAppMode = settings.whatsAppMode,
                        now = clockNow,
                        modifier = rootModifier,
                        hideSettings = airborneRoute is GhantiSecondaryRoute.Settings && routeOrigin != null,
                        pagerScrollEnabled = activeRoute == null,
                        onSettingsBoundsChanged = { bounds ->
                            if (activeRoute == null && airborneRoute == null) gearBounds = bounds
                        },
                    )
                },
                pageContent = { route ->
                    when (route) {
                        is GhantiSecondaryRoute.Settings -> SettingsSheet(
                            settings = settings,
                            setup = setup,
                            onChange = app.prefs::update,
                            onMakeDefault = actions::makeDefault,
                            onAllowNotifications = ::openListenerSettings,
                            onOpenBlocked = null,
                            onDismiss = { activeRoute = null },
                            highlightKey = route.highlight,
                        )
                    }
                },
            )

            AnimatedVisibility(
                visible = screeningCall != null,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 8.dp, start = 16.dp, end = 16.dp),
            ) {
                val active = screeningCall
                if (active != null) {
                    Surface(
                        onClick = {
                            haptics.play(Haptic.Tap)
                            ScreenHandoff.reopenScreen(this@MainActivity) { ok ->
                                if (!ok) Toast.makeText(this@MainActivity, "Couldn't return to live call", Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shadowElevation = 4.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Subtitles, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Tap & Talk · ${active.title} · Return",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        keypad?.let { initial ->
            KeypadSheet(
                initial = initial,
                contacts = state.contacts,
                recents = state.recents,
                // when WhatsApp mode is on, keypad calls prefer WhatsApp too (short/emergency codes still go via phone)
                onCall = { number ->
                    keypad = null
                    if (settings.whatsAppMode) actions.call(number) else actions.phoneCall(number)
                },
                onSpecial = ::special,
                onDismiss = { keypad = null },
                sims = state.sims,
                onCallWithSim = { number, handle -> keypad = null; actions.callWithSim(number, handle) },
                onSave = { number -> keypad = null; actions.addContact(number) },
                onMessage = { number -> keypad = null; actions.message(number) },
                onWhatsApp = { number -> keypad = null; actions.openWhatsAppChat(number) },
            )
        }
        imeis?.let { found -> ImeiSheet(found, onCopy = actions::copy, onDismiss = { imeis = null }) }
        SaveNumberChoice(saving, onTap = { haptics.play(Haptic.Tap) }, onClose = { saving = null })
        val whatsAppNumbers by app.prefs.whatsAppNumbers.collectAsState()
        val ignoreRules by app.prefs.ignoreRules.collectAsState()
        card?.let { id ->
            val token = cardToken
            val contact = state.contacts.firstOrNull { it.id == id }
            if (contact == null) {
                // not loaded (or just deleted): Contacts' own page instead
                LaunchedEffect(id, token) { actions.openInContacts(id) }
            } else {
                key(id, token) {
                    ContactCard(
                        contact, usual[contact.id], state.recents, whatsAppNumbers,
                        record = RecordChoice(recordRules, settings.autoRecord).takeIf { hasRecorder },
                        hiddenFaces = hiddenFaces,
                        actions = actions,
                        onDismiss = { if (cardToken == token) card = null },
                        picture = app.prefs.pictures.value[contact.id],
                        elsewhere = state.whatsAppCalls,
                        ignoreRules = ignoreRules,
                    )
                }
            }
        }
        if (expectingOpen) {
            val swipeHintSeen by app.prefs.hintExpectingSwipeSeen.collectAsState()
            ExpectingSheet(
                expecting, setup,
                strangers = strangersRing,
                onStrangersRing = { hours -> if (hours == null) StrangersRing.stop(this@MainActivity) else StrangersRing.start(this@MainActivity, hours) },
                onAllowNotifications = ::openListenerSettings,
                // as if the app had said it arrived: a later update of that brand brings it back
                onClear = { brand -> app.signals.record(Signal(brand, Strength.Done, System.currentTimeMillis())) },
                onDismiss = { expectingOpen = false },
                showSwipeHint = !swipeHintSeen,
                onSwipeUsed = app.prefs::markExpectingSwipeHintSeen,
            )
        }
    }

    private fun canCall() = checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED

    private fun place(number: String, account: android.telecom.PhoneAccountHandle? = null) {
        try {
            val extras = Bundle().apply {
                if (account != null) putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, account)
            }
            getSystemService(TelecomManager::class.java).placeCall(Uri.fromParts("tel", number, null), extras)
        } catch (e: SecurityException) {
            Log.w(TAG, "can't place call", e)
        }
    }

    private fun special(code: SpecialCode) {
        keypad = null
        when (code) {
            // only the default phone app may send these; Android passes them to whoever listens
            is SpecialCode.Secret -> runCatching { getSystemService(TelephonyManager::class.java).sendDialerSpecialCode(code.code) }
                .onFailure { Log.w(TAG, "secret code refused", it) }
            // without the SMS role Android won't share the IMEI, but About phone shows it
            SpecialCode.Imei -> readImeis().let { found ->
                if (found.isNotEmpty()) imeis = found else startActivity(Intent(Settings.ACTION_DEVICE_INFO_SETTINGS))
            }
        }
    }

    // Android lets the default SMS app read these, which this app is while Chitthi is the SMS app
    @SuppressLint("MissingPermission", "HardwareIds")
    private fun readImeis(): List<String> {
        val telephony = getSystemService(TelephonyManager::class.java)
        @Suppress("DEPRECATION")
        val slots = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) telephony.activeModemCount else telephony.phoneCount
        return try {
            (0 until slots).mapNotNull { telephony.getImei(it)?.takeIf(String::isNotBlank) }
        } catch (e: SecurityException) {
            emptyList()
        }
    }

    private fun openListenerSettings() {
        val component = ComponentName(this, DeliveryListener::class.java)
        val detail = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component.flattenToString())
        runCatching { startActivity(detail) }.onFailure { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
    }

    private companion object {
        const val TAG = "Ghanti"
        val wanted = buildList {
            add(Manifest.permission.CALL_PHONE)
            add(Manifest.permission.READ_CALL_LOG)
            add(Manifest.permission.WRITE_CALL_LOG)
            add(Manifest.permission.READ_CONTACTS)
            add(Manifest.permission.WRITE_CONTACTS)
            add(Manifest.permission.READ_PHONE_STATE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
