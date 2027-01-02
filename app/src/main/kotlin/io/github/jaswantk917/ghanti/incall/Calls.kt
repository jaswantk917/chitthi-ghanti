package io.github.jaswantk917.ghanti.incall

import android.content.Context
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.DisconnectCause
import android.telecom.PhoneAccountHandle
import android.telecom.VideoProfile
import io.github.jaswantk917.ghanti.GhantiApp
import io.github.jaswantk917.ghanti.data.Contacts
import io.github.jaswantk917.ghanti.data.FullPhotos
import io.github.jaswantk917.ghanti.data.Person
import io.github.jaswantk917.ghanti.screen.Outcome
import io.github.jaswantk917.ghanti.ui.incall.CallPhotos
import io.github.jaswantk917.ghanti.ui.incall.Picks
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class Phase { Ringing, Dialing, Active, Holding, ChooseSim, Screening, Ended }

/** One call as the screen needs it; rebuilt on every Telecom callback so Compose sees each change. */
data class CallUi(
    val call: Call,
    val phase: Phase,
    val number: String,
    val person: Person?,
    /** the name the network sent, e.g. Jio's caller name */
    val networkName: String?,
    val connectedAt: Long,
    /** when Telecom first saw it; the call log dates the call by this, so memos key on it */
    val createdAt: Long,
    val outcome: Outcome?,
    val canHold: Boolean,
    val canMerge: Boolean,
    val canSwap: Boolean,
    val isConference: Boolean,
    val sims: List<PhoneAccountHandle>,
    /** for a conference: the people in it, each still its own call in Telecom */
    val participants: List<CallUi> = emptyList(),
    /** a participant that can be taken back out to talk privately */
    val canSplit: Boolean = false,
    /** a participant that can be dropped while the rest carry on */
    val canDrop: Boolean = false,
    /** a number with a wait (;) stopped here: the tones still to send once you say so */
    val waitingTones: String? = null,
    /** Tring Recorder answered it first and has handed it back */
    val screened: Boolean = false,
) {
    val title: String get() = if (participants.isNotEmpty()) names(participants.map { it.title }) else person?.name ?: networkName ?: number.ifBlank { "Private number" }
    val silenced get() = outcome?.rang == false && !screened
}

internal fun names(all: List<String>) = when (all.size) {
    1 -> all[0]
    2 -> "${all[0]} & ${all[1]}"
    else -> all.dropLast(1).joinToString(", ") + " & " + all.last()
}

/** [dropped]: the network lost it mid-call, rather than either of you hanging up */
data class Ended(val title: String, val connectedAt: Long, val endedAt: Long, val dropped: Boolean = false)

/**
 * Short-lived optimistic override for local audio toggles (Speaker route & Mute) so tapping gives
 * instant frame-0 UI feedback instead of waiting 200-500ms for Android Telecom's audio HAL callback.
 */
data class PendingAudio(
    val route: Int? = null,
    val routeBaseline: Int? = null,
    val routeSetAtMs: Long = 0L,
    val muted: Boolean? = null,
    val mutedSetAtMs: Long = 0L,
)

object Calls {
    internal const val PENDING_AUDIO_TTL_MS = 1_500L

    /** each call with who its number belonged to when last looked up */
    private val tracked = LinkedHashMap<Call, Pair<String, Person?>>()
    private var context: Context? = null
    /** a conference's names, kept for its "Call ended" beat: the people leave before the conference does */
    private val conferenceNames = HashMap<Call, String>()
    private val waitingTones = HashMap<Call, String>()
    private val _calls = MutableStateFlow<List<CallUi>>(emptyList())
    val calls: StateFlow<List<CallUi>> = _calls
    private val _screening = MutableStateFlow<CallUi?>(null)
    /** The active call currently held by Tring++ in Tap & Talk, Voicemail, or Screening. */
    val screening: StateFlow<CallUi?> = _screening
    private val _audio = MutableStateFlow<CallAudioState?>(null)
    val audio: StateFlow<CallAudioState?> = _audio
    private val _pendingAudio = MutableStateFlow(PendingAudio())
    val pendingAudio: StateFlow<PendingAudio> = _pendingAudio
    /** Last active non-speaker audio route, so turning speaker off never dumps audio onto a background-connected watch. */
    private var previousNonSpeakerRoute: Int = CallAudioState.ROUTE_WIRED_OR_EARPIECE
    private val _ended = MutableStateFlow<Ended?>(null)
    /** the call that just finished, for the "Call ended" beat */
    val ended: StateFlow<Ended?> = _ended

    internal var service: GhantiInCallService? = null

    internal fun track(context: Context, call: Call) {
        this.context = context.applicationContext
        val number = numberOf(call)
        tracked[call] = number to lookup(context, number)
        // the photo page reads the contact's photo now, so it's ready when the call screen opens
        CallPhotos.preload(context, tracked[call]?.second?.let { it.fullPhoto ?: it.photo })
        // a contact with only their small photo gets the full one fetched, for their next call
        if (tracked[call]?.second != null) FullPhotos.askFor(context, number)
        _ended.value = null
        publish()
    }

    internal fun untrack(call: Call) {
        val gone = _calls.value.firstOrNull { it.call == call }
        tracked.remove(call)
        if (tracked.isEmpty() && gone != null && gone.phase != Phase.Ringing) {
            val cause = call.details.disconnectCause?.code
            val dropped = gone.connectedAt > 0 && cause == DisconnectCause.ERROR
            _ended.value = Ended(conferenceNames[call] ?: gone.title, gone.connectedAt, System.currentTimeMillis(), dropped)
            // only when the last call goes (a merge closes the calls it swallows while the conference carries on),
            // and not when you hung up yourself: the end button already gave its thud
            val yours = call.details.disconnectCause?.code == DisconnectCause.LOCAL
            if (gone.connectedAt > 0 && !yours) service?.let(CallBuzz::ended)
        }
        conferenceNames.remove(call)
        waitingTones.remove(call)
        if (tracked.isEmpty()) {
            previousNonSpeakerRoute = CallAudioState.ROUTE_WIRED_OR_EARPIECE
            _pendingAudio.value = PendingAudio()
        }
        publish()
    }

    internal fun setAudio(state: CallAudioState?) {
        _audio.value = state
        onAudioRoute(state?.route)
        _pendingAudio.value = reconcilePendingAudio(
            pending = _pendingAudio.value,
            actualRoute = state?.route,
            actualMuted = state?.isMuted,
            nowMs = System.currentTimeMillis(),
        )
    }

    internal fun expirePendingAudio(nowMs: Long = System.currentTimeMillis()) {
        val cur = _pendingAudio.value
        val nextRoute = if (cur.route != null && nowMs - cur.routeSetAtMs < PENDING_AUDIO_TTL_MS) cur.route else null
        val nextMuted = if (cur.muted != null && nowMs - cur.mutedSetAtMs < PENDING_AUDIO_TTL_MS) cur.muted else null
        if (nextRoute != cur.route || nextMuted != cur.muted) {
            _pendingAudio.value = PendingAudio(
                route = nextRoute,
                routeBaseline = if (nextRoute != null) cur.routeBaseline else null,
                routeSetAtMs = if (nextRoute != null) cur.routeSetAtMs else 0L,
                muted = nextMuted,
                mutedSetAtMs = if (nextMuted != null) cur.mutedSetAtMs else 0L,
            )
        }
    }

    internal fun routeMatches(actual: Int, requested: Int): Boolean =
        actual == requested ||
            (requested == CallAudioState.ROUTE_WIRED_OR_EARPIECE &&
                (actual == CallAudioState.ROUTE_EARPIECE || actual == CallAudioState.ROUTE_WIRED_HEADSET))

    internal fun reconcilePendingAudio(
        pending: PendingAudio,
        actualRoute: Int?,
        actualMuted: Boolean?,
        nowMs: Long,
    ): PendingAudio {
        if (actualRoute == null && actualMuted == null) return PendingAudio()
        val keepRoute = pending.route != null &&
            actualRoute != null &&
            nowMs - pending.routeSetAtMs < PENDING_AUDIO_TTL_MS &&
            !routeMatches(actualRoute, pending.route) &&
            !(
                (actualRoute == CallAudioState.ROUTE_WIRED_HEADSET || actualRoute == CallAudioState.ROUTE_BLUETOOTH) &&
                    actualRoute != pending.routeBaseline
                )
        val keepMuted = pending.muted != null &&
            actualMuted != null &&
            nowMs - pending.mutedSetAtMs < PENDING_AUDIO_TTL_MS &&
            actualMuted != pending.muted
        return PendingAudio(
            route = if (keepRoute) pending.route else null,
            routeBaseline = if (keepRoute) pending.routeBaseline else null,
            routeSetAtMs = if (keepRoute) pending.routeSetAtMs else 0L,
            muted = if (keepMuted) pending.muted else null,
            mutedSetAtMs = if (keepMuted) pending.mutedSetAtMs else 0L,
        )
    }

    internal fun effectiveRoute(
        actualRoute: Int?,
        pending: PendingAudio,
        nowMs: Long = System.currentTimeMillis(),
    ): Int =
        if (pending.route != null && nowMs - pending.routeSetAtMs < PENDING_AUDIO_TTL_MS) {
            pending.route
        } else {
            actualRoute ?: CallAudioState.ROUTE_EARPIECE
        }

    internal fun effectiveMuted(
        actualMuted: Boolean?,
        pending: PendingAudio,
        nowMs: Long = System.currentTimeMillis(),
    ): Boolean =
        if (pending.muted != null && nowMs - pending.mutedSetAtMs < PENDING_AUDIO_TTL_MS) {
            pending.muted
        } else {
            actualMuted == true
        }

    internal fun onAudioRoute(route: Int?) {
        when {
            route == null -> previousNonSpeakerRoute = CallAudioState.ROUTE_WIRED_OR_EARPIECE
            route != CallAudioState.ROUTE_SPEAKER -> previousNonSpeakerRoute = route
        }
    }

    /** Route to return to when turning speaker off: only Bluetooth if the call was actually on Bluetooth beforehand. */
    internal fun returnFromSpeakerRoute(audio: CallAudioState?): Int =
        returnFromSpeakerRoute(previousNonSpeakerRoute, audio?.supportedRouteMask ?: 0)

    internal fun returnFromSpeakerRoute(previousRoute: Int, supportedRouteMask: Int): Int =
        if (previousRoute == CallAudioState.ROUTE_BLUETOOTH &&
            supportedRouteMask and CallAudioState.ROUTE_BLUETOOTH != 0
        ) {
            CallAudioState.ROUTE_BLUETOOTH
        } else {
            CallAudioState.ROUTE_WIRED_OR_EARPIECE
        }

    internal fun publish() {
        // a call's number can change under it: when a conference drops to one person, the network
        // turns the conference into that person's call, so look them up again
        context?.let { context ->
            tracked.entries.forEach { entry ->
                val number = numberOf(entry.key)
                if (number != entry.value.first) entry.setValue(number to lookup(context, number))
            }
        }
        val before = _calls.value.associate { it.call to it.phase }
        val all = tracked.map { (call, known) -> describe(call, known.second) }
        val byCall = all.associateBy { it.call }
        _screening.value = all.firstOrNull { it.phase == Phase.Screening }
        // merged calls live inside their conference: Telecom keeps them as children, still "active",
        // and listing them beside it made one look like it was still going and the other look swappable
        _calls.value = all.filter { it.call.parent?.let { parent -> parent !in tracked } ?: true }
            .map { ui ->
                val people = ui.call.children.mapNotNull { byCall[it] }.filter { it.phase != Phase.Ended }
                if (people.isEmpty()) ui else ui.copy(isConference = true, participants = people).also { conferenceNames[ui.call] = it.title }
            }
            .filter { it.phase != Phase.Ended && it.phase != Phase.Screening }
            // the call needing a decision first, then the live one
            .sortedBy { it.phase.ordinal }
        // the other side picked up
        if (_calls.value.any { before[it.call] == Phase.Dialing && it.phase == Phase.Active }) service?.let(CallBuzz::connected)
    }

    /** the one the main screen is about: see [mainOf] */
    val primary get() = _calls.value.let { calls -> mainOf(calls.map { it.phase })?.let(calls::get) }
    /** the one ringing, alone or over another call */
    val ringing get() = _calls.value.firstOrNull { it.phase == Phase.Ringing }
    /** the one you're on: talking, calling out, or holding */
    val live get() = _calls.value.firstOrNull { it.phase == Phase.Active }
        ?: _calls.value.firstOrNull { it.phase != Phase.Ringing }

    /**
     * Which of the calls the main screen is about. The one you're talking on stays put when another
     * rings over it: the new caller waits in a card above, so mute, speaker and the end button stay
     * where they were. With nobody to talk to, a ringing call has the page (a held call waits above it).
     */
    fun mainOf(phases: List<Phase>): Int? = listOf(
        { p: Phase -> p == Phase.Active },
        { p: Phase -> p == Phase.Dialing || p == Phase.ChooseSim },
        { p: Phase -> p == Phase.Ringing },
        { _: Phase -> true },
    ).firstNotNullOfOrNull { wanted -> phases.indexOfFirst(wanted).takeIf { it >= 0 } }

    fun answer(call: Call) = call.answer(VideoProfile.STATE_AUDIO_ONLY)
    // a handed-back call is already connected underneath, so it can only be hung up
    fun decline(call: Call) = if (ScreenHandoff.wasScreened(call)) call.disconnect() else call.reject(false, null)
    /** Telecom hands the text to the SMS app to send */
    fun declineWith(call: Call, text: String) = if (ScreenHandoff.wasScreened(call)) call.disconnect() else call.reject(true, text)
    fun hangUp(call: Call) = call.disconnect()
    fun hold(call: Call, on: Boolean) = if (on) call.hold() else call.unhold()
    fun mute(on: Boolean) {
        val s = service ?: return
        _pendingAudio.value = _pendingAudio.value.copy(
            muted = on,
            mutedSetAtMs = System.currentTimeMillis(),
        )
        s.setMuted(on)
    }

    fun route(route: Int) {
        val s = service ?: return
        _pendingAudio.value = _pendingAudio.value.copy(
            route = route,
            routeBaseline = _audio.value?.route,
            routeSetAtMs = System.currentTimeMillis(),
        )
        s.setAudioRoute(route)
    }
    fun tone(call: Call, digit: Char) {
        call.playDtmfTone(digit)
        call.stopDtmfTone()
    }
    /** back to the held call; Telecom puts the live one on hold itself */
    fun swap() = _calls.value.firstOrNull { it.phase == Phase.Holding }?.call?.unhold()
    fun merge(call: Call) {
        val other = call.conferenceableCalls.firstOrNull()
        if (other != null) call.conference(other) else call.mergeConference()
    }
    /** take one person out of the conference to talk privately; the rest go on hold */
    fun split(call: Call) = call.splitFromConference()
    internal fun waitForTones(call: Call, remaining: String) {
        waitingTones[call] = remaining
        publish()
    }
    /** false drops the rest of the number's tones */
    fun sendTones(call: Call, send: Boolean) {
        waitingTones.remove(call)
        call.postDialContinue(send)
        publish()
    }
    fun chooseSim(call: Call, sim: PhoneAccountHandle, setDefault: Boolean = false) = call.phoneAccountSelected(sim, setDefault)

    private fun numberOf(call: Call) = call.details.handle?.schemeSpecificPart.orEmpty()

    /** who the number belongs to, with the picture you picked for them if they have no photo */
    private fun lookup(context: Context, number: String) = Contacts.lookup(context, number)?.let { person ->
        val picture = person.contactId?.let { GhantiApp.instance.prefs.pictures.value[it] }
        // a photo you framed for them on their card stands in for their own (none, or a small one)
        val framed = Picks.photoUri(context, picture)
        if (framed != null) person.copy(picture = picture, photo = framed, fullPhoto = framed) else person.copy(picture = picture)
    }

    private fun describe(call: Call, person: Person?): CallUi {
        val d = call.details
        val number = numberOf(call)
        @Suppress("DEPRECATION") // getState() replaces this from API 31 only
        val state = call.state
        val phase = when (state) {
            Call.STATE_RINGING -> if (ScreenHandoff.isHeld(call)) Phase.Screening else Phase.Ringing
            ScreenHandoff.AUDIO_PROCESSING -> Phase.Screening
            ScreenHandoff.SIMULATED_RINGING -> Phase.Ringing
            Call.STATE_SELECT_PHONE_ACCOUNT -> Phase.ChooseSim
            Call.STATE_NEW, Call.STATE_CONNECTING, Call.STATE_DIALING, Call.STATE_PULLING_CALL -> Phase.Dialing
            Call.STATE_ACTIVE -> Phase.Active
            Call.STATE_HOLDING -> Phase.Holding
            else -> Phase.Ended
        }
        @Suppress("DEPRECATION")
        val sims = call.details.intentExtras?.getParcelableArrayList<PhoneAccountHandle>(Call.AVAILABLE_PHONE_ACCOUNTS).orEmpty()
        return CallUi(
            call = call,
            phase = phase,
            number = number,
            person = person,
            networkName = d.callerDisplayName?.takeIf { it.isNotBlank() },
            connectedAt = d.connectTimeMillis,
            createdAt = d.creationTimeMillis,
            outcome = GhantiApp.instance.screenLog.forCall(number, d.creationTimeMillis),
            canHold = d.can(Call.Details.CAPABILITY_HOLD) || d.can(Call.Details.CAPABILITY_SUPPORT_HOLD),
            canMerge = call.conferenceableCalls.isNotEmpty() || d.can(Call.Details.CAPABILITY_MERGE_CONFERENCE),
            canSwap = tracked.size > 1,
            canSplit = d.can(Call.Details.CAPABILITY_SEPARATE_FROM_CONFERENCE),
            canDrop = d.can(Call.Details.CAPABILITY_DISCONNECT_FROM_CONFERENCE),
            isConference = d.hasProperty(Call.Details.PROPERTY_CONFERENCE),
            sims = sims,
            waitingTones = waitingTones[call],
            screened = ScreenHandoff.wasScreened(call),
        )
    }
}
