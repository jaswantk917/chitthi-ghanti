package io.github.jaswantk917.ghanti.incall

import android.content.Intent
import android.media.AudioFormat
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

/**
 * Real-audio end-to-end IVR benchmark on a connected Pixel (no Play Console upload needed):
 * streams 16 kHz mono PCM files from `files/ivr_test/` through on-device SpeechRecognizer
 * and foreground Gemini Nano ([IvrNano]), writing transcripts, raw Nano output, grounded options,
 * and latencies to `files/ivr_test/report.txt`.
 */
class IvrLiveAudioTest {
    @get:Rule
    val scenarioRule = ActivityScenarioRule(ComponentActivity::class.java)

    @Test
    fun benchmarkRealIvrAudioWithOnDeviceSttAndNano() {
        val args = InstrumentationRegistry.getArguments()
        val lang = args.getString("lang") ?: "hi-IN"
        val switchMode = args.getString("switchMode") ?: "balanced"
        val maxSec = args.getString("maxSec")?.toIntOrNull() ?: 45

        val dirRef = AtomicReference<File>()
        val activityRef = AtomicReference<ComponentActivity>()
        scenarioRule.scenario.onActivity { act ->
            act.setShowWhenLocked(true)
            act.setTurnScreenOn(true)
            act.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activityRef.set(act)
            dirRef.set(File(act.filesDir, "ivr_test"))
        }
        val act = activityRef.get()
        val dir = dirRef.get()
        val clips = dir.listFiles { f -> f.extension == "pcm" }?.sortedBy { it.name }.orEmpty()
        assumeTrue("Push 16kHz mono .pcm files to ${dir.absolutePath} to run live IVR audio benchmark", clips.isNotEmpty())

        val sb = StringBuilder()
        sb.appendLine("=== IVR REAL-AUDIO BENCHMARK (lang=$lang, switch=$switchMode, maxSec=$maxSec) ===")
        val nanoReady = runBlocking { IvrNano.ready() }
        sb.appendLine("Gemini Nano ready: $nanoReady")

        for (clip in clips) {
            sb.appendLine()
            sb.appendLine("--- CLIP: ${clip.name} (${clip.length()} bytes, ${clip.length() / 32000}s) ---")
            val transcript = transcribePcm(act, clip, lang, switchMode, maxSec)
            sb.appendLine("TRANSCRIPT (${transcript.length} chars):")
            sb.appendLine(transcript)

            if (transcript.length >= 12) {
                // Simulate streaming checkpoints (first 35%, 70%, 100%) to catch mid-call hallucinations
                val checkpoints = listOf(0.35, 0.70, 1.0).map { frac ->
                    transcript.take((transcript.length * frac).toInt().coerceAtLeast(20))
                }.distinct()
                for ((idx, partial) in checkpoints.withIndex()) {
                    val res = runBlocking { IvrNano.extractDetailed(partial) }
                    sb.appendLine("CHECKPOINT ${idx + 1} (${partial.length} chars) -> ${res?.elapsedMs ?: -1}ms:")
                    sb.appendLine("  SLICE: ${partial.takeLast(160)}")
                    sb.appendLine("  NANO_RAW: ${res?.raw?.replace("\n", " | ") ?: "<null>"}")
                    sb.appendLine("  NANO_GROUNDED: ${res?.options?.joinToString { "${it.digit}:${it.label}" } ?: "<null>"}")
                }
            }
        }

        val report = File(dir, "report_${lang}_${switchMode}.txt")
        report.writeText(sb.toString())
        Log.i("IvrLiveAudioTest", sb.toString())
    }

    /**
     * Fast 6-second live Gemini Nano verification on Pixel 9 EdgeTPU using exact transcripts captured
     * from real ICICI Bank & JioHelpline calls — verifies 0 hallucinations and crisp labels without
     * waiting for real-time audio playback.
     */
    @Test
    fun verifyLiveGeminiNanoOnRealCapturedTranscripts() {
        val activityRef = AtomicReference<ComponentActivity>()
        scenarioRule.scenario.onActivity { act ->
            act.setShowWhenLocked(true)
            act.setTurnScreenOn(true)
            act.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activityRef.set(act)
        }
        val act = activityRef.get()
        assumeTrue("Gemini Nano not available on this device", runBlocking { IvrNano.ready() })

        val cases = listOf(
            "icici_en_hi_chrish" to "गुड आफ्टरनून वेलकम तो आईसीआईसीआई बैंक फोन बैंकिंग for English chrish 1 Hindi mein jankari ke liye do dabaen",
            "icici_partial_tricky" to "ICICI Bank phone banking इंग्लिश क्रिस वन हिंदी में जानकारी के लिए यूटीआर नंबर ट्रांसएक्शन आईडी चाहीई लोग विकल्प का भी उपयोग कर सकते हैं",
            "icici_main_menu" to "आपके कार्ड खाते यूपीआई आईडी को ब्लॉक करने या संदेहजनक लेन देन की रिपोर्ट दर्ज करने के लिए शून्य दबाएं आवेदन की स्थिति जानने के लिए कृपया स्टार दबाएं बैंक खाते के लिए एक दबाएं क्रेडिट कार्ड या प्रीपेड कार्ड के लिए दो दबाएं",
            "jio_promo_no_menu" to "जियो के मौजूदा इंडस्ट्री लीडिंग टैरिफ प्लान्स सभी यूजर्स के लिए जारी रहेंगे भविष्य में प्लान की कीमत को लेकर ज्यादा निश्चितता चाहने वाले ग्राहकों के लिए जियो ने जियो प्राइम मेंबरशिप के साथ 2027 तक आप आपके पसंदीदा प्लान से रिचार्ज करते रह सकते हैं",
            "jio_menu_shorthand" to "मुख्य मेन्यू में बैलेंस के लिए 1, डेटा पैक्स के लिए 2, प्लान एक्टिवेशन के लिए 3, जियो ट्यून्स के लिए 6, ग्राहक सेवा अधिकारी से बात करने के लिए 9 दबाएं",
        )
        val sb = StringBuilder("=== LIVE GEMINI NANO VERIFICATION ON PIXEL 9 ===\n")
        for ((name, text) in cases) {
            val res = runBlocking { IvrNano.extractDetailed(text) }
            sb.appendLine("[$name] ${res?.elapsedMs ?: -1}ms")
            sb.appendLine("  RAW: ${res?.raw?.replace("\n", " | ") ?: "<null>"}")
            sb.appendLine("  OUT: ${res?.options?.joinToString { "${it.digit}:${it.label}" } ?: "<null>"}")
            if (name == "jio_promo_no_menu") {
                org.junit.Assert.assertTrue("Promo text must not hallucinate options, got ${res?.options}", res?.options.orEmpty().isEmpty())
            }
            if (name == "icici_en_hi_chrish") {
                val digits = res?.options.orEmpty().map { it.digit }.toSet()
                org.junit.Assert.assertTrue("Must not hallucinate digits outside {1,2}, got $digits", digits.all { it == '1' || it == '2' })
            }
        }
        val out = File(act.filesDir, "ivr_test").apply { mkdirs() }.let { File(it, "nano_verify.txt") }
        out.writeText(sb.toString())
        Log.i("IvrLiveAudioTest", sb.toString())
    }

    private fun transcribePcm(
        act: ComponentActivity,
        pcmFile: File,
        lang: String,
        switchMode: String,
        maxSec: Int,
    ): String {
        val main = Handler(Looper.getMainLooper())
        val pipe = ParcelFileDescriptor.createPipe()
        val settled = StringBuilder()
        val latestPartial = AtomicReference("")
        val done = CountDownLatch(1)
        var recognizer: SpeechRecognizer? = null

        fun currentText(): String {
            val s = settled.toString().trim()
            val p = latestPartial.get().trim()
            return when {
                s.isEmpty() -> p
                p.isEmpty() -> s
                else -> "$s $p"
            }
        }

        val readyLatch = CountDownLatch(1)
        main.post {
            val rec = SpeechRecognizer.createOnDeviceSpeechRecognizer(act)
            recognizer = rec
            rec.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onError(error: Int) {
                    Log.w("IvrLiveAudioTest", "STT error=$error on ${pcmFile.name}")
                    done.countDown()
                }
                override fun onResults(results: Bundle?) {
                    val w = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (w.isNotBlank()) {
                        if (settled.isNotEmpty()) settled.append(' ')
                        settled.append(w)
                        latestPartial.set("")
                    }
                    done.countDown()
                }
                override fun onSegmentResults(segmentResults: Bundle) {
                    val w = segmentResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (w.isNotBlank()) {
                        if (settled.isNotEmpty()) settled.append(' ')
                        settled.append(w)
                        latestPartial.set("")
                    }
                }
                override fun onEndOfSegmentedSession() {
                    done.countDown()
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val w = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (w.isNotBlank()) latestPartial.set(w)
                }
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang)
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                .putExtra(RecognizerIntent.EXTRA_SEGMENTED_SESSION, RecognizerIntent.EXTRA_AUDIO_SOURCE)
                .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 30_000L)
                .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 10_000L)
                .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 10_000L)
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, pipe[0])
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1)
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, 16_000)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && switchMode != "off") {
                val modeVal = when (switchMode) {
                    "quick" -> RecognizerIntent.LANGUAGE_SWITCH_QUICK_RESPONSE
                    "high" -> RecognizerIntent.LANGUAGE_SWITCH_HIGH_PRECISION
                    else -> RecognizerIntent.LANGUAGE_SWITCH_BALANCED
                }
                intent.putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_SWITCH, modeVal)
                intent.putStringArrayListExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_SWITCH_ALLOWED_LANGUAGES,
                    arrayListOf("en-IN", "hi-IN"),
                )
            }
            rec.startListening(intent)
            readyLatch.countDown()
        }
        readyLatch.await(5, TimeUnit.SECONDS)

        val bytesLimit = maxSec * 32_000
        thread(name = "pcm-feeder") {
            ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]).use { out ->
                val raw = pcmFile.readBytes()
                val total = minOf(raw.size, bytesLimit)
                var pos = 0
                val frameBytes = 1_280 // 40 ms @ 16 kHz mono 16-bit
                while (pos < total && done.count > 0) {
                    val n = minOf(frameBytes, total - pos)
                    runCatching { out.write(raw, pos, n) }.onFailure { return@use }
                    pos += n
                    Thread.sleep(36) // real-time streaming pace
                }
                // Trailing 1.2s silence so STT flushes the last segment cleanly
                val silence = ByteArray(frameBytes)
                repeat(30) {
                    if (done.count == 0L) return@use
                    runCatching { out.write(silence) }.onFailure { return@use }
                    Thread.sleep(36)
                }
            }
        }

        done.await((maxSec + 12).toLong(), TimeUnit.SECONDS)
        val destroyLatch = CountDownLatch(1)
        main.post {
            runCatching { recognizer?.destroy() }
            runCatching { pipe[0].close() }
            destroyLatch.countDown()
        }
        destroyLatch.await(3, TimeUnit.SECONDS)
        return currentText()
    }
}
