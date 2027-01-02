package io.github.jaswantk917.ghanti.ui.incall

import androidx.compose.material.icons.rounded.WifiCalling3
import androidx.compose.material3.Button
import android.os.Bundle
import android.net.Uri
import io.github.jaswantk917.ghanti.data.WhatsApp
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.material.icons.rounded.Cake
import java.time.LocalDate
import io.github.jaswantk917.ghanti.data.Birthdays
import android.content.ClipData
import android.content.ClipboardManager
import android.telecom.CallAudioState
import android.telecom.TelecomManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.unit.sp
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.CallMerge
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalTaxi
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.SwapCalls
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import io.github.jaswantk917.ghanti.GhantiApp
import io.github.jaswantk917.ghanti.data.CallStyle
import io.github.jaswantk917.ghanti.data.MemoList
import io.github.jaswantk917.ghanti.incall.CallAssistClient
import io.github.jaswantk917.ghanti.incall.CallUi
import io.github.jaswantk917.ghanti.incall.Calls
import io.github.jaswantk917.ghanti.incall.Phase
import io.github.jaswantk917.ghanti.incall.Recorder
import io.github.jaswantk917.ghanti.incall.ScreenHandoff
import io.github.jaswantk917.ghanti.signals.DeliveryRules
import io.github.jaswantk917.ghanti.signals.Guess
import io.github.jaswantk917.ghanti.ui.components.Avatar
import io.github.jaswantk917.ghanti.ui.components.AvatarHint
import io.github.jaswantk917.ghanti.ui.components.Dialpad
import io.github.jaswantk917.ghanti.ui.components.MemoSheet
import io.github.jaswantk917.ghanti.ui.components.SheetRow
import io.github.jaswantk917.ghanti.ui.components.pressMorph
import io.github.jaswantk917.ghanti.ui.components.stateMorph
import io.github.jaswantk917.ghanti.ui.util.Haptic
import io.github.jaswantk917.ghanti.ui.util.clockTime
import io.github.jaswantk917.ghanti.ui.util.pressScale
import io.github.jaswantk917.ghanti.ui.util.rememberHaptics
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// answer and decline keep the colours every phone has taught us
internal val AnswerGreen = Color(0xFF1E8E3E)
internal val DeclineRed = Color(0xFFD93025)

/** [ended] freezes the last call on screen for its "Call ended" beat. */
@Composable
fun InCallScreen(
    call: CallUi,
    others: List<CallUi>,
    audio: CallAudioState?,
    endedAt: Long?,
    noting: Boolean,
    onNoting: (Boolean) -> Unit,
    onAddCall: () -> Unit,
    /** the whole page's look; with Photo, a call without a sharp photo gets a picture made for it */
    style: CallStyle = CallStyle.Classic,
    /** the phone is locked: answering and declining take a swipe, so a pocket can't do either */
    locked: Boolean = false,
    /** active-call assistant override for UI tests; defaults to live [CallAssistClient.state] */
    assistOverride: CallAssistClient.Ui? = null,
    /** screening/voicemail/Meeting mode availability override for UI tests; defaults to live [ScreenHandoff.ready] */
    screenReadyOverride: Boolean? = null,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // the photo page needs the height for its square photo and the buttons under it
        val fits = maxHeight >= 600.dp && maxHeight > maxWidth
        when (val top = rememberCallArt(call, if (fits) style else CallStyle.Classic)) {
            // read as the call arrives, before this screen opens, so this lasts a frame or two at most
            ArtState.Pending -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface))
            ArtState.Classic -> CallScreen(call, others, audio, endedAt, noting, onNoting, onAddCall, locked, art = null, assistOverride = assistOverride, screenReadyOverride = screenReadyOverride)
            is ArtState.Ready -> PhotoTheme(top.art.seed) {
                CallScreen(call, others, audio, endedAt, noting, onNoting, onAddCall, locked, top.art, assistOverride = assistOverride, screenReadyOverride = screenReadyOverride)
            }
        }
    }
}

@Composable
private fun CallScreen(
    call: CallUi,
    others: List<CallUi>,
    audio: CallAudioState?,
    endedAt: Long?,
    noting: Boolean,
    onNoting: (Boolean) -> Unit,
    onAddCall: () -> Unit,
    locked: Boolean,
    art: CallArt?,
    assistOverride: CallAssistClient.Ui? = null,
    screenReadyOverride: Boolean? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberHaptics()
    val context = LocalContext.current
    val inspecting = androidx.compose.ui.platform.LocalInspectionMode.current
    val liveAssist by CallAssistClient.state.collectAsState()
    val assist = assistOverride ?: liveAssist
    val liveScreenReady by ScreenHandoff.ready.collectAsState()
    val screenReady = screenReadyOverride ?: liveScreenReady
    LaunchedEffect(call.call, call.phase) {
        if (!inspecting && screenReadyOverride == null && call.phase == Phase.Ringing) {
            ScreenHandoff.refreshReady(context)
        }
    }
    val pendingAudio by Calls.pendingAudio.collectAsState()
    LaunchedEffect(pendingAudio) {
        if (pendingAudio.route != null || pendingAudio.muted != null) {
            delay(Calls.PENDING_AUDIO_TTL_MS)
            Calls.expirePendingAudio()
        }
    }
    val memos = if (inspecting) emptyList() else GhantiApp.instance.memos.all.collectAsState().value
    val memo = remember(memos, call.number, call.createdAt) { MemoList.match(memos, call.number, call.createdAt) }
    val before = remember(memos, call.number, call.createdAt) { MemoList.previousLabel(memos, call.number, call.createdAt) }
    val stranger = call.person == null && call.number.isNotBlank()
    fun confirm(tag: String) {
        haptics.play(Haptic.ToggleOn)
        GhantiApp.instance.memos.save(call.number, call.createdAt, tag, memo?.note.orEmpty())
    }
    var keypad by remember(call.call) { mutableStateOf(false) }
    var tones by remember(call.call) { mutableStateOf("") }
    var replies by remember { mutableStateOf(false) }
    var routes by remember { mutableStateOf(false) }
    var people by remember { mutableStateOf(false) }
    var handingOff by remember(call.call) { mutableStateOf(false) }
    val ended = endedAt != null
    // notes are for a call that's happening or just happened, and the keypad needs the room
    val notable = ended || call.phase == Phase.Active || call.phase == Phase.Holding || call.phase == Phase.Dialing
    val canNote = !keypad && notable && !call.isConference
    val canAssist = !ended && !keypad && call.phase == Phase.Active && !call.isConference && assist.available
    val canIncomingScreen = ScreenHandoff.canShowIncomingActions(
        ended = ended,
        phase = call.phase,
        othersEmpty = others.isEmpty(),
        screened = call.screened,
        ready = screenReady,
    )
    // back closes the keypad before it leaves the call screen
    BackHandler(enabled = keypad) { keypad = false }
    call.waitingTones?.let { waiting ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Send tones?") },
            text = { Text(waiting, style = MaterialTheme.typography.headlineSmall) },
            confirmButton = { TextButton(onClick = { haptics.play(Haptic.Tap); Calls.sendTones(call.call, true) }) { Text("Send") } },
            dismissButton = { TextButton(onClick = { Calls.sendTones(call.call, false) }) { Text("Don't send") } },
        )
    }

    // who it was and the note share a line: both are what you'd jot down about the call
    val birthdayToday = !ended && Birthdays.isToday(call.person?.birthday, LocalDate.now())
    val ringingHint = call.phase == Phase.Ringing && !ended && (call.silenced || call.outcome?.repeat == true)
    val hinted = call.outcome?.guess != null || (stranger && (memo?.label != null || before != null)) || birthdayToday || ringingHint
    val hintsRow: @Composable (Alignment.Horizontal) -> Unit = { align ->
        // on a small phone at large text the two don't fit side by side, so the note drops below
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, align),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            if (hinted) {
                Box {
                    Hints(
                        call, ended,
                        label = memo?.label?.takeIf { stranger },
                        before = before?.takeIf { stranger },
                        canConfirm = stranger && call.phase != Phase.Ringing,
                        onConfirm = ::confirm,
                        onPick = { onNoting(true) },
                    )
                }
            }
            AnimatedVisibility(canNote, enter = expandHorizontally() + fadeIn(), exit = shrinkHorizontally() + fadeOut()) {
                NoteEntry(memo?.note.orEmpty(), short = hinted, onClick = { haptics.play(Haptic.Tap); onNoting(true) })
            }
            if (canIncomingScreen) {
                IncomingScreenChips(
                    busy = handingOff,
                    onVoicemail = {
                        handingOff = true
                        ScreenHandoff.sendToVoicemail(context, call.number) { ok ->
                            if (!ok) {
                                handingOff = false
                                Toast.makeText(context, "Couldn't send to voicemail", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onMeeting = {
                        handingOff = true
                        val kind = ScreenHandoff.meetingContextFor(call.outcome?.guess)
                        ScreenHandoff.startMeetingMode(context, call.number, kind) { ok ->
                            if (!ok) {
                                handingOff = false
                                Toast.makeText(context, "Couldn't start Tap & Talk", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                )
            }
            if (canAssist && assist.mode == CallAssistClient.Mode.Off) {
                AssistEntryChips(
                    onIvr = { CallAssistClient.startIvr(context, call.number) },
                    onHold = { CallAssistClient.startHold(context, call.number) },
                )
            }
        }
    }

    var face by remember { mutableStateOf(Offset.Unspecified) }
    BoxWithConstraints(Modifier.fillMaxSize().background(scheme.surface)) {
        if (art != null) {
            PhotoPage(
                art, call, others, audio, endedAt, locked,
                mode = modeOf(call, ended, keypad),
                tones = tones,
                hints = { hintsRow(Alignment.Start) },
                assist = if (!ended && call.phase == Phase.Active) assist else CallAssistClient.Ui(),
                onSelectIvr = { d -> tones += d; Calls.tone(call.call, d); CallAssistClient.onTone(context, d) },
                onStartHold = { CallAssistClient.startHold(context, call.number) },
                onReturnFromHold = { CallAssistClient.returnFromHold(context) },
                onStopAssist = { CallAssistClient.stop(context) },
                onKeypad = { keypad = it },
                onTone = { c -> tones += c; CallAssistClient.onTone(context, c) },
                onReplies = { replies = true },
                onRoutes = { routes = true },
                onAddCall = onAddCall,
                onPeople = { people = true },
            )
        } else {
            val isCompactLandscape = maxWidth > maxHeight && maxHeight < 520.dp
            Drifting(connecting = call.phase == Phase.Dialing && !ended, target = face, modifier = Modifier.fillMaxSize())
            // the face gives up room on short screens, when a note can show and when another call waits above;
            // not tied to the keypad, or the face grows for a frame when the keypad hides the note, then shrinks away
            val waiting = others.isNotEmpty() && !ended
            // an 800 dp phone (the Realme) squeezed the end button to 56 dp, and to 22 at large text: there the
            // gaps tighten and the face gives up more room, sized for the text scale. Taller phones are as before
            val compact = maxHeight < 860.dp
            val fontScale = LocalDensity.current.fontScale
            val room = maxHeight - (if (notable) 56.dp else 0.dp) - (if (waiting) 76.dp else 0.dp)
            val backdrop by animateDpAsState(
                if (isCompactLandscape) {
                    (maxHeight * 0.34f).coerceIn(88.dp, 132.dp)
                } else if (compact) {
                    (room - 600.dp - 150.dp * (fontScale - 1f).coerceAtLeast(0f)).coerceIn(if (waiting) 64.dp else 120.dp, 240.dp)
                } else {
                    (room - 720.dp).coerceIn(if (waiting) 88.dp else 150.dp, 240.dp)
                },
                MaterialTheme.motionScheme.defaultSpatialSpec(), label = "face",
            )
            if (isCompactLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(0.45f).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        AnimatedVisibility(others.isNotEmpty() && !ended, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                            others.firstOrNull()?.let { OtherCall(it, Modifier.padding(bottom = 8.dp)) }
                        }
                        val effectiveRoute = Calls.effectiveRoute(audio?.route, pendingAudio)
                        val effectiveMuted = Calls.effectiveMuted(audio?.isMuted, pendingAudio)
                        val speaker = effectiveRoute == CallAudioState.ROUTE_SPEAKER && !ended
                        val zoom by animateFloatAsState(if (speaker) 1.08f else 1f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "zoom")
                        Box(
                            Modifier.graphicsLayer { scaleX = zoom; scaleY = zoom }.onGloballyPositioned { face = it.boundsInRoot().center },
                            contentAlignment = Alignment.Center,
                        ) {
                            val framed = call.participants.isEmpty() && call.person?.photo != null
                            LivingBackdrop(
                                ringing = call.phase == Phase.Ringing && !ended,
                                connecting = call.phase == Phase.Dialing && !ended,
                                loud = speaker,
                                still = ended || effectiveMuted || call.phase == Phase.Holding,
                                paused = ended || call.phase == Phase.Holding,
                                size = backdrop,
                                framed = framed,
                            ) {
                                AnimatedContent(
                                    call.participants,
                                    transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.85f)) togetherWith (fadeOut() + scaleOut(targetScale = 1.1f)) },
                                    contentKey = { it.isNotEmpty() },
                                    label = "faces",
                                ) { participants ->
                                    if (participants.isNotEmpty()) Faces(participants, backdrop * 0.55f)
                                    else Avatar(
                                        name = call.person?.name,
                                        photo = call.person?.photo,
                                        picture = call.person?.picture,
                                        birthday = Birthdays.isToday(call.person?.birthday, LocalDate.now()),
                                        seed = call.number,
                                        size = backdrop * (if (framed) 0.82f else 0.55f),
                                        hint = call.outcome?.guess?.let { if (it.ride) AvatarHint.Ride else AvatarHint.Delivery } ?: AvatarHint.None,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Status(call, endedAt)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            call.title,
                            style = MaterialTheme.typography.headlineSmallEmphasized,
                            textAlign = TextAlign.Center,
                            maxLines = if (call.title.isNumber()) 1 else 2,
                            overflow = TextOverflow.Ellipsis,
                            autoSize = if (call.title.isNumber()) TextAutoSize.StepBased(minFontSize = 18.sp, maxFontSize = 28.sp, stepSize = 2.sp) else null,
                        )
                        if (call.participants.isNotEmpty() && !ended) {
                            TextButton(onClick = { haptics.play(Haptic.Tap); people = true }) {
                                Icon(Icons.Rounded.Groups, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("${call.participants.size} people")
                            }
                        } else {
                            Secondary(call, tones)
                        }
                        Spacer(Modifier.height(6.dp))
                        hintsRow(Alignment.CenterHorizontally)
                    }
                    Column(
                        modifier = Modifier.weight(0.55f).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        AnimatedVisibility(
                            others.isEmpty() && !ended && call.phase == Phase.Active && assist.mode != CallAssistClient.Mode.Off,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            CallAssistCard(
                                assist = assist,
                                onSelectOption = { d -> tones += d; Calls.tone(call.call, d); CallAssistClient.onTone(context, d) },
                                onSwitchToHold = { CallAssistClient.startHold(context, call.number) },
                                onReturnFromHold = { CallAssistClient.returnFromHold(context) },
                                onClose = { CallAssistClient.stop(context) },
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }
                        AnimatedContent(
                            targetState = modeOf(call, ended, keypad),
                            transitionSpec = {
                                (fadeIn() + slideInVertically { it / 4 } + scaleIn(initialScale = 0.92f)) togetherWith
                                    (fadeOut() + slideOutVertically { it / 4 } + scaleOut(targetScale = 0.92f))
                            },
                            label = "mode-landscape",
                        ) { mode ->
                            when (mode) {
                                Mode.Incoming -> Incoming(call, locked, onMessage = { replies = true })
                                Mode.Controls -> Controls(call, audio, others, onKeypad = { keypad = true }, onRoutes = { routes = true }, onAddCall = onAddCall, compact = true)
                                Mode.Keypad -> KeypadArea(call, onTone = { c -> tones += c; CallAssistClient.onTone(context, c) }, onHide = { keypad = false }, compact = true)
                                Mode.Sim -> SimChooser(call)
                                Mode.Ended -> if (LocalDropped.current) DroppedOffer(call) else Spacer(Modifier.height(1.dp))
                            }
                        }
                    }
                }
            } else {
                Column(
                    Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).navigationBarsPadding().padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AnimatedVisibility(others.isNotEmpty() && !ended, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                        others.firstOrNull()?.let { OtherCall(it, Modifier.padding(top = 12.dp)) }
                    }
                    AnimatedVisibility(
                        others.isEmpty() && !ended && call.phase == Phase.Active && assist.mode != CallAssistClient.Mode.Off,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        CallAssistCard(
                            assist = assist,
                            onSelectOption = { d -> tones += d; Calls.tone(call.call, d); CallAssistClient.onTone(context, d) },
                            onSwitchToHold = { CallAssistClient.startHold(context, call.number) },
                            onReturnFromHold = { CallAssistClient.returnFromHold(context) },
                            onClose = { CallAssistClient.stop(context) },
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                    // with a call on hold above, the end button was squeezed to a sliver on a Pixel 9
                    val gap by animateDpAsState(if (waiting) 12.dp else if (compact) 20.dp else 36.dp, label = "gap")
                    Spacer(Modifier.height(gap))
                    Status(call, endedAt)
                    Spacer(Modifier.height(if (compact) (if (waiting) 12.dp else 16.dp) else if (waiting) 20.dp else 28.dp))
                    // the keypad needs the room, so the face steps aside while it's open
                    AnimatedVisibility(
                        visible = !keypad || ended,
                        enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) + scaleIn(MaterialTheme.motionScheme.defaultSpatialSpec(), initialScale = 0.8f),
                        exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) + scaleOut(MaterialTheme.motionScheme.fastSpatialSpec(), targetScale = 0.8f),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val effectiveRoute = Calls.effectiveRoute(audio?.route, pendingAudio)
                            val effectiveMuted = Calls.effectiveMuted(audio?.isMuted, pendingAudio)
                            val speaker = effectiveRoute == CallAudioState.ROUTE_SPEAKER && !ended
                            // on speaker the phone is away from your face: the face comes forward to be read from there
                            val zoom by animateFloatAsState(if (speaker) 1.12f else 1f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "zoom")
                            Box(
                                Modifier.graphicsLayer { scaleX = zoom; scaleY = zoom }.onGloballyPositioned { face = it.boundsInRoot().center },
                                contentAlignment = Alignment.Center,
                            ) {
                                // a photo fills the shape, so the shape is its living border; a monogram keeps its own shape inside
                                val framed = call.participants.isEmpty() && call.person?.photo != null
                                LivingBackdrop(
                                    ringing = call.phase == Phase.Ringing && !ended,
                                    connecting = call.phase == Phase.Dialing && !ended,
                                    loud = speaker,
                                    still = ended || effectiveMuted || call.phase == Phase.Holding,
                                    paused = ended || call.phase == Phase.Holding,
                                    size = backdrop,
                                    framed = framed,
                                ) {
                                    AnimatedContent(
                                        call.participants,
                                        transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.85f)) togetherWith (fadeOut() + scaleOut(targetScale = 1.1f)) },
                                        contentKey = { it.isNotEmpty() },
                                        label = "faces",
                                    ) { participants ->
                                        if (participants.isNotEmpty()) Faces(participants, backdrop * 0.55f)
                                        else Avatar(
                                            name = call.person?.name,
                                            photo = call.person?.photo,
                                            picture = call.person?.picture,
                                            birthday = Birthdays.isToday(call.person?.birthday, LocalDate.now()),
                                            seed = call.number,
                                            size = backdrop * (if (framed) 0.82f else 0.55f),
                                            hint = call.outcome?.guess?.let { if (it.ride) AvatarHint.Ride else AvatarHint.Delivery } ?: AvatarHint.None,
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(if (compact) 12.dp else 20.dp))
                        }
                    }
                    Text(
                        call.title,
                        style = MaterialTheme.typography.displaySmallEmphasized,
                        textAlign = TextAlign.Center,
                        maxLines = if (call.title.isNumber()) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                        autoSize = if (call.title.isNumber()) TextAutoSize.StepBased(minFontSize = 22.sp, maxFontSize = 36.sp, stepSize = 2.sp) else null,
                    )
                    if (call.participants.isNotEmpty() && !ended) {
                        TextButton(onClick = { haptics.play(Haptic.Tap); people = true }) {
                            Icon(Icons.Rounded.Groups, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("${call.participants.size} people")
                        }
                    } else {
                        Secondary(call, tones)
                    }
                    Spacer(Modifier.height(14.dp))
                    hintsRow(Alignment.CenterHorizontally)
                    Spacer(Modifier.weight(1f))
                    // the weight above is zero once a guess and a note both show, so keep the controls off the note
                    Spacer(Modifier.height(if (compact) 16.dp else 24.dp))

                    AnimatedContent(
                        targetState = modeOf(call, ended, keypad),
                        transitionSpec = {
                            (fadeIn() + slideInVertically { it / 4 } + scaleIn(initialScale = 0.92f)) togetherWith
                                (fadeOut() + slideOutVertically { it / 4 } + scaleOut(targetScale = 0.92f))
                        },
                        label = "mode",
                    ) { mode ->
                        when (mode) {
                            Mode.Incoming -> Incoming(call, locked, onMessage = { replies = true })
                            Mode.Controls -> Controls(call, audio, others, onKeypad = { keypad = true }, onRoutes = { routes = true }, onAddCall = onAddCall)
                            Mode.Keypad -> KeypadArea(call, onTone = { c -> tones += c; CallAssistClient.onTone(context, c) }, onHide = { keypad = false })
                            Mode.Sim -> SimChooser(call)
                            Mode.Ended -> if (LocalDropped.current) DroppedOffer(call) else Spacer(Modifier.height(1.dp))
                        }
                    }
                    Spacer(Modifier.height(if (compact) 16.dp else 28.dp))
                }
            }
        }
    }

    if (noting) {
        MemoSheet(
            subtitle = listOf(call.title, clockTime(call.createdAt.takeIf { it > 0 } ?: System.currentTimeMillis())).joinToString(" · "),
            stranger = stranger,
            suggestions = (call.outcome?.guess?.brands.orEmpty().map(DeliveryRules::tagFor) + listOfNotNull(before)).distinct(),
            memo = memo,
            onSave = { label, note -> GhantiApp.instance.memos.save(call.number, call.createdAt, label, note) },
            onDismiss = { onNoting(false) },
        )
    }
    if (replies) QuickReplies(call, call.outcome?.guess, onDismiss = { replies = false })
    if (routes && audio != null) RouteSheet(audio, onDismiss = { routes = false })
    if (people && call.participants.isNotEmpty()) PeopleSheet(call.participants, onDismiss = { people = false })
}

internal enum class Mode { Incoming, Controls, Keypad, Sim, Ended }

internal fun modeOf(call: CallUi, ended: Boolean, keypad: Boolean) = when {
    ended -> Mode.Ended
    call.phase == Phase.ChooseSim -> Mode.Sim
    call.phase == Phase.Ringing -> Mode.Incoming
    keypad -> Mode.Keypad
    else -> Mode.Controls
}

/** the keypad and, under it, the end button with a way back to the buttons */
@Composable
internal fun KeypadArea(call: CallUi, onTone: (Char) -> Unit, onHide: () -> Unit, compact: Boolean = false) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (compact) {
            Dialpad(
                onKey = { c -> onTone(c); Calls.tone(call.call, c) },
                keyWidth = 72.dp,
                keyHeight = 46.dp,
                horizontalGap = 14.dp,
                verticalGap = 6.dp,
                compactText = true,
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(80.dp))
                EndButton(call, compact = true)
                TextButton(onClick = onHide, modifier = Modifier.width(80.dp)) { Text("Hide") }
            }
        } else {
            Dialpad(onKey = { c -> onTone(c); Calls.tone(call.call, c) })
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(96.dp))
                EndButton(call)
                TextButton(onClick = onHide, modifier = Modifier.width(96.dp)) { Text("Hide") }
            }
        }
    }
}

@Composable
internal fun Status(call: CallUi, endedAt: Long?) {
    val dropped = LocalDropped.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(call.phase, endedAt) {
        while (endedAt == null && call.phase == Phase.Active) {
            now = System.currentTimeMillis()
            delay(1000 - now % 1000)
        }
    }
    // animate between states, not on every tick of the timer
    val state = when {
        endedAt != null -> -1
        else -> call.phase.ordinal
    }
    AnimatedContent(state, label = "status") { shown ->
        val text = when {
            shown == -1 -> (if (dropped) "Call dropped" else "Call ended") + (if (call.connectedAt > 0 && endedAt != null) " · " + duration(endedAt - call.connectedAt) else "")
            call.phase == Phase.Ringing -> if (call.silenced) "Ringing silently" else "Incoming call"
            call.phase == Phase.Dialing -> "Calling…"
            call.phase == Phase.Holding -> "On hold"
            call.phase == Phase.ChooseSim -> "Call with which SIM?"
            call.isConference -> "Conference · " + duration(now - call.connectedAt)
            call.connectedAt > 0 -> duration(now - call.connectedAt)
            else -> ""
        }
        Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun duration(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
}

/** the number under a name; holding it copies, handy for masked delivery numbers */
@Composable
internal fun Secondary(call: CallUi, tones: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val line = when {
        tones.isNotEmpty() -> tones
        call.person != null || call.networkName != null -> call.number
        call.number.isNotBlank() -> "Not in your contacts"
        else -> null
    } ?: return
    Text(
        line,
        style = if (tones.isNotEmpty()) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.StartEllipsis,
        modifier = modifier
            .padding(top = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .combinedClickable(
                onClick = {},
                onLongClick = {
                    if (call.number.isBlank()) return@combinedClickable
                    haptics.play(Haptic.Copy)
                    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("number", call.number))
                    Toast.makeText(context, "Number copied", Toast.LENGTH_SHORT).show()
                },
            )
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

/**
 * Why it rang, or didn't, in a few words. Once you're talking, tapping the guess says "yes, it was
 * them" and the call log remembers it.
 */
@Composable
private fun Hints(
    call: CallUi,
    ended: Boolean,
    label: String?,
    before: String?,
    canConfirm: Boolean,
    onConfirm: (String) -> Unit,
    onPick: () -> Unit,
) {
    val guess = call.outcome?.guess
    val candidates = guess?.brands.orEmpty().map(DeliveryRules::tagFor)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AnimatedContent(label, transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.9f)) togetherWith (fadeOut() + scaleOut(targetScale = 0.9f)) }, label = "who") { said ->
            when {
                said != null -> Pill(Icons.Rounded.Verified, said, strong = true)
                guess != null -> Pill(
                    icon = when {
                        guess.confident -> Icons.Rounded.Verified
                        guess.ride -> Icons.Rounded.LocalTaxi
                        else -> Icons.Rounded.DeliveryDining
                    },
                    text = guess.title + (guess.detail?.let { " · $it" } ?: ""),
                    strong = guess.confident,
                    action = if (canConfirm && candidates.isNotEmpty()) "Yes?" else null,
                    onClick = if (canConfirm && candidates.isNotEmpty()) {
                        { if (candidates.size == 1) onConfirm(candidates.single()) else onPick() }
                    } else null,
                )
                before != null -> Pill(
                    Icons.Rounded.History, "$before last time", strong = false,
                    action = if (canConfirm) "Again?" else null,
                    onClick = if (canConfirm) {
                        { onConfirm(before) }
                    } else null,
                )
                else -> Spacer(Modifier.height(0.dp))
            }
        }
        // a nudge to say it before they do
        if (!ended && Birthdays.isToday(call.person?.birthday, LocalDate.now())) {
            Pill(Icons.Rounded.Cake, "Birthday today", strong = false)
        }
        if (call.silenced && call.phase == Phase.Ringing && !ended) {
            Pill(Icons.Rounded.NotificationsOff, "Not ringing out loud", strong = false)
        }
        if (call.outcome?.repeat == true && call.phase == Phase.Ringing) {
            Pill(Icons.Rounded.Replay, "Called again, so it rang", strong = false)
        }
    }
}

/** [action] is the short question a tap answers, e.g. "Yes?" */
@Composable
private fun Pill(icon: ImageVector, text: String, strong: Boolean, action: String? = null, onClick: (() -> Unit)? = null) {
    val scheme = MaterialTheme.colorScheme
    val (container, content) = if (strong) scheme.primary to scheme.onPrimary else scheme.tertiaryContainer to scheme.onTertiaryContainer
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier
            .pressScale(interaction, 0.94f)
            .clip(CircleShape)
            .background(container)
            .then(if (onClick != null) Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick) else Modifier)
            .padding(start = 14.dp, end = if (action != null) 6.dp else 14.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = content, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = content, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        if (action != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                action,
                style = MaterialTheme.typography.labelLarge,
                color = container,
                modifier = Modifier.clip(CircleShape).background(content).padding(horizontal = 10.dp, vertical = 2.dp),
            )
        }
    }
}

/** the note for this call: a quiet button until there's something, then the words themselves */
@Composable
private fun NoteEntry(note: String, short: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    // beside a guess an empty note is just its button, so the guess isn't cut short
    if (short && note.isBlank()) {
        Box(
            modifier
                .size(40.dp)
                .pressScale(interaction, 0.9f)
                .clip(CircleShape)
                .background(scheme.surfaceContainerHigh)
                .clickable(interactionSource = interaction, indication = null, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.EditNote, "Add a note", tint = scheme.onSurfaceVariant, modifier = Modifier.size(20.dp)) }
        return
    }
    Row(
        modifier
            .pressScale(interaction, 0.95f)
            .clip(RoundedCornerShape(20.dp))
            .background(scheme.surfaceContainerHigh)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = if (short) 12.dp else 16.dp, vertical = if (short) 8.dp else 10.dp)
            .then(if (short) Modifier.widthIn(max = 150.dp) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.EditNote, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(if (short) 6.dp else 10.dp))
        AnimatedContent(note.isBlank(), label = "note") { empty ->
            Text(
                if (empty) "Add a note" else note,
                style = if (empty) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
                color = if (empty) scheme.onSurfaceVariant else scheme.onSurface,
                maxLines = if (short) 1 else 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * A slow, breathing shape behind the face; ripples go out while it rings, and it swells softly as
 * the connecting shapes ([Drifting]) land in it. On speaker
 * it opens into a sunburst, muted it stops breathing, on hold it also stops turning and dims.
 */
@Composable
private fun LivingBackdrop(
    ringing: Boolean,
    connecting: Boolean,
    loud: Boolean,
    still: Boolean,
    paused: Boolean,
    size: androidx.compose.ui.unit.Dp,
    framed: Boolean,
    face: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val ripple by rememberInfiniteTransition(label = "ripple").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1_800, easing = LinearEasing)), label = "ripple",
    )
    // the rings' speed and brightness are effects (no overshoot); their opening is a movement (a little bounce)
    val motion = MaterialTheme.motionScheme
    val pace by animateFloatAsState(if (paused) 0f else 1f, motion.slowEffectsSpec(), label = "pace")
    val breath by animateFloatAsState(if (still) 0f else 1f, motion.defaultEffectsSpec(), label = "breath")
    val open by animateFloatAsState(if (loud) 1f else 0f, motion.defaultSpatialSpec(), label = "open")
    val dim by animateFloatAsState(if (paused) 0.25f else 0.55f, motion.slowEffectsSpec(), label = "dim")
    // seconds of motion; stands still while paused instead of jumping when it resumes
    var clock by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                clock += (now - last) / 1e9f * pace
                last = now
            }
        }
    }
    val gather = remember { Animatable(if (connecting) 0f else 1f) }
    LaunchedEffect(connecting) {
        if (connecting) gather.snapTo(0f) else gather.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 90f))
    }
    val shape = remember { Morph(MaterialShapes.Cookie9Sided, MaterialShapes.Sunny) }
    val path = remember { Path() }
    val inner = remember { Path() }
    val matrix = remember { Matrix() }
    Box(Modifier.size(size).drawWithContent {
        val side = this.size.minDimension
        val center = Offset(side / 2f, side / 2f)
        if (ringing) {
            for (i in 0..1) {
                val p = (ripple + i * 0.5f) % 1f
                drawCircle(
                    color = scheme.primary.copy(alpha = 0.28f * (1f - p)),
                    radius = side * (0.3f + 0.22f * p),
                    style = Stroke(width = 3.dp.toPx()),
                )
            }
        }
        val g = gather.value
        // a soft swell as the drifters land
        val swell = 1f + 0.07f * sin(g * PI.toFloat()) + 0.03f * breath * sin(clock * 2f * PI.toFloat() / 6.4f)
        // turned by the path, not the canvas, so the photo it clips stays upright
        fun turned(into: Path, extent: Float) {
            into.rewind()
            shape.toPath(open, into)
            matrix.reset()
            matrix.translate(center.x, center.y)
            matrix.rotateZ(clock * 15f)
            matrix.translate(-extent / 2f, -extent / 2f)
            matrix.scale(extent, extent)
            into.transform(matrix)
        }
        val blob = side * 0.82f * swell
        turned(path, blob)
        drawPath(path, scheme.primaryContainer.copy(alpha = dim))
        if (framed) {
            turned(inner, blob * 0.9f)
            clipPath(inner) { this@drawWithContent.drawContent() }
        } else {
            drawContent()
        }
    }, contentAlignment = Alignment.Center) { face() }
}

/**
 * While a call connects: a few big, soft shapes wander slowly behind everything, half off the
 * edges, like a phone's setup screens. When the other side picks up they shrink, slide into the
 * face at [target] and melt into its backdrop.
 */
@Composable
private fun Drifting(connecting: Boolean, target: Offset, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val gather = remember { Animatable(if (connecting) 0f else 1f) }
    LaunchedEffect(connecting) {
        if (connecting) gather.snapTo(0f) else gather.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = 60f))
    }
    if (gather.value >= 1f) return
    var clock by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                clock += (now - last) / 1e9f
                last = now
            }
        }
    }
    val shapes = remember {
        listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf, MaterialShapes.SoftBurst, MaterialShapes.Pill).map { Morph(it, it) }
    }
    val colors = listOf(scheme.primaryContainer, scheme.tertiaryContainer, scheme.secondaryContainer, scheme.primaryContainer)
    val path = remember { Path() }
    val matrix = remember { Matrix() }
    var origin by remember { mutableStateOf(Offset.Zero) }
    Canvas(modifier.onGloballyPositioned { origin = it.boundsInRoot().topLeft }) {
        val w = size.width
        val h = size.height
        val g = gather.value
        val home = if (target.isSpecified) target - origin else Offset(w / 2f, h * 0.3f)
        shapes.forEachIndexed { i, morph ->
            // each on its own slow loop across the screen, never in step with the others
            val t = clock * (0.05f + 0.013f * i) + i * 1.6f
            val wander = Offset(
                w * (0.5f + 0.48f * sin(t * 2.1f + i)),
                h * (0.5f + 0.42f * cos(t * 1.7f + i * 2.3f)),
            )
            val at = wander + (home - wander) * g
            val piece = w * (0.62f + 0.14f * (i % 2)) * (1f - 0.85f * g)
            path.rewind()
            morph.toPath(0f, path)
            matrix.reset()
            matrix.translate(at.x - piece / 2f, at.y - piece / 2f)
            matrix.scale(piece, piece)
            path.transform(matrix)
            rotate(clock * (6f + 2f * i) * (if (i % 2 == 0) 1f else -1f), at) {
                drawPath(path, colors[i].copy(alpha = 0.45f * (1f - g)))
            }
        }
    }
}

/** a conference: everyone's face, overlapping, the newest in front */
@Composable
private fun Faces(participants: List<CallUi>, size: androidx.compose.ui.unit.Dp) {
    val shown = participants.take(3)
    val each = size * 0.72f
    Box(Modifier.size(width = each + each * 0.55f * (shown.size - 1), height = each), contentAlignment = Alignment.CenterStart) {
        shown.forEachIndexed { i, p ->
            Avatar(p.person?.name, p.person?.photo, p.number, Modifier.offset(x = each * 0.55f * i), size = each, picture = p.person?.picture)
        }
    }
}

@Composable
private fun PeopleSheet(participants: List<CallUi>, onDismiss: () -> Unit) {
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 24.dp)) {
            Text("In this call", style = MaterialTheme.typography.headlineMediumEmphasized)
            Spacer(Modifier.height(16.dp))
            participants.forEach { p ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(p.person?.name, p.person?.photo, p.number, size = 44.dp, picture = p.person?.picture)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (p.person != null) Text(p.number, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    }
                    if (p.canSplit) {
                        TextButton(onClick = { haptics.play(Haptic.Tap); Calls.split(p.call); onDismiss() }) { Text("Private") }
                    }
                    if (p.canDrop) {
                        IconButton(onClick = { haptics.play(Haptic.Delete); Calls.hangUp(p.call) }) {
                            Icon(Icons.Rounded.CallEnd, "Drop ${p.title}", tint = DeclineRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Incoming(call: CallUi, locked: Boolean, onMessage: () -> Unit) {
    val haptics = rememberHaptics()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (call.number.isNotBlank()) {
            FilledTonalButton(onClick = { haptics.play(Haptic.Tap); onMessage() }) {
                Icon(Icons.Rounded.Sms, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Reply with a message")
            }
            Spacer(Modifier.height(28.dp))
        }
        // unlocking with a finger mid-ring brings the buttons back
        val motion = MaterialTheme.motionScheme
        AnimatedContent(
            locked,
            transitionSpec = {
                (fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.defaultSpatialSpec(), initialScale = 0.94f)) togetherWith
                    (fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.defaultSpatialSpec(), targetScale = 0.94f))
            },
            label = "lock",
        ) { swipe ->
            if (swipe) {
                SwipeToAnswer(onAnswer = { Calls.answer(call.call) }, onDecline = { Calls.decline(call.call) })
            } else {
                val bob = rememberInfiniteTransition(label = "bob").animateFloat(0f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "bob")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    RoundAction(Icons.Rounded.CallEnd, "Decline", DeclineRed) { haptics.play(Haptic.Delete); Calls.decline(call.call) }
                    RoundAction(
                        Icons.Rounded.Call, "Answer", AnswerGreen,
                        modifier = Modifier.graphicsLayer { translationY = -6.dp.toPx() * bob.value },
                    ) { haptics.play(Haptic.Success); Calls.answer(call.call) }
                }
            }
        }
    }
}

@Composable
private fun RoundAction(icon: ImageVector, label: String, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(80.dp)
                .pressScale(interaction, 0.9f)
                .clip(pressMorph(MaterialShapes.Circle, MaterialShapes.Cookie9Sided, interaction))
                .background(color)
                .clickable(interactionSource = interaction, indication = null, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, label, tint = Color.White, modifier = Modifier.size(34.dp)) }
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Controls(
    call: CallUi,
    audio: CallAudioState?,
    others: List<CallUi>,
    onKeypad: () -> Unit,
    onRoutes: () -> Unit,
    onAddCall: () -> Unit,
    compact: Boolean = false,
) {
    val actions = callActions(call, audio, others, onKeypad, onRoutes, onAddCall)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        actions.chunked(3).forEachIndexed { i, row ->
            if (i > 0) Spacer(Modifier.height(if (compact) 10.dp else 18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) { row.forEach { Control(it) } }
        }
        Spacer(Modifier.height(if (compact) 14.dp else 32.dp))
        EndButton(call, compact = compact)
    }
}

/** one call button, drawn by either page; [on] is the shape the classic page's button melts into when it's on */
internal class CallAction(
    val kind: Kind,
    val icon: ImageVector,
    val label: String,
    val checked: Boolean,
    val on: RoundedPolygon = MaterialShapes.Cookie4Sided,
    /** a slow heartbeat on the icon while it's doing something, like recording */
    val pulse: Boolean = false,
    val enabled: Boolean = true,
    val onLongClick: (() -> Unit)? = null,
    val onClick: () -> Unit,
) {
    enum class Kind { Mute, Keypad, Speaker, Hold, Add, Extra }
}

/** the six buttons in the classic page's order: mute, keypad, speaker; hold, add call, then merge, record or swap */
@Composable
internal fun callActions(
    call: CallUi,
    audio: CallAudioState?,
    others: List<CallUi>,
    onKeypad: () -> Unit,
    onRoutes: () -> Unit,
    onAddCall: () -> Unit,
): List<CallAction> {
    val haptics = rememberHaptics()
    val pendingAudio by Calls.pendingAudio.collectAsState()
    val muted = Calls.effectiveMuted(audio?.isMuted, pendingAudio)
    val route = Calls.effectiveRoute(audio?.route, pendingAudio)
    val hasBluetooth = audio != null && audio.supportedRouteMask and CallAudioState.ROUTE_BLUETOOTH != 0
    val held = call.phase == Phase.Holding
    val context = LocalContext.current
    val hasRecorder = remember { Recorder.installed(context) }
    val recording by Recorder.state.collectAsState()
    val speaker = route == CallAudioState.ROUTE_SPEAKER
    val elsewhere = route == CallAudioState.ROUTE_BLUETOOTH || route == CallAudioState.ROUTE_WIRED_HEADSET
    return listOf(
        CallAction(CallAction.Kind.Mute, if (muted) Icons.Rounded.MicOff else Icons.Rounded.Mic, if (muted) "Muted" else "Mute", muted, MaterialShapes.Cookie6Sided) {
            haptics.play(if (muted) Haptic.ToggleOff else Haptic.ToggleOn); Calls.mute(!muted)
        },
        CallAction(CallAction.Kind.Keypad, Icons.Rounded.Dialpad, "Keypad", false) { haptics.play(Haptic.Tap); onKeypad() },
        // a tap flips speaker and phone; a watch or earbuds are a long press away
        CallAction(
            CallAction.Kind.Speaker,
            icon = when (route) {
                CallAudioState.ROUTE_BLUETOOTH -> Icons.Rounded.Bluetooth
                CallAudioState.ROUTE_WIRED_HEADSET -> Icons.Rounded.Headphones
                else -> Icons.AutoMirrored.Rounded.VolumeUp
            },
            label = if (elsewhere) routeName(audio) else "Speaker",
            checked = speaker || elsewhere,
            // the speaker opens into the same sunburst as the face behind the photo
            on = if (elsewhere) MaterialShapes.Clover4Leaf else MaterialShapes.Sunny,
            onLongClick = if (hasBluetooth || audio?.supportedRouteMask?.and(CallAudioState.ROUTE_WIRED_HEADSET) != 0) {
                { haptics.play(Haptic.Hold); onRoutes() }
            } else null,
        ) {
            haptics.play(if (speaker) Haptic.ToggleOff else Haptic.ToggleOn)
            Calls.route(if (speaker) Calls.returnFromSpeakerRoute(audio) else CallAudioState.ROUTE_SPEAKER)
        },
        CallAction(
            CallAction.Kind.Hold, Icons.Rounded.Pause, if (held) "On hold" else "Hold", held, MaterialShapes.Puffy,
            enabled = call.canHold && others.none { it.phase == Phase.Holding },
        ) { haptics.play(if (held) Haptic.ToggleOff else Haptic.ToggleOn); Calls.hold(call.call, !held) },
        CallAction(CallAction.Kind.Add, Icons.Rounded.PersonAdd, "Add call", false, enabled = others.isEmpty()) { haptics.play(Haptic.Tap); onAddCall() },
        when {
            call.canMerge && others.isNotEmpty() -> CallAction(CallAction.Kind.Extra, Icons.Rounded.CallMerge, "Merge", false) {
                haptics.play(Haptic.Success); Calls.merge(call.call)
            }
            // with one call there's nothing to swap, so the slot records instead when Tring Recorder is installed
            others.isEmpty() && hasRecorder -> CallAction(
                CallAction.Kind.Extra,
                icon = Icons.Rounded.FiberManualRecord,
                label = when (recording) {
                    Recorder.State.Recording -> "Recording"
                    Recorder.State.Starting -> "Starting"
                    Recorder.State.NeedsSetup -> "Set up"
                    Recorder.State.Off -> "Record"
                },
                checked = recording == Recorder.State.Recording,
                on = MaterialShapes.SoftBurst,
                pulse = recording == Recorder.State.Recording,
            ) {
                when (recording) {
                    Recorder.State.NeedsSetup -> { haptics.play(Haptic.Tap); Recorder.openSetup(context) }
                    Recorder.State.Off -> { haptics.play(Haptic.ToggleOn); Recorder.record(context, call.title, call.number, call.person != null, call.call.details.callDirection == android.telecom.Call.Details.DIRECTION_OUTGOING, call.screened) }
                    else -> { haptics.play(Haptic.ToggleOff); Recorder.stop(context) }
                }
            }
            else -> CallAction(CallAction.Kind.Extra, Icons.Rounded.SwapCalls, "Swap", false, enabled = others.any { it.phase == Phase.Holding }) {
                haptics.play(Haptic.Segment); Calls.swap()
            }
        },
    )
}

@Composable
private fun Control(action: CallAction) =
    Control(action.icon, action.label, action.checked, action.on, action.pulse, action.enabled, action.onLongClick, action.onClick)

private fun routeName(audio: CallAudioState?): String = when (audio?.route) {
    CallAudioState.ROUTE_WIRED_HEADSET -> "Headphones"
    else -> audio?.activeBluetoothDevice?.let { runCatching { it.name }.getOrNull() } ?: "Bluetooth"
}

/** a round toggle that melts into its own shape when it's on, so two on at once don't look alike */
@Composable
private fun Control(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    on: RoundedPolygon = MaterialShapes.Cookie4Sided,
    /** a slow heartbeat on the icon while it's doing something, like recording */
    pulse: Boolean = false,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val alpha = if (enabled) 1f else 0.38f
    Column(Modifier.width(88.dp).graphicsLayer { this.alpha = alpha }, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(72.dp)
                .pressScale(interaction, 0.9f)
                .clip(stateMorph(MaterialShapes.Circle, on, checked))
                .background(if (checked) scheme.primary else scheme.surfaceContainerHigh)
                .combinedClickable(interactionSource = interaction, indication = null, enabled = enabled, onLongClick = onLongClick, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            // only the pulsing one runs a clock, so six idle buttons don't redraw every frame
            val beat = if (pulse) {
                rememberInfiniteTransition(label = "pulse").animateFloat(1f, 0.72f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "pulse").value
            } else 1f
            Icon(icon, label, tint = if (checked) scheme.onPrimary else scheme.onSurface, modifier = Modifier.size(28.dp).graphicsLayer { scaleX = beat; scaleY = beat })
        }
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun EndButton(call: CallUi, compact: Boolean = false) {
    val haptics = rememberHaptics()
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .width(if (compact) 112.dp else 120.dp)
            .height(if (compact) 54.dp else 72.dp)
            .pressScale(interaction, 0.92f)
            .clip(CircleShape)
            .background(DeclineRed)
            .clickable(interactionSource = interaction, indication = null) { haptics.play(Haptic.Delete); Calls.hangUp(call.call) },
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Rounded.CallEnd, "End call", tint = Color.White, modifier = Modifier.size(if (compact) 28.dp else 34.dp)) }
}

/** the call that just ended was dropped by the network: the ended screen offers to call back */
val LocalDropped = staticCompositionLocalOf { false }

/**
 * The network dropped the call: ring them back, or try WhatsApp, which often holds up where the
 * signal doesn't (a lift, a basement, a patchy road).
 */
@Composable
internal fun DroppedOffer(call: CallUi) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    if (call.number.isBlank()) return Spacer(Modifier.height(1.dp))
    val whatsApp by produceState<WhatsApp.Row?>(null, call.number) {
        value = withContext(Dispatchers.IO) { WhatsApp.forNumber(context, call.number)?.voice }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = {
                haptics.play(Haptic.Send)
                runCatching { context.getSystemService(TelecomManager::class.java).placeCall(Uri.fromParts("tel", call.number, null), Bundle()) }
            },
            modifier = Modifier.weight(1f).heightIn(min = 64.dp),
        ) {
            Icon(Icons.Rounded.Call, null)
            Spacer(Modifier.width(10.dp))
            Text("Call again", style = MaterialTheme.typography.titleMedium)
        }
        if (whatsApp != null) {
            FilledTonalButton(
                onClick = { haptics.play(Haptic.Send); WhatsApp.open(context, whatsApp) },
                modifier = Modifier.weight(1f).heightIn(min = 64.dp),
            ) {
                Icon(Icons.Rounded.WifiCalling3, null)
                Spacer(Modifier.width(10.dp))
                Text("WhatsApp", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/** a second call: one ringing over the call you're on (lit, see [spotlit]), or one waiting on hold */
@Composable
internal fun OtherCall(other: CallUi, modifier: Modifier = Modifier) {
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    val ringing = other.phase == Phase.Ringing
    val shape = RoundedCornerShape(32.dp)
    val hint = other.outcome?.guess?.let { if (it.ride) AvatarHint.Ride else AvatarHint.Delivery } ?: AvatarHint.None
    Box(modifier.fillMaxWidth().clip(shape)) {
        // the card is lit, not the words on it: the light draws over this layer only
        Box(
            Modifier.matchParentSize()
                .background(if (ringing) scheme.primaryContainer else scheme.surfaceContainerHigh)
                .then(
                    if (ringing) Modifier.spotlit(shape, restingRim = scheme.primary.copy(alpha = 0.45f))
                    else Modifier.border(1.dp, scheme.outlineVariant.copy(alpha = 0.45f), shape),
                ),
        )
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(other.person?.name, other.person?.photo, other.number, size = 40.dp, picture = other.person?.picture, birthday = Birthdays.isToday(other.person?.birthday, LocalDate.now()), hint = hint)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    other.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = if (ringing) scheme.onPrimaryContainer else scheme.onSurface,
                )
                Text(
                    otherLabel(other),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (ringing) scheme.onPrimaryContainer.copy(alpha = 0.8f) else scheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (ringing) {
                val bob = rememberInfiniteTransition(label = "otherBob").animateFloat(0f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "otherBob")
                SmallRound(Icons.Rounded.CallEnd, "Decline", DeclineRed) { haptics.play(Haptic.Delete); Calls.decline(other.call) }
                Spacer(Modifier.width(8.dp))
                // answering a second call puts the first on hold
                SmallRound(
                    Icons.Rounded.Call, "Answer", AnswerGreen,
                    modifier = Modifier.graphicsLayer { translationY = -3.dp.toPx() * bob.value },
                ) { haptics.play(Haptic.Success); Calls.answer(other.call) }
            } else if (other.phase == Phase.Holding) {
                TextButton(onClick = { haptics.play(Haptic.Segment); Calls.swap() }) { Text("Swap") }
            }
        }
    }
}

/** what the second call is doing: the one you're on isn't "on hold" just because another rings */
internal fun otherLabel(other: CallUi) = when (other.phase) {
    Phase.Ringing -> other.outcome?.guess?.title ?: "Also calling"
    Phase.Holding -> "On hold"
    Phase.Dialing, Phase.ChooseSim -> "Calling…"
    else -> "On the call"
}

@Composable
private fun SmallRound(icon: ImageVector, label: String, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier.size(48.dp).pressScale(interaction, 0.9f).clip(CircleShape).background(color)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = Color.White, modifier = Modifier.size(24.dp)) }
}

@Composable
internal fun SimChooser(call: CallUi) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    val telecom = context.getSystemService(TelecomManager::class.java)
    val activeSims = remember(context) { io.github.jaswantk917.ghanti.data.Sims.active(context) }
    var rememberDefault by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        call.sims.forEachIndexed { i, sim ->
            val account = runCatching { telecom.getPhoneAccount(sim) }.getOrNull()
            val matched = activeSims.firstOrNull { it.handle == sim || it.handle?.id == sim.id }
            val slot = matched?.slot ?: (i + 1)
            val carrier = matched?.label ?: account?.label?.toString()?.takeIf { it.isNotBlank() } ?: "SIM $slot"
            val title = if (carrier.equals("SIM $slot", ignoreCase = true)) carrier else "SIM $slot · $carrier"
            val sub = matched?.number
                ?: account?.address?.schemeSpecificPart?.takeIf { it.isNotBlank() }
                ?: account?.shortDescription?.toString()?.takeIf { it.isNotBlank() && it != carrier }
            SheetRow(Icons.Rounded.SimCard, title, sub, i, call.sims.size, onClick = {
                haptics.play(Haptic.Success)
                Calls.chooseSim(call.call, sim, setDefault = rememberDefault)
            })
        }
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(scheme.surfaceContainerHigh)
                .clickable {
                    val next = !rememberDefault
                    haptics.play(if (next) Haptic.ToggleOn else Haptic.ToggleOff)
                    rememberDefault = next
                }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Remember for this contact", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                Text("Use this SIM next time you call them", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
            androidx.compose.material3.Switch(
                checked = rememberDefault,
                onCheckedChange = { next ->
                    haptics.play(if (next) Haptic.ToggleOn else Haptic.ToggleOff)
                    rememberDefault = next
                },
            )
        }
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { EndButton(call) }
    }
}

/** declining with a text; when it looks like a delivery, the replies are about the door, not a meeting */
@Composable
private fun QuickReplies(call: CallUi, guess: Guess?, onDismiss: () -> Unit) {
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val replies = when {
        guess?.ride == true -> listOf("Coming in 2 minutes", "Please wait, I'm on my way down", "Please come to the main gate")
        guess != null -> listOf("Please leave it at the door", "Coming down in a minute", "Please hand it to the guard")
        else -> listOf("Can't talk now. Call you later?", "I'll call you back in a bit", "In a meeting. Can you text me?")
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 20.dp)) {
            Text("Decline with a message", style = MaterialTheme.typography.headlineSmallEmphasized, modifier = Modifier.padding(start = 4.dp, bottom = 16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                replies.forEachIndexed { i, text ->
                    SheetRow(Icons.Rounded.Sms, text, null, i, replies.size, onClick = {
                        haptics.play(Haptic.Send)
                        scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss(); Calls.declineWith(call.call, text) }
                    })
                }
            }
        }
    }
}

@Composable
private fun RouteSheet(audio: CallAudioState, onDismiss: () -> Unit) {
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val options = buildList {
        if (audio.supportedRouteMask and CallAudioState.ROUTE_BLUETOOTH != 0) {
            add(Triple(CallAudioState.ROUTE_BLUETOOTH, Icons.Rounded.Bluetooth, audio.activeBluetoothDevice?.let { runCatching { it.name }.getOrNull() } ?: "Bluetooth"))
        }
        if (audio.supportedRouteMask and CallAudioState.ROUTE_WIRED_HEADSET != 0) add(Triple(CallAudioState.ROUTE_WIRED_HEADSET, Icons.Rounded.Headphones, "Headphones"))
        if (audio.supportedRouteMask and CallAudioState.ROUTE_EARPIECE != 0) add(Triple(CallAudioState.ROUTE_EARPIECE, Icons.Rounded.PhoneInTalk, "Phone"))
        add(Triple(CallAudioState.ROUTE_SPEAKER, Icons.AutoMirrored.Rounded.VolumeUp, "Speaker"))
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 20.dp)) {
            Text("Audio", style = MaterialTheme.typography.headlineSmallEmphasized, modifier = Modifier.padding(start = 4.dp, bottom = 16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                options.forEachIndexed { i, (route, icon, label) ->
                    SheetRow(
                        icon, label, if (audio.route == route) "In use" else null, i, options.size,
                        onClick = {
                            haptics.play(Haptic.Segment)
                            Calls.route(route)
                            scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss() }
                        },
                    )
                }
            }
        }
    }
}

/** a caller with no name: digits, spaces and + only, shown on one line */
internal fun String.isNumber() = isNotEmpty() && none { it.isLetter() }
