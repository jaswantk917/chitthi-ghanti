package io.github.jaswantk917.ghanti.incall

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import kotlin.concurrent.thread

/**
 * Bridge between Tring's call screen and the companion app's active-call assist (IVR menu organizer
 * & Hold for Me). Only surfaces UI when the companion app is installed and reports assist ready.
 */
object CallAssistClient {
    /** IVR menu organizer is temporarily disabled; Hold for Me remains active. */
    const val IVR_ENABLED = false

    enum class Mode { Off, Ivr, Hold }
    enum class HoldStage { Listening, Music, Prompt, HumanReady }
    data class Option(val digit: Char, val label: String, val cached: Boolean = false)

    data class Ui(
        val available: Boolean = false,
        val mode: Mode = Mode.Off,
        val holdStage: HoldStage = HoldStage.Listening,
        val caption: String = "",
        val options: List<Option> = emptyList(),
        val path: String = "",
        val reason: String = "",
    )

    private const val ACTION_STATE = "io.github.jaswantk917.tring.ASSIST_STATE"
    private const val TAG = "CallAssistClient"

    private val _state = MutableStateFlow(Ui())
    val state: StateFlow<Ui> = _state

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var nanoWorker: Job? = null
    private var pendingTranscript: String = ""
    private var pendingNumber: String = ""
    private var pendingPath: String = ""
    private var pendingApp: Context? = null
    private var lastNanoRunMs: Long = 0L
    private var inForeground: Boolean = true
    private var activeNumber: String = ""
    private var lastNanoTranscript: String = ""
    private var nanoOptions: List<Option> = emptyList()
    private var nanoPath: String = ""
    private var savedCallVolume: Int? = null
    private var receiverRegistered = false

    /** called by InCallActivity so Gemini Nano only runs while Tring is foreground (avoids AICore Error 30) */
    fun setForeground(foreground: Boolean) {
        inForeground = foreground
        if (IVR_ENABLED && foreground && pendingTranscript.length >= 16 && _state.value.mode == Mode.Ivr) {
            ensureNanoWorker()
        }
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val mode = when (intent.getStringExtra("mode")) {
                "ivr" -> if (IVR_ENABLED) Mode.Ivr else Mode.Off
                "hold" -> Mode.Hold
                else -> Mode.Off
            }
            val stage = when (intent.getStringExtra("hold_stage")) {
                "music" -> HoldStage.Music
                "prompt" -> HoldStage.Prompt
                "human" -> HoldStage.HumanReady
                else -> HoldStage.Listening
            }
            val caption = intent.getStringExtra("caption").orEmpty()
            val transcript = intent.getStringExtra("transcript").orEmpty()
            val path = intent.getStringExtra("path").orEmpty()
            val reason = intent.getStringExtra("reason").orEmpty()
            val incomingOptions = parseOptions(intent.getStringExtra("options"))
            if (path != nanoPath || mode != Mode.Ivr) {
                nanoOptions = emptyList()
                nanoPath = path
                lastNanoTranscript = ""
                pendingTranscript = ""
                nanoWorker?.cancel()
                nanoWorker = null
            }
            if (mode == Mode.Hold && stage == HoldStage.HumanReady) {
                restoreVolume(context)
            }
            val merged = mergeOptions(incomingOptions, nanoOptions)
            _state.value = _state.value.copy(
                available = true,
                mode = mode,
                holdStage = stage,
                caption = caption,
                options = merged,
                path = path,
                reason = reason,
            )
            if (IVR_ENABLED && mode == Mode.Ivr && transcript.length >= 16 && transcript != lastNanoTranscript) {
                pendingApp = context.applicationContext
                pendingNumber = activeNumber
                pendingPath = path
                pendingTranscript = transcript
                if (inForeground) ensureNanoWorker()
            }
        }
    }

    /**
     * Conflated worker: never cancels an in-flight EdgeTPU inference when partial STT words keep
     * streaming every 200 ms. Instead waits briefly for a burst to settle (or runs every ~1.8 s
     * during nonstop speech), lets Nano finish, and loops once more if newer text arrived.
     */
    private fun ensureNanoWorker() {
        if (nanoWorker?.isActive == true) return
        nanoWorker = scope.launch {
            while (inForeground && _state.value.mode == Mode.Ivr) {
                val target = pendingTranscript
                val path = pendingPath
                val number = pendingNumber
                val app = pendingApp
                if (app == null || target.length < 16 || target == lastNanoTranscript || path != _state.value.path) break

                val sinceLast = android.os.SystemClock.elapsedRealtime() - lastNanoRunMs
                val waitMs = if (lastNanoRunMs == 0L || sinceLast >= 1_800L) 650L else (1_800L - sinceLast).coerceAtLeast(650L)
                delay(waitMs)

                if (!inForeground || _state.value.mode != Mode.Ivr || _state.value.path != path) break
                // Pick up the latest words that arrived during our brief settle delay
                val snapshot = pendingTranscript
                if (snapshot.length < 16 || snapshot == lastNanoTranscript) break
                lastNanoTranscript = snapshot
                lastNanoRunMs = android.os.SystemClock.elapsedRealtime()

                val extracted = IvrNano.extract(snapshot)
                if (extracted != null && extracted.isNotEmpty() && _state.value.mode == Mode.Ivr && _state.value.path == path) {
                    nanoOptions = mergeOptions(nanoOptions, extracted)
                    val merged = mergeOptions(_state.value.options, nanoOptions)
                    _state.value = _state.value.copy(options = merged)
                    savePolished(app, number, path, merged.filter { !it.cached })
                }
            }
        }
    }

    private fun mergeOptions(base: List<Option>, polished: List<Option>): List<Option> {
        if (polished.isEmpty()) return base
        val byDigit = LinkedHashMap<Char, Option>()
        // Drop cached placeholders once live Nano options arrive
        base.filter { !it.cached }.forEach { byDigit[it.digit] = it }
        polished.forEach { byDigit[it.digit] = it }
        return byDigit.values.toList()
    }

    private fun savePolished(app: Context, number: String, path: String, options: List<Option>) {
        if (number.isBlank() || options.isEmpty()) return
        val json = JSONArray().apply {
            options.forEach { put(JSONObject().put("d", it.digit.toString()).put("l", it.label)) }
        }.toString()
        thread(name = "assist-save") {
            runCatching {
                app.contentResolver.call(
                    providerUri(), "assist_save", number,
                    Bundle().apply { putString("path", path); putString("options", json) },
                )
            }
        }
    }

    fun listen(context: Context) {
        if (receiverRegistered) return
        val app = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            app.registerReceiver(receiver, IntentFilter(ACTION_STATE), Context.RECEIVER_EXPORTED)
        } else {
            app.registerReceiver(receiver, IntentFilter(ACTION_STATE))
        }
        receiverRegistered = true
        refreshAvailability(app)
    }

    fun unlisten(context: Context) {
        if (!receiverRegistered) return
        runCatching { context.applicationContext.unregisterReceiver(receiver) }
        receiverRegistered = false
    }

    fun refreshAvailability(context: Context) {
        val app = context.applicationContext
        if (!Recorder.installed(app)) {
            _state.value = Ui(available = false)
            return
        }
        thread(name = "assist-check") {
            val ready = runCatching {
                app.contentResolver.call(providerUri(), "assist_status", null, null)?.getBoolean("ready") == true
            }.getOrDefault(false)
            _state.value = _state.value.copy(available = ready)
        }
    }

    fun startIvr(context: Context, number: String) {
        if (!IVR_ENABLED) return
        val app = context.applicationContext
        activeNumber = number
        nanoOptions = emptyList()
        nanoPath = ""
        lastNanoTranscript = ""
        pendingTranscript = ""
        lastNanoRunMs = 0L
        nanoWorker?.cancel()
        nanoWorker = null
        restoreVolume(app)
        _state.value = _state.value.copy(mode = Mode.Ivr, caption = "", options = emptyList(), path = "", reason = "")
        thread(name = "assist-start-ivr") {
            val started = runCatching {
                app.contentResolver.call(
                    providerUri(), "assist_start", number, Bundle().apply { putString("mode", "ivr") },
                )?.getBoolean("started") == true
            }.onFailure { Log.w(TAG, "couldn't start IVR assist", it) }.getOrDefault(false)
            if (!started) _state.value = _state.value.copy(mode = Mode.Off)
        }
    }

    fun startHold(context: Context, number: String) {
        val app = context.applicationContext
        Calls.mute(true)
        quietCallVolume(app)
        _state.value = _state.value.copy(mode = Mode.Hold, holdStage = HoldStage.Listening, caption = "", options = emptyList(), reason = "")
        thread(name = "assist-start-hold") {
            val started = runCatching {
                app.contentResolver.call(
                    providerUri(), "assist_start", number, Bundle().apply { putString("mode", "hold") },
                )?.getBoolean("started") == true
            }.onFailure { Log.w(TAG, "couldn't start Hold for Me", it) }.getOrDefault(false)
            if (!started) {
                Calls.mute(false)
                restoreVolume(app)
                _state.value = _state.value.copy(mode = Mode.Off)
            }
        }
    }

    fun returnFromHold(context: Context) {
        val app = context.applicationContext
        Calls.mute(false)
        restoreVolume(app)
        stop(app)
    }

    fun onTone(context: Context, digit: Char) {
        if (!IVR_ENABLED || _state.value.mode != Mode.Ivr) return
        val app = context.applicationContext
        thread(name = "assist-tone") {
            runCatching { app.contentResolver.call(providerUri(), "assist_tone", digit.toString(), null) }
        }
    }

    fun stop(context: Context) {
        val app = context.applicationContext
        nanoWorker?.cancel()
        nanoWorker = null
        nanoOptions = emptyList()
        lastNanoTranscript = ""
        pendingTranscript = ""
        lastNanoRunMs = 0L
        restoreVolume(app)
        val wasOn = _state.value.mode != Mode.Off
        _state.value = _state.value.copy(mode = Mode.Off, holdStage = HoldStage.Listening, caption = "", options = emptyList(), path = "", reason = "")
        if (!wasOn) return
        thread(name = "assist-stop") {
            runCatching { app.contentResolver.call(providerUri(), "assist_stop", null, null) }
        }
    }

    private fun quietCallVolume(context: Context) {
        runCatching {
            val audio = context.getSystemService(AudioManager::class.java)
            if (savedCallVolume == null) savedCallVolume = audio.getStreamVolume(AudioManager.STREAM_VOICE_CALL)
            val minVol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) audio.getStreamMinVolume(AudioManager.STREAM_VOICE_CALL) else 1
            audio.setStreamVolume(AudioManager.STREAM_VOICE_CALL, minVol, 0)
        }
    }

    private fun restoreVolume(context: Context) {
        val prev = savedCallVolume ?: return
        savedCallVolume = null
        runCatching {
            context.getSystemService(AudioManager::class.java).setStreamVolume(AudioManager.STREAM_VOICE_CALL, prev, 0)
        }
    }

    private fun providerUri() = Uri.parse("content://${Recorder.PACKAGE}.recordings")

    internal fun parseOptions(raw: String?): List<Option> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val d = obj.optString("d").firstOrNull() ?: continue
                    val l = obj.optString("l").takeIf { it.isNotBlank() } ?: continue
                    add(Option(d, l, cached = obj.optBoolean("c", false)))
                }
            }
        }.getOrDefault(emptyList())
    }
}
