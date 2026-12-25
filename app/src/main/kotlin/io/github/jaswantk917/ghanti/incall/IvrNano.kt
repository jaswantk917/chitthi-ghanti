package io.github.jaswantk917.ghanti.incall

import android.util.Log
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.GenerateContentRequest
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.SystemInstruction
import com.google.mlkit.genai.prompt.TextPart
import com.google.mlkit.genai.prompt.generateContentRequest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Runs Gemini Nano in Tring's **foreground** process during an active call (where AICore permits
 * inference without Error 30) to extract crisp IVR menu buttons from English, Hindi, or Hinglish
 * speech transcripts — rescuing phrasing and transliterations regex alone misses.
 */
internal object IvrNano {
    private const val TAG = "IvrNano"
    private const val TIMEOUT_MS = 5_000L
    private val model by lazy { Generation.getClient() }
    private val busy = Mutex()

    suspend fun ready(): Boolean = try {
        model.checkStatus() == FeatureStatus.AVAILABLE
    } catch (e: Exception) {
        Log.w(TAG, "Nano unavailable", e)
        false
    }

    internal data class Result(val raw: String, val options: List<CallAssistClient.Option>, val elapsedMs: Long)

    suspend fun extract(transcript: String): List<CallAssistClient.Option>? =
        extractDetailed(transcript)?.options

    internal suspend fun extractDetailed(transcript: String): Result? {
        if (transcript.length < 12) return null
        if (!ready()) return null
        val window = transcript.takeLast(1100)
        val t0 = android.os.SystemClock.elapsedRealtime()
        val raw = withTimeoutOrNull(TIMEOUT_MS) {
            try {
                busy.withLock {
                    val options: GenerateContentRequest.Builder.() -> Unit = {
                        temperature = 0.2f
                        topK = 8
                        maxOutputTokens = 96
                    }
                    model.generateContent(
                        generateContentRequest(
                            SystemInstruction(
                                """
                                Extract ONLY the phone keypad menu options actually spoken in the transcript.
                                Output one per line using the exact spoken keypad digit followed by a pipe and a 2-4 word English label.
                                Replace <digit> with the actual single character spoken (such as 1, 2, 0, *, or #) — never write the word KEY or DIGIT.
                                Translate Hindi or Hinglish labels into crisp English.
                                If no keypad option is spoken, output NONE.
                                Never guess, invent extra options, or output generic words like "Option".
                                """.trimIndent(),
                            ),
                            TextPart(window),
                            options,
                        ),
                    ).candidates.firstOrNull()?.text?.trim()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Nano IVR extract failed", e)
                null
            }
        } ?: return null
        val elapsed = android.os.SystemClock.elapsedRealtime() - t0
        val parsed = parseLines(raw, window)
        Log.i(TAG, "Nano IVR (${elapsed}ms) extracted ${parsed.size}: ${parsed.joinToString { "${it.digit}:${it.label}" }}")
        return Result(raw, parsed, elapsed)
    }

    private val PLACEHOLDER_LABELS = setOf(
        "option", "menu", "menu option", "key", "button", "choice", "number", "digit",
        "press", "select", "none", "n/a", "unknown", "other", "more", "item",
    )

    /**
     * Parses structured `KEY|LABEL` lines from Nano output. When [transcript] is non-null:
     * 1. Rejects placeholder/generic labels (`Option`, `Key`, etc.).
     * 2. Rejects any digit not explicitly grounded in [transcript].
     * 3. Circuit-breaks degenerate Nano hallucination loops (e.g. `1|Option ... #|Option` or >=3
     *    ungrounded digits in one batch) by discarding the whole response.
     */
    internal fun parseLines(raw: String, transcript: String? = null): List<CallAssistClient.Option> {
        if (raw.isBlank() || raw.equals("NONE", ignoreCase = true)) return emptyList()
        val seen = LinkedHashMap<Char, CallAssistClient.Option>()
        val labelCounts = HashMap<String, Int>()
        var ungrounded = 0
        var totalParsed = 0

        for (line in raw.lines()) {
            val cleaned = line.trim().removePrefix("-").removePrefix("•").trim()
            val sepIdx = cleaned.indexOf('|').takeIf { it > 0 }
                ?: cleaned.indexOf(':').takeIf { it in 1..6 }
                ?: continue
            val digit = toDigit(cleaned.substring(0, sepIdx)) ?: continue
            val label = cleaned.substring(sepIdx + 1).trim().replace("**", "").take(36).trim()
            if (label.length < 2) continue
            totalParsed++
            val normLabel = label.lowercase()
            labelCounts[normLabel] = (labelCounts[normLabel] ?: 0) + 1
            if (normLabel in PLACEHOLDER_LABELS) continue
            if (transcript != null) {
                if (normLabel == "hinglish" && "hinglish" !in transcript.lowercase()) {
                    ungrounded++
                    continue
                }
                if (!isDigitGrounded(digit, transcript)) {
                    ungrounded++
                    continue
                }
            }
            seen[digit] = CallAssistClient.Option(digit, label, cached = false, action = IvrAction.classify(label))
        }
        // Circuit-breaker: if Nano fell into a degenerate repetition loop (same label >= 3 times)
        // or hallucinated >= 3 ungrounded digits (and > half its output), discard the entire batch
        if (labelCounts.values.any { it >= 3 }) return emptyList()
        if (transcript != null && ungrounded >= 3 && ungrounded * 2 > totalParsed) return emptyList()
        return seen.values.toList()
    }

    /** True iff [digit] appears in [transcript] as a standalone numeral or EN/HI/Hinglish/Devanagari word. */
    internal fun isDigitGrounded(digit: Char, transcript: String): Boolean {
        val pattern = GROUNDING_PATTERNS[digit] ?: return false
        return pattern.containsMatchIn(transcript)
    }

    private val GROUNDING_PATTERNS: Map<Char, Regex> = mapOf(
        '0' to Regex("""(?<![0-9०-९])[0०](?![0-9०-९])|\b(?:zero|shunya)\b|शून्य|शून्या|जीरो|ज़िरो|ज़ीरो|जिरो""", RegexOption.IGNORE_CASE),
        '1' to Regex("""(?<![0-9०-९])[1१](?![0-9०-९])|\b(?:one|ek)\b|एक|वन|वैन""", RegexOption.IGNORE_CASE),
        '2' to Regex("""(?<![0-9०-९])[2२](?![0-9०-९])|\b(?:two|do)\b|दो|दू|टू|तू""", RegexOption.IGNORE_CASE),
        '3' to Regex("""(?<![0-9०-९])[3३](?![0-9०-९])|\b(?:three|teen)\b|तीन|थ्री|ट्री""", RegexOption.IGNORE_CASE),
        '4' to Regex("""(?<![0-9०-९])[4४](?![0-9०-९])|\b(?:four|char|chaar)\b|चार|फोर|फ़ोर""", RegexOption.IGNORE_CASE),
        '5' to Regex("""(?<![0-9०-९])[5५](?![0-9०-९])|\b(?:five|paanch|panch)\b|पांच|पाँच|पाच|फाइव|फ़ाइव""", RegexOption.IGNORE_CASE),
        '6' to Regex("""(?<![0-9०-९])[6६](?![0-9०-९])|\b(?:six|chhe|cheh)\b|छह|छः|छे|छै|सिक्स""", RegexOption.IGNORE_CASE),
        '7' to Regex("""(?<![0-9०-९])[7७](?![0-9०-९])|\b(?:seven|saat|sat)\b|सात|सेवन|सैवन""", RegexOption.IGNORE_CASE),
        '8' to Regex("""(?<![0-9०-९])[8८](?![0-9०-९])|\b(?:eight|aath|ath)\b|आठ|आट|एट|ऐट""", RegexOption.IGNORE_CASE),
        '9' to Regex("""(?<![0-9०-९])[9९](?![0-9०-९])|\b(?:nine|nau)\b|नौ|नो|नव|नाइन|नाईन""", RegexOption.IGNORE_CASE),
        '*' to Regex("""\*|\b(?:star|asterisk)\b|स्टार|तारा""", RegexOption.IGNORE_CASE),
        '#' to Regex("""#|\b(?:hash|pound)\b|हैश|हॅश|हश|हेश|हैस""", RegexOption.IGNORE_CASE),
    )

    private fun toDigit(raw: String): Char? = when (raw.trim().lowercase()) {
        "0", "zero" -> '0'
        "1", "one" -> '1'
        "2", "two" -> '2'
        "3", "three" -> '3'
        "4", "four" -> '4'
        "5", "five" -> '5'
        "6", "six" -> '6'
        "7", "seven" -> '7'
        "8", "eight" -> '8'
        "9", "nine" -> '9'
        "*", "star" -> '*'
        "#", "hash" -> '#'
        else -> null
    }
}
