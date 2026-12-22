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
        val raw = withTimeoutOrNull(TIMEOUT_MS) {
            try {
                busy.withLock {
                    val options: GenerateContentRequest.Builder.() -> Unit = {
                        temperature = 0.1f
                        topK = 8
                        maxOutputTokens = 160
                    }
                    model.generateContent(
                        generateContentRequest(
                            SystemInstruction(
                                """
                                Extract ALL phone IVR keypad menu options from this live speech transcript (English, Hindi, Hinglish, or English written in Devanagari).
                                Watch for shorthand lists like "A के लिए 1, B के लिए 2, C के लिए 3 दबाएं" or "Press 1 for A, 2 for B".
                                Fix minor speech-recognition typos and translate Hindi/Hinglish into crisp 2-4 word English labels.
                                Output ONE option per line in exact format: DIGIT|Short label
                                Valid digits: 0-9, *, #.
                                Example:
                                1|Charges & usage
                                2|Account & vouchers
                                3|Data packs & roaming
                                6|JioTunes
                                9|Talk to agent
                                *|Repeat menu
                                Only list keypad options actually spoken. Output NONE if none were spoken. No preamble or bullets.
                                """.trimIndent(),
                            ),
                            TextPart(transcript.takeLast(1100)),
                            options,
                        ),
                    ).candidates.firstOrNull()?.text?.trim()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Nano IVR extract failed", e)
                null
            }
        } ?: return null
        val parsed = parseLines(raw)
        Log.i(TAG, "Nano IVR extracted ${parsed.size}: ${parsed.joinToString { "${it.digit}:${it.label}" }}")
        return parsed
    }

    internal fun parseLines(raw: String): List<CallAssistClient.Option> {
        if (raw.isBlank() || raw.equals("NONE", ignoreCase = true)) return emptyList()
        val seen = LinkedHashMap<Char, CallAssistClient.Option>()
        for (line in raw.lines()) {
            val cleaned = line.trim().removePrefix("-").removePrefix("•").trim()
            val sepIdx = cleaned.indexOf('|').takeIf { it > 0 }
                ?: cleaned.indexOf(':').takeIf { it in 1..6 }
                ?: continue
            val digit = toDigit(cleaned.substring(0, sepIdx)) ?: continue
            val label = cleaned.substring(sepIdx + 1).trim().replace("**", "").take(36).trim()
            if (label.length >= 2) seen[digit] = CallAssistClient.Option(digit, label, cached = false)
        }
        return seen.values.toList()
    }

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
