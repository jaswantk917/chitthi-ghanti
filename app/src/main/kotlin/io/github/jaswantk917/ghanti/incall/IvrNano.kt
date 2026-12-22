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

    suspend fun extract(transcript: String): List<CallAssistClient.Option>? {
        if (transcript.length < 12) return null
        if (!ready()) return null
        val window = transcript.takeLast(1100)
        val raw = withTimeoutOrNull(TIMEOUT_MS) {
            try {
                busy.withLock {
                    val options: GenerateContentRequest.Builder.() -> Unit = {
                        temperature = 0.0f
                        topK = 1
                        maxOutputTokens = 120
                    }
                    model.generateContent(
                        generateContentRequest(
                            SystemInstruction(
                                """
                                Strict IVR transcript extractor.
                                Read ONLY the transcript. Output ONLY keypad options explicitly spoken in it.
                                Format: DIGIT|2-4 word English label (one per line). Valid digits: 0-9, *, #.
                                Rules:
                                - Include a digit ONLY if that exact number or key is spoken in the transcript.
                                - Never predict, guess, or complete extra menu items.
                                - Translate non-English option names into short English labels.
                                - Output NONE if no keypad option is spoken. No bullets or preamble.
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
        val parsed = parseLines(raw, window)
        Log.i(TAG, "Nano IVR extracted ${parsed.size}: ${parsed.joinToString { "${it.digit}:${it.label}" }}")
        return parsed
    }

    /**
     * Parses structured `DIGIT|LABEL` lines from Nano output. When [transcript] is non-null, strictly
     * rejects any option whose digit (numeric or spoken word) does not actually appear in [transcript],
     * preventing small-model autocomplete hallucinations.
     */
    internal fun parseLines(raw: String, transcript: String? = null): List<CallAssistClient.Option> {
        if (raw.isBlank() || raw.equals("NONE", ignoreCase = true)) return emptyList()
        val seen = LinkedHashMap<Char, CallAssistClient.Option>()
        for (line in raw.lines()) {
            val cleaned = line.trim().removePrefix("-").removePrefix("•").trim()
            val sepIdx = cleaned.indexOf('|').takeIf { it > 0 }
                ?: cleaned.indexOf(':').takeIf { it in 1..6 }
                ?: continue
            val digit = toDigit(cleaned.substring(0, sepIdx)) ?: continue
            val label = cleaned.substring(sepIdx + 1).trim().replace("**", "").take(36).trim()
            if (label.length < 2) continue
            if (transcript != null && !isDigitGrounded(digit, transcript)) continue
            seen[digit] = CallAssistClient.Option(digit, label, cached = false)
        }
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
