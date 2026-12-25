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
import io.github.jaswantk917.ghanti.GhantiApp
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
 * Active-call assistant state for Tring:
 * - **Standalone IVR Catalog** (works on every Play Store install, no Tring++ needed): offline
 *   Indian public helpline menus, submenu & Back navigation, and highlighted path to a live agent.
 * - **Live Assist** (when Tring++ is installed & ready): seamlessly layers real-time downlink STT +
 *   on-device Gemini Nano menu discovery + Hold for Me on top of the catalog.
 */
object CallAssistClient {
    enum class Mode { Off, Ivr, Hold }
    enum class HoldStage { Listening, Music, Prompt, HumanReady }

    data class Option(
        val digit: Char,
        val label: String,
        val cached: Boolean = false,
        val action: IvrAction = IvrAction.Sub,
    )

    data class Ui(
        val available: Boolean = false,
        val mode: Mode = Mode.Off,
        val holdStage: HoldStage = HoldStage.Listening,
        val caption: String = "",
        val options: List<Option> = emptyList(),
        val path: String = "",
        val reason: String = "",
        val liveConnected: Boolean = false,
        val helplineName: String = "",
        val confidence: Float = 0f,
        val agentPath: String? = null,
        val awaitingInput: Boolean = false,
        val voted: Boolean? = null,
    )

    /** Offered quietly in Recents after a public helpline call ends (1-tap share or Worked/Changed vote). */
    data class PostCallOffer(
        val number: String,
        val brand: String,
        val paths: Map<String, List<IvrMenuOption>>,
        val fromLiveDiscovery: Boolean,
        val usedCatalog: Boolean,
    )

    private const val ACTION_STATE = "io.github.jaswantk917.tring.ASSIST_STATE"
    private const val TAG = "CallAssistClient"
    private const val MAX_PATH_DEPTH = 8

    private val _state = MutableStateFlow(Ui())
    val state: StateFlow<Ui> = _state

    private val _postCall = MutableStateFlow<PostCallOffer?>(null)
    val postCall: StateFlow<PostCallOffer?> = _postCall

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var nanoWorker: Job? = null
    private var pendingTranscript: String = ""
    private var pendingNumber: String = ""
    private var pendingPath: String = ""
    private var pendingApp: Context? = null
    private var lastNanoRunMs: Long = 0L
    private var inForeground: Boolean = true
    private var activeNumber: String = ""
    private var activeCatalogEntry: HelplineEntry? = null
    private var discoveredBrand: String = ""
    private val discoveredPaths = LinkedHashMap<String, List<IvrMenuOption>>()
    private var usedCatalogOptions: Boolean = false
    private var lastNanoTranscript: String = ""
    private var nanoOptions: List<Option> = emptyList()
    private var nanoPath: String = ""
    private var savedCallVolume: Int? = null
    private var receiverRegistered = false

    private fun catalogOrNull(): IvrCatalog? = runCatching { GhantiApp.instance.ivrCatalog }.getOrNull()

    fun hasCatalogMenu(number: String): Boolean = catalogOrNull()?.hasMenu(number) == true

    /** called by InCallActivity so Gemini Nano only runs while Tring is foreground (avoids AICore Error 30) */
    fun setForeground(foreground: Boolean) {
        inForeground = foreground
        if (foreground && pendingTranscript.length >= 16 && _state.value.mode == Mode.Ivr) {
            ensureNanoWorker()
        }
    }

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
            val transcript = intent.getStringExtra("transcript").orEmpty()
            val path = intent.getStringExtra("path").orEmpty()
            val reason = intent.getStringExtra("reason").orEmpty()
            val brand = intent.getStringExtra("brand").orEmpty()
            val awaitingInput = intent.getBooleanExtra("awaiting_input", false)
            val incomingOptions = parseOptions(intent.getStringExtra("options"))

            if (brand.isNotBlank() && discoveredBrand.isBlank()) discoveredBrand = brand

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

            // If Tring++ stopped while standalone catalog mode is active, don't wipe the catalog UI
            if (mode == Mode.Off && !_state.value.liveConnected && _state.value.mode == Mode.Ivr && activeCatalogEntry != null) {
                return
            }

            val mergedLive = mergeOptions(incomingOptions, nanoOptions)
            val liveDiscovered = mergedLive.filter { !it.cached }
            if (mode == Mode.Ivr && liveDiscovered.isNotEmpty()) {
                discoveredPaths[path] = liveDiscovered.map { IvrMenuOption(it.digit, it.label, it.action) }
            }

            val entry = activeCatalogEntry
            val displayedOptions = if (mode == Mode.Ivr && mergedLive.isEmpty() && entry != null) {
                catalogOptionsAt(entry, path)
            } else {
                mergedLive
            }

            _state.value = _state.value.copy(
                available = true,
                mode = mode,
                holdStage = stage,
                caption = caption,
                options = displayedOptions,
                path = path,
                reason = reason,
                liveConnected = mode != Mode.Off,
                helplineName = entry?.name?.ifBlank { discoveredBrand } ?: discoveredBrand,
                confidence = entry?.confidence ?: 0f,
                agentPath = if (mode == Mode.Ivr) entry?.shortestPathToAgent(path) else null,
                awaitingInput = awaitingInput,
            )
            if (mode == Mode.Ivr && transcript.length >= 16 && transcript != lastNanoTranscript) {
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
                val snapshot = pendingTranscript
                if (snapshot.length < 16 || snapshot == lastNanoTranscript) break
                lastNanoTranscript = snapshot
                lastNanoRunMs = android.os.SystemClock.elapsedRealtime()

                val extracted = IvrNano.extract(snapshot)
                if (extracted != null && extracted.isNotEmpty() && _state.value.mode == Mode.Ivr && _state.value.path == path) {
                    nanoOptions = mergeOptions(nanoOptions, extracted)
                    val merged = mergeOptions(_state.value.options, nanoOptions)
                    val liveOnly = merged.filter { !it.cached }
                    if (liveOnly.isNotEmpty()) {
                        discoveredPaths[path] = liveOnly.map { IvrMenuOption(it.digit, it.label, it.action) }
                    }
                    _state.value = _state.value.copy(options = merged)
                    savePolished(app, number, path, liveOnly)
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
            options.forEach {
                put(
                    JSONObject()
                        .put("d", it.digit.toString())
                        .put("l", it.label)
                        .put("a", it.action.wire),
                )
            }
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
            _state.value = _state.value.copy(available = false)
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
        activeNumber = number
        activeCatalogEntry = catalogOrNull()?.lookup(number)
        discoveredBrand = activeCatalogEntry?.name.orEmpty()
        discoveredPaths.clear()
        usedCatalogOptions = false
        nanoOptions = emptyList()
        nanoPath = ""
        lastNanoTranscript = ""
        pendingTranscript = ""
        lastNanoRunMs = 0L
        nanoWorker?.cancel()
        nanoWorker = null
        restoreVolume(app)

        val entry = activeCatalogEntry
        val initialOptions = catalogOptionsAt(entry, "")
        val hasCatalog = entry != null && entry.paths.isNotEmpty()
        val hasCompanion = Recorder.installed(app)

        if (!hasCatalog && !hasCompanion) {
            _state.value = _state.value.copy(mode = Mode.Off)
            return
        }

        _state.value = _state.value.copy(
            mode = Mode.Ivr,
            caption = "",
            options = initialOptions,
            path = "",
            reason = "",
            liveConnected = false,
            helplineName = entry?.name.orEmpty(),
            confidence = entry?.confidence ?: 0f,
            agentPath = entry?.shortestPathToAgent(""),
            awaitingInput = false,
            voted = null,
        )

        if (!hasCompanion) return

        thread(name = "assist-start-ivr") {
            val started = runCatching {
                app.contentResolver.call(
                    providerUri(), "assist_start", number, Bundle().apply { putString("mode", "ivr") },
                )?.getBoolean("started") == true
            }.onFailure { Log.w(TAG, "couldn't start live IVR assist", it) }.getOrDefault(false)
            if (started) {
                _state.value = _state.value.copy(liveConnected = true)
            } else if (!hasCatalog) {
                _state.value = _state.value.copy(mode = Mode.Off)
            }
        }
    }

    fun startHold(context: Context, number: String) {
        val app = context.applicationContext
        if (!Recorder.installed(app)) return
        Calls.mute(true)
        quietCallVolume(app)
        _state.value = _state.value.copy(
            mode = Mode.Hold,
            holdStage = HoldStage.Listening,
            caption = "",
            options = emptyList(),
            reason = "",
            agentPath = null,
            awaitingInput = false,
        )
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
        val cur = _state.value
        if (cur.mode != Mode.Ivr) return
        val chosen = cur.options.firstOrNull { it.digit == digit }
        if (chosen?.cached == true) usedCatalogOptions = true

        val resolvedAction = chosen?.action ?: if (cur.awaitingInput) null else IvrAction.Sub
        val nextPath = computeNextPath(cur.path, digit, resolvedAction, cur.awaitingInput)

        if (!cur.liveConnected) {
            val entry = activeCatalogEntry
            val nextOptions = if (resolvedAction == IvrAction.Repeat || resolvedAction == IvrAction.Agent || resolvedAction == null) {
                cur.options
            } else {
                catalogOptionsAt(entry, nextPath)
            }
            _state.value = cur.copy(
                path = nextPath,
                options = nextOptions,
                agentPath = entry?.shortestPathToAgent(nextPath),
            )
            return
        }

        val app = context.applicationContext
        val extras = resolvedAction?.let { Bundle().apply { putString("action", it.wire) } }
        thread(name = "assist-tone") {
            runCatching { app.contentResolver.call(providerUri(), "assist_tone", digit.toString(), extras) }
        }
    }

    /**
     * 1-tap Back pill in the IVR header:
     * - If the current level defines an explicit Back DTMF key (e.g. `*` for Previous menu), sends
     *   that DTMF tone and navigates back in lockstep.
     * - Otherwise pops the local menu breadcrumb so the user is never stuck in a dead-end submenu.
     */
    fun goBack(context: Context, sendDtmf: (Char) -> Unit) {
        val cur = _state.value
        if (cur.mode != Mode.Ivr || cur.path.isEmpty()) return
        val explicitBack = cur.options.firstOrNull { it.action == IvrAction.Back }
            ?: activeCatalogEntry?.backOptionAt(cur.path)?.let { Option(it.digit, it.label, cached = true, action = it.action) }
        if (explicitBack != null) {
            sendDtmf(explicitBack.digit)
            onTone(context, explicitBack.digit)
            return
        }
        val parent = cur.path.dropLast(1)
        val entry = activeCatalogEntry
        _state.value = cur.copy(
            path = parent,
            options = catalogOptionsAt(entry, parent),
            agentPath = entry?.shortestPathToAgent(parent),
            awaitingInput = false,
        )
    }

    /** Records an in-call Worked / Changed vote for the active catalog helpline. */
    fun voteInCall(worked: Boolean) {
        val number = activeNumber
        if (number.isBlank()) return
        _state.value = _state.value.copy(voted = worked)
        val catalog = catalogOrNull() ?: return
        thread(name = "ivr-vote-incall", isDaemon = true) {
            catalog.recordVote(number, worked)
        }
    }

    fun dismissPostCall() {
        _postCall.value = null
    }

    fun submitPostCallVote(worked: Boolean) {
        val offer = _postCall.value ?: return
        _postCall.value = null
        val catalog = catalogOrNull() ?: return
        thread(name = "ivr-postcall-vote", isDaemon = true) {
            catalog.recordVote(offer.number, worked)
        }
    }

    fun submitPostCallDonation(brandOverride: String? = null, onDone: (DonationOutcome) -> Unit = {}) {
        val offer = _postCall.value ?: return
        _postCall.value = null
        val catalog = catalogOrNull() ?: return
        val brand = brandOverride?.trim()?.takeIf { it.length >= 2 } ?: offer.brand
        thread(name = "ivr-postcall-donate", isDaemon = true) {
            val outcome = catalog.donateMenu(offer.number, brand, offer.paths)
            scope.launch { onDone(outcome) }
        }
    }

    fun stop(context: Context) {
        val app = context.applicationContext
        val prevState = _state.value
        val wasIvr = prevState.mode == Mode.Ivr
        val wasLive = prevState.liveConnected
        val finishedNumber = activeNumber
        val finishedBrand = discoveredBrand.ifBlank { activeCatalogEntry?.name.orEmpty() }
        val finishedPaths = LinkedHashMap(discoveredPaths)
        val finishedUsedCatalog = usedCatalogOptions
        val finishedVoted = prevState.voted

        nanoWorker?.cancel()
        nanoWorker = null
        nanoOptions = emptyList()
        lastNanoTranscript = ""
        pendingTranscript = ""
        lastNanoRunMs = 0L
        activeNumber = ""
        activeCatalogEntry = null
        discoveredBrand = ""
        discoveredPaths.clear()
        usedCatalogOptions = false
        restoreVolume(app)

        val wasOn = prevState.mode != Mode.Off
        _state.value = prevState.copy(
            mode = Mode.Off,
            holdStage = HoldStage.Listening,
            caption = "",
            options = emptyList(),
            path = "",
            reason = "",
            liveConnected = false,
            helplineName = "",
            confidence = 0f,
            agentPath = null,
            awaitingInput = false,
            voted = null,
        )

        if (wasIvr && finishedNumber.isNotBlank()) {
            maybeOfferPostCall(finishedNumber, finishedBrand, finishedPaths, finishedUsedCatalog, finishedVoted)
        }

        if (!wasOn || !wasLive) return
        thread(name = "assist-stop") {
            runCatching { app.contentResolver.call(providerUri(), "assist_stop", null, null) }
        }
    }

    private fun maybeOfferPostCall(
        number: String,
        brand: String,
        paths: Map<String, List<IvrMenuOption>>,
        usedCatalog: Boolean,
        alreadyVoted: Boolean?,
    ) {
        val catalog = catalogOrNull() ?: return
        if (!catalog.isPublicHelpline(number)) return
        val displayBrand = brand.ifBlank { catalog.nameFor(number) ?: IvrCatalog.normalizeNumber(number).orEmpty() }

        if (paths.isNotEmpty()) {
            val autoShare = runCatching { GhantiApp.instance.prefs.settings.value.sharePublicMenus }.getOrDefault(false)
            if (autoShare) {
                thread(name = "ivr-auto-share", isDaemon = true) {
                    catalog.donateMenu(number, displayBrand, paths)
                }
            } else {
                _postCall.value = PostCallOffer(
                    number = number,
                    brand = displayBrand,
                    paths = paths,
                    fromLiveDiscovery = true,
                    usedCatalog = usedCatalog,
                )
            }
        } else if (usedCatalog && alreadyVoted == null) {
            _postCall.value = PostCallOffer(
                number = number,
                brand = displayBrand,
                paths = emptyMap(),
                fromLiveDiscovery = false,
                usedCatalog = true,
            )
        }
    }

    internal fun computeNextPath(
        currentPath: String,
        digit: Char,
        action: IvrAction?,
        awaitingInput: Boolean,
    ): String = when {
        action == IvrAction.Back -> currentPath.dropLast(1)
        action == IvrAction.Main -> ""
        action == IvrAction.Repeat || action == IvrAction.Agent -> currentPath
        action == null && awaitingInput -> currentPath
        else -> if (currentPath.length < MAX_PATH_DEPTH) currentPath + digit else currentPath
    }

    private fun catalogOptionsAt(entry: HelplineEntry?, path: String): List<Option> =
        entry?.optionsAt(path).orEmpty().map { Option(it.digit, it.label, cached = true, action = it.action) }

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
                    val action = if (obj.has("a")) {
                        IvrAction.fromWire(obj.optString("a"))
                    } else {
                        IvrAction.classify(l)
                    }
                    add(Option(d, l, cached = obj.optBoolean("c", false), action = action))
                }
            }
        }.getOrDefault(emptyList())
    }
}
