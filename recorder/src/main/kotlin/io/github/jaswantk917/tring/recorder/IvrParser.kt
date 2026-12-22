package io.github.jaswantk917.tring.recorder

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Instant streaming parser that turns live IVR speech transcripts (English, Hindi, Hinglish) into
 * tappable DTMF options as each option is spoken — works even on unpunctuated on-device STT streams.
 */
object IvrParser {
    data class Option(val digit: Char, val label: String, val cached: Boolean = false)

    private val WORD_TO_DIGIT = mapOf(
        "0" to '0', "zero" to '0', "oh" to '0', "shunya" to '0', "शून्य" to '0', "जीरो" to '0', "ज़िरो" to '0', "ज़ीरो" to '0', "०" to '0',
        "1" to '1', "one" to '1', "ek" to '1', "एक" to '1', "१" to '1',
        "2" to '2', "two" to '2', "do" to '2', "दो" to '2', "२" to '2',
        "3" to '3', "three" to '3', "teen" to '3', "तीन" to '3', "३" to '3',
        "4" to '4', "four" to '4', "char" to '4', "chaar" to '4', "चार" to '4', "४" to '4',
        "5" to '5', "five" to '5', "paanch" to '5', "panch" to '5', "पांच" to '5', "पाँच" to '5', "५" to '5',
        "6" to '6', "six" to '6', "chhe" to '6', "cheh" to '6', "छह" to '6', "छः" to '6', "छे" to '6', "६" to '6',
        "7" to '7', "seven" to '7', "saat" to '7', "sat" to '7', "सात" to '7', "७" to '7',
        "8" to '8', "eight" to '8', "aath" to '8', "ath" to '8', "आठ" to '8', "८" to '8',
        "9" to '9', "nine" to '9', "nau" to '9', "नौ" to '9', "९" to '9',
        "*" to '*', "star" to '*', "asterisk" to '*', "स्टार" to '*',
        "#" to '#', "hash" to '#', "pound" to '#', "हैश" to '#', "हॅश" to '#', "हश" to '#',
    )

    private const val DIGIT_TOKEN =
        "(?:[0-9*#०-९]|zero|one|two|three|four|five|six|seven|eight|nine|star|asterisk|hash|pound|" +
            "ek|do|teen|char|chaar|paanch|panch|chhe|cheh|saat|aath|nau|shunya|" +
            "एक|दो|तीन|चार|पांच|पाँच|छह|छः|छे|सात|आठ|नौ|शून्य|जीरो|ज़िरो|ज़ीरो|स्टार|हैश|हॅश|हश)"

    // Sequential triggers work even when SpeechRecognizer outputs zero punctuation between options:
    // 1) Hindi: "<anything> के लिए [कृपया] <digit> दबाएं/दबाइए"
    private val HI_TRIGGER = Regex(
        """के\s+लिए\s*(?:कृपया\s+)?($DIGIT_TOKEN)\s*दबा(?:एं|एँ|इए|यें|ए|इये|ना)""",
    )

    // 2) Hinglish: "<anything> ke liye [kripya] <digit> dabayein/press karein"
    private val HINGLISH_TRIGGER = Regex(
        """\bke\s+liye\s*(?:kripya\s+)?($DIGIT_TOKEN)\s*(?:daba(?:yein|yen|ye|iye|o|na)?|press\s+kar(?:ein|o|en)?)""",
        RegexOption.IGNORE_CASE,
    )

    // 3) English reverse: "For/To <label>, [please] press/dial/enter <digit>"
    private val EN_FOR_PRESS = Regex(
        """\b(?:for|to|if\s+you\s+(?:want|would\s+like)\s+to)\s+([^.,।;!?]{2,140}?)\s*(?:,\s*)?(?:please\s+)?(?:press|dial|enter|hit|select)\s+(?:key\s+|number\s+)?($DIGIT_TOKEN)\b""",
        RegexOption.IGNORE_CASE,
    )

    // 4) English forward: "[please] press/dial <digit> for/to <label>"
    private val EN_PRESS_FOR = Regex(
        """(?:please\s+)?(?:press|dial|enter|hit|select)\s+(?:key\s+|number\s+)?($DIGIT_TOKEN)\s+(?:for|to)\s+([^.,।;!?]{2,120}?)(?=\s*(?:[.,।;!?]|(?:please\s+)?(?:press|dial|enter)\s|\bfor\s|\band\s+(?:press|for)\s|$))""",
        RegexOption.IGNORE_CASE,
    )

    private val LEADING_NOISE = Regex(
        """^(?:and\s+|or\s+|please\s+|your\s+|the\s+|our\s+|any\s+|more\s+information\s+(?:on|about)\s+|know\s+(?:your\s+)?|check\s+(?:your\s+)?|hear\s+|speak\s+(?:with|to)\s+(?:our\s+|a\s+|an\s+)?|talk\s+to\s+(?:our\s+|a\s+|an\s+)?|go\s+back\s+to\s+(?:the\s+)?|return\s+to\s+(?:the\s+)?|continue\s+in\s+|select\s+|कृपया\s+|अपने\s+|अपनी\s+|अपना\s+|आपके\s+|आपकी\s+|आपका\s+|हमारे\s+|और\s+|या\s+फिर\s+|या\s+)""",
        RegexOption.IGNORE_CASE,
    )

    private val TRAILING_NOISE = Regex(
        """\s*(?:please|now|key|button|option|कृपया|अभी|की|बटन|करने|जानने|पाने|जाने|की\s+जानकारी|का\s+अनुरोध|से\s+जुड़ी)$""",
        RegexOption.IGNORE_CASE,
    )

    private val SENTENCE_SPLIT = Regex("""[.,।;!?]""")

    /** parses all DTMF options found in [transcript], preserving order of appearance */
    fun parse(transcript: String): List<Option> {
        if (transcript.isBlank()) return emptyList()
        val found = LinkedHashMap<Char, Pair<Int, String>>() // digit -> (position, cleanLabel)

        fun record(pos: Int, rawDigit: String, rawLabel: String) {
            val digit = toDigit(rawDigit) ?: return
            val label = tidyLabel(rawLabel)
            if (label.length < 2) return
            val prev = found[digit]
            if (prev == null || (label.length > prev.second.length && prev.second.length < 8)) {
                found[digit] = (prev?.first ?: pos) to label
            }
        }

        // Sequential scan for Hindi triggers so consecutive unpunctuated options all parse cleanly
        var hiCursor = 0
        for (m in HI_TRIGGER.findAll(transcript)) {
            val before = transcript.substring(hiCursor, m.range.first)
            val clause = tailClause(before)
            record(m.range.first, m.groupValues[1], clause)
            hiCursor = m.range.last + 1
        }

        // Sequential scan for Hinglish triggers
        var hgCursor = 0
        for (m in HINGLISH_TRIGGER.findAll(transcript)) {
            val before = transcript.substring(hgCursor, m.range.first)
            val clause = tailClause(before)
            record(m.range.first, m.groupValues[1], clause)
            hgCursor = m.range.last + 1
        }

        // English patterns (forward and reverse)
        for (m in EN_FOR_PRESS.findAll(transcript)) record(m.range.first, m.groupValues[2], m.groupValues[1])
        for (m in EN_PRESS_FOR.findAll(transcript)) record(m.range.first, m.groupValues[1], m.groupValues[2])

        return found.entries.sortedBy { it.value.first }.map { Option(it.key, it.value.second) }
    }

    /** takes the relevant clause after the last sentence break or earlier English press-digit phrase */
    private fun tailClause(before: String): String {
        val afterPunc = before.split(SENTENCE_SPLIT).lastOrNull().orEmpty()
        // If an earlier English option ("press 1") preceded this Hindi option without punctuation, trim after it
        val afterPress = afterPunc.replace(Regex("""^.*?\b(?:press|dial)\s+$DIGIT_TOKEN\b""", RegexOption.IGNORE_CASE), "")
        return afterPress.trim().takeLast(220)
    }

    /** merges freshly parsed options with optional Nano-polished options or cached options */
    fun merge(base: List<Option>, polished: List<Option>): List<Option> {
        val byDigit = LinkedHashMap<Char, Option>()
        base.forEach { byDigit[it.digit] = it }
        polished.forEach { opt ->
            val clean = tidyLabel(opt.label)
            if (clean.length >= 2) byDigit[opt.digit] = Option(opt.digit, clean, cached = opt.cached)
        }
        return byDigit.values.toList()
    }

    internal fun toDigit(raw: String): Char? = WORD_TO_DIGIT[raw.trim().lowercase()]

    internal fun tidyLabel(raw: String): String {
        var s = raw.trim().replace(Regex("\\s+"), " ")
        val lastClause = s.substringAfterLast(" press ").let { if (it.length < s.length) it.substringAfter(" ", it) else s }
        s = lastClause.trim()
        val lower = s.lowercase()
        when {
            "customer care" in lower || "representative" in lower || "advisor" in lower || "executive" in lower || "agent" in lower || "operator" in lower || "कस्टमर केयर" in s || "प्रतिनिधि" in s ->
                return "Talk to agent"
            "repeat" in lower || "again" in lower || "दोबारा" in s || "दोहराने" in s || "dobara" in lower ->
                return "Repeat menu"
            "previous menu" in lower || "पिछले मेन्यू" in s || "पिछले मेनू" in s ->
                return "Previous menu"
            "main menu" in lower || "मेन मेन्यू" in s || "मेन मेनू" in s || "मुख्य मेन्यू" in s || "मुख्य मेनू" in s ->
                return "Main menu"
        }
        // Long rambling Indian IVR clauses ("A या फिर B या C करने"): pick the concise lead subject
        if (s.length > 48) {
            val lead = s.split(Regex("""\s+(?:या फिर|यानी|या|or)\s+""", RegexOption.IGNORE_CASE)).firstOrNull().orEmpty().trim()
            if (lead.length >= 4) s = lead
        }
        repeat(3) {
            s = s.replace(LEADING_NOISE, "").replace(TRAILING_NOISE, "").trim()
        }
        val words = s.split(' ').filter { it.isNotEmpty() }.take(5)
        val joined = words.joinToString(" ").trim(',', ';', ':', '-')
        return joined.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }
}

/**
 * Remembers discovered IVR menus per business number and DTMF path (e.g. "1800123456" at path "" or "2"),
 * so repeat calls show likely options immediately before the 45-second disclaimer finishes.
 */
class IvrCache(private val file: File) {
    constructor(context: Context) : this(File(context.filesDir, "ivr_menus.json"))

    @Synchronized
    fun lookup(number: String, path: String): List<IvrParser.Option> {
        val key = keyOf(number) ?: return emptyList()
        val root = readJson()
        val paths = root.optJSONObject(key)?.optJSONObject("paths") ?: return emptyList()
        val arr = paths.optJSONArray(path) ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val d = obj.optString("d").firstOrNull() ?: continue
                val l = obj.optString("l").takeIf { it.isNotBlank() } ?: continue
                add(IvrParser.Option(d, l, cached = true))
            }
        }
    }

    @Synchronized
    fun save(number: String, path: String, options: List<IvrParser.Option>) {
        val key = keyOf(number) ?: return
        val live = options.filter { !it.cached }
        if (live.isEmpty()) return
        val root = readJson()
        val entry = root.optJSONObject(key) ?: JSONObject()
        val paths = entry.optJSONObject("paths") ?: JSONObject()
        val arr = JSONArray()
        live.forEach { opt -> arr.put(JSONObject().put("d", opt.digit.toString()).put("l", opt.label)) }
        paths.put(path, arr)
        entry.put("at", System.currentTimeMillis()).put("paths", paths)
        root.put(key, entry)
        prune(root)
        runCatching {
            val tmp = File(file.parentFile, file.name + ".tmp")
            tmp.writeText(root.toString())
            tmp.renameTo(file)
        }
    }

    private fun keyOf(number: String): String? = number.filter { it.isDigit() }.takeLast(10).takeIf { it.length >= 4 }

    private fun readJson(): JSONObject =
        if (!file.exists()) JSONObject() else runCatching { JSONObject(file.readText()) }.getOrElse { JSONObject() }

    private fun prune(root: JSONObject) {
        if (root.length() <= MAX_NUMBERS) return
        val oldest = root.keys().asSequence()
            .map { it to (root.optJSONObject(it)?.optLong("at") ?: 0L) }
            .sortedBy { it.second }
            .take(root.length() - MAX_NUMBERS)
            .map { it.first }
            .toList()
        oldest.forEach(root::remove)
    }

    private companion object {
        const val MAX_NUMBERS = 100
    }
}
