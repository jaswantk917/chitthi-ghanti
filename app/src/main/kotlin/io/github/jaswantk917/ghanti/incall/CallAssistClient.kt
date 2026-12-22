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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import kotlin.concurrent.thread

/**
 * Bridge between Tring's call screen and the companion app's active-call assist (IVR menu organizer
 * & Hold for Me). Only surfaces UI when the companion app is installed and reports assist ready.
 */
object CallAssistClient {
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

    private var savedCallVolume: Int? = null
    private var receiverRegistered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val mode = when (intent.getStringExtra("mode")) {
                "ivr" -> Mode.Ivr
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
            val path = intent.getStringExtra("path").orEmpty()
            val reason = intent.getStringExtra("reason").orEmpty()
            val options = parseOptions(intent.getStringExtra("options"))
            if (mode == Mode.Hold && stage == HoldStage.HumanReady) {
                restoreVolume(context)
            }
            _state.value = _state.value.copy(
                available = true,
                mode = mode,
                holdStage = stage,
                caption = caption,
                options = options,
                path = path,
                reason = reason,
            )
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
        val app = context.applicationContext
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
        if (_state.value.mode != Mode.Ivr) return
        val app = context.applicationContext
        thread(name = "assist-tone") {
            runCatching { app.contentResolver.call(providerUri(), "assist_tone", digit.toString(), null) }
        }
    }

    fun stop(context: Context) {
        val app = context.applicationContext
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
