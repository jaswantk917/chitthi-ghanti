package io.github.jaswantk917.ghanti.ui.incall

import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import java.time.LocalDate
import io.github.jaswantk917.ghanti.data.Birthdays
import io.github.jaswantk917.ghanti.ui.components.PhotoCap
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.offset
import android.telecom.CallAudioState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalTaxi
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.layout
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.blur.BlurRadiusSpec
import androidx.compose.ui.graphics.blur.BlurStop
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import io.github.jaswantk917.ghanti.data.CallStyle
import io.github.jaswantk917.ghanti.incall.CallAssistClient
import io.github.jaswantk917.ghanti.incall.CallUi
import io.github.jaswantk917.ghanti.incall.Calls
import io.github.jaswantk917.ghanti.incall.Phase
import io.github.jaswantk917.ghanti.ui.components.Avatar
import io.github.jaswantk917.ghanti.ui.components.AvatarHint
import io.github.jaswantk917.ghanti.ui.components.pressMorph
import io.github.jaswantk917.ghanti.ui.util.Haptic
import io.github.jaswantk917.ghanti.ui.util.LocalBlur
import io.github.jaswantk917.ghanti.ui.util.pressScale
import io.github.jaswantk917.ghanti.ui.util.rememberHaptics
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The photo page: the contact's own photo across the top (or, without one, a picture made for the
 * call: [CallArt]), fading into a colour taken from it, their name large on the left, and the buttons
 * in its colours with one big round one on the right, where the thumb is. The same calls, sheets and
 * actions as the classic page; only the look differs.
 */
@Composable
internal fun PhotoPage(
    art: CallArt,
    call: CallUi,
    others: List<CallUi>,
    audio: CallAudioState?,
    endedAt: Long?,
    locked: Boolean,
    mode: Mode,
    tones: String,
    hints: @Composable () -> Unit,
    assist: CallAssistClient.Ui = CallAssistClient.Ui(),
    onSelectIvr: (Char) -> Unit = {},
    onStartHold: () -> Unit = {},
    onReturnFromHold: () -> Unit = {},
    onStopAssist: () -> Unit = {},
    onKeypad: (Boolean) -> Unit,
    onTone: (Char) -> Unit,
    onReplies: () -> Unit,
    onRoutes: () -> Unit,
    onAddCall: () -> Unit,
    onPeople: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val haptics = rememberHaptics()
    val pendingAudio by Calls.pendingAudio.collectAsState()
    val ended = endedAt != null
    val speaker = Calls.effectiveRoute(audio?.route, pendingAudio) == CallAudioState.ROUTE_SPEAKER && !ended
    val dialing = call.phase == Phase.Dialing && !ended
    val waiting = (call.phase == Phase.Ringing || dialing) && !ended

    // the page settles in: the photo eases back from a little close and the words rise into place on Material's
    // slow spatial spring (a full-screen move); both fade in on the slow effects spring, which doesn't overshoot
    val enter = remember { Animatable(0f) }
    val shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { enter.animateTo(1f, motion.slowSpatialSpec()) }
        launch { shown.animateTo(1f, motion.slowEffectsSpec()) }
    }
    // while it rings or connects the photo breathes: a slow loop in the background, so on a timer rather than a
    // spring (springs answer a touch); once someone picks up it settles on the slow spatial spring
    val breath = remember { Animatable(1f) }
    LaunchedEffect(waiting) {
        if (waiting) {
            while (true) {
                breath.animateTo(if (dialing) 1.045f else 1.035f, tween(if (dialing) 1_900 else 2_400, easing = FastOutSlowInEasing))
                breath.animateTo(1f, tween(if (dialing) 1_900 else 2_400, easing = FastOutSlowInEasing))
            }
        } else {
            breath.animateTo(1f, motion.slowSpatialSpec())
        }
    }
    // brief luminous bloom when an outgoing call transitions from dialing to connected
    var wasDialing by remember { mutableStateOf(dialing) }
    val connectBloom = remember { Animatable(0f) }
    LaunchedEffect(call.phase, ended) {
        if (wasDialing && call.phase == Phase.Active && !ended) {
            connectBloom.snapTo(1f)
            connectBloom.animateTo(0f, tween(520, easing = FastOutSlowInEasing))
        }
        wasDialing = dialing
    }
    // on speaker the phone is away from your face, so the photo comes forward, as the classic face does
    val zoom by animateFloatAsState(if (speaker) 1.07f else 1f, motion.slowSpatialSpec(), label = "zoom")
    val other = others.firstOrNull()
    val incoming = other?.takeIf { it.phase == Phase.Ringing && !ended }
    val assistActive = other == null && !ended && assist.mode != CallAssistClient.Mode.Off
    val holdReady = assistActive && assist.mode == CallAssistClient.Mode.Hold && assist.holdStage == CallAssistClient.HoldStage.HumanReady
    val dark = io.github.jaswantk917.sheet.LocalDarkTheme.current
    // on hold, dialing, or while another call/assist takes focus, the photo softens; once connected it blooms to full colour
    val colour by animateFloatAsState(
        when {
            ended -> 0f
            call.phase == Phase.Holding -> 0.3f
            incoming != null || assistActive -> 0.32f
            dialing -> 0.76f
            else -> 1f
        },
        motion.slowEffectsSpec(), label = "colour",
    )

    // a call ringing over this one or Hold for Me alerting: dim the active page so the card owns focus
    val dim by animateFloatAsState(
        when {
            incoming != null || holdReady -> if (dark) 0.78f else 0.72f
            assistActive -> if (dark) 0.56f else 0.52f
            else -> 0f
        },
        motion.slowEffectsSpec(), label = "dim",
    )
    val focusAlpha by animateFloatAsState(
        if (incoming != null || holdReady) 0.52f else 1f,
        motion.slowEffectsSpec(), label = "focus",
    )

    // a second call ringing takes over the whole photo stage so it's unmistakable, shows the
    // incoming caller's own photo/art, and puts Decline + Hold & answer right under your thumb
    var lastIncoming by remember { mutableStateOf(incoming) }
    if (incoming != null) lastIncoming = incoming
    AnimatedContent(
        targetState = incoming != null,
        transitionSpec = {
            (fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.defaultSpatialSpec(), initialScale = 0.96f)) togetherWith
                (fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 0.96f))
        },
        modifier = Modifier.fillMaxSize(),
        label = "photo-waiting-takeover",
    ) { hasIncoming ->
        if (hasIncoming && lastIncoming != null) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                PhotoWaitingTakeover(
                    activeCall = call,
                    incoming = lastIncoming!!,
                    canHoldCurrent = call.phase == Phase.Active && call.canHold,
                    pageHeight = maxHeight,
                )
            }
        } else {
            // how far down the photo the page's bottom is: it changes as the words climb, and only the veil follows it
            val reach = remember { mutableIntStateOf(0) }
            val contentTopPx = remember { mutableIntStateOf(0) }
            val density = LocalDensity.current
            val statusTopPx = WindowInsets.statusBars.getTop(density)
            BoxWithConstraints(Modifier.fillMaxSize().background(scheme.surface)) {
                val isCompactLandscape = maxWidth > maxHeight && maxHeight < 520.dp
                // the button block's width: the page less its side margins
                val width = maxWidth - 48.dp
                val pageHeight = maxHeight
                if (isCompactLandscape) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(0.44f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(28.dp)),
                        ) {
                            LandscapeHeroVisual(
                                art = art,
                                scale = zoom * breath.value * (1.06f - 0.06f * enter.value),
                                colour = colour,
                                alpha = shown.value.coerceIn(0f, 1f),
                                moving = waiting,
                                dialing = dialing,
                                bloom = connectBloom.value,
                                birthday = Birthdays.isToday(call.person?.birthday, LocalDate.now()),
                                dim = dim,
                            )
                            Box(
                                Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0f to Color.Transparent,
                                            0.38f to Color.Transparent,
                                            0.72f to scheme.surface.copy(alpha = 0.78f),
                                            1f to scheme.surface.copy(alpha = 0.96f),
                                        ),
                                    ),
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                    .graphicsLayer { alpha = shown.value.coerceIn(0f, 1f) * focusAlpha },
                            ) {
                                Status(call, endedAt)
                                Spacer(Modifier.height(2.dp))
                                val number = call.title.isNumber()
                                Text(
                                    call.title,
                                    style = MaterialTheme.typography.headlineMediumEmphasized.copy(lineHeight = 1.06.em),
                                    color = scheme.onSurface,
                                    maxLines = if (number) 1 else 2,
                                    overflow = TextOverflow.Ellipsis,
                                    autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = if (number) 30.sp else 34.sp, stepSize = 2.sp),
                                )
                                if (call.participants.isNotEmpty() && !ended) {
                                    TextButton(
                                        onClick = { haptics.play(Haptic.Tap); onPeople() },
                                        modifier = Modifier.graphicsLayer { translationX = -12.dp.toPx() },
                                    ) {
                                        Icon(Icons.Rounded.Groups, null, Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("${call.participants.size} people")
                                    }
                                } else {
                                    Secondary(call, tones, Modifier.graphicsLayer { translationX = -6.dp.toPx() })
                                }
                                Spacer(Modifier.height(6.dp))
                                hints()
                            }
                        }

                        Column(
                            modifier = Modifier.weight(0.56f).fillMaxHeight(),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            val heldOther = other?.takeIf { it.phase != Phase.Ringing && !ended }
                            var lastHeld by remember { mutableStateOf(heldOther) }
                            if (heldOther != null) lastHeld = heldOther
                            AnimatedVisibility(
                                heldOther != null,
                                enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                                exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
                            ) {
                                lastHeld?.let { OtherCall(it, Modifier.padding(bottom = 10.dp)) }
                            }
                            AnimatedVisibility(
                                assistActive,
                                enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                                exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
                            ) {
                                CallAssistCard(
                                    assist = assist,
                                    onSelectOption = onSelectIvr,
                                    onSwitchToHold = onStartHold,
                                    onReturnFromHold = onReturnFromHold,
                                    onClose = onStopAssist,
                                    maxHeight = (pageHeight * 0.40f).coerceAtLeast(120.dp),
                                    modifier = Modifier.padding(bottom = 10.dp),
                                )
                            }
                            BoxWithConstraints(Modifier.fillMaxWidth()) {
                                val paneWidth = maxWidth
                                val reserve = max(sizes(paneWidth).big, LOCKED_HEIGHT)
                                Box(Modifier.fillMaxWidth().heightIn(min = if (mode == Mode.Keypad) 0.dp else reserve)) {
                                    AnimatedContent(
                                        targetState = mode,
                                        modifier = Modifier.fillMaxWidth().heightIn(min = if (mode == Mode.Keypad) 0.dp else reserve),
                                        contentAlignment = Alignment.Center,
                                        transitionSpec = {
                                            val enterSpec = fadeIn(motion.defaultEffectsSpec()) + slideInVertically(motion.defaultSpatialSpec()) { it / 4 } + scaleIn(motion.defaultSpatialSpec(), initialScale = 0.92f)
                                            val exitSpec = fadeOut(motion.fastEffectsSpec()) + slideOutVertically(motion.fastSpatialSpec()) { it / 4 } + scaleOut(motion.fastSpatialSpec(), targetScale = 0.92f)
                                            (enterSpec togetherWith exitSpec) using SizeTransform(clip = true) { _, _ ->
                                                spring(dampingRatio = 0.92f, stiffness = 540f)
                                            }
                                        },
                                        label = "mode-landscape",
                                    ) { shownMode ->
                                        when (shownMode) {
                                            Mode.Incoming -> PhotoIncoming(call, locked, onMessage = onReplies)
                                            Mode.Controls -> PhotoControls(call, callActions(call, audio, others, { onKeypad(true) }, onRoutes, onAddCall))
                                            Mode.Keypad -> KeypadArea(call, onTone, onHide = { onKeypad(false) }, compact = true)
                                            Mode.Sim -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { SimChooser(call) }
                                            Mode.Ended -> if (LocalDropped.current) DroppedOffer(call) else Spacer(Modifier.height(1.dp))
                                        }
                                    }
                                    val answering = when {
                                        mode == Mode.Incoming && !locked -> true
                                        mode == Mode.Controls -> false
                                        else -> null
                                    }
                                    var lastAnswering by remember { mutableStateOf(answering ?: true) }
                                    if (answering != null) lastAnswering = answering
                                    androidx.compose.animation.AnimatedVisibility(
                                        answering != null,
                                        modifier = Modifier.align(Alignment.CenterEnd),
                                        enter = fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.defaultSpatialSpec(), initialScale = 0.8f),
                                        exit = fadeOut(tween(90, easing = FastOutSlowInEasing)) + scaleOut(tween(100, easing = FastOutSlowInEasing), targetScale = 0.86f),
                                    ) { MorphRound(call, lastAnswering, sizes(paneWidth).big) }
                                }
                            }
                        }
                    }
                } else {
                    Layout(
                        contents = listOf(
                            {
                                Box {
                                    Hero(art, scale = zoom * breath.value * (1.06f - 0.06f * enter.value), colour = colour, alpha = shown.value.coerceIn(0f, 1f), moving = waiting, pageHeight = pageHeight, reach = { reach.intValue }, birthday = Birthdays.isToday(call.person?.birthday, LocalDate.now()))
                                    if (dialing || connectBloom.value > 0f) {
                                        DialingAura(
                                            art = art,
                                            dialing = dialing,
                                            bloom = connectBloom.value,
                                            modifier = Modifier.matchParentSize(),
                                        )
                                    }
                                    Box(Modifier.matchParentSize().graphicsLayer { alpha = dim }.background(scheme.surface))
                                }
                            },
                            {
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .navigationBarsPadding()
                                        .padding(horizontal = 24.dp)
                                        .graphicsLayer {
                                            alpha = shown.value.coerceIn(0f, 1f) * focusAlpha
                                            translationY = (1f - enter.value) * 28.dp.toPx()
                                        },
                                ) {
                                    Status(call, endedAt)
                                    Spacer(Modifier.height(2.dp))
                                    // a long name gets smaller to fit two lines instead of being cut; a number keeps to one
                                    // line, a little smaller still, rather than breaking partway (user, 12-04)
                                    val number = call.title.isNumber()
                                    Text(
                                        call.title,
                                        style = MaterialTheme.typography.displayMediumEmphasized.copy(lineHeight = 1.06.em),
                                        color = scheme.onSurface,
                                        maxLines = if (number) 1 else 2,
                                        overflow = TextOverflow.Ellipsis,
                                        autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = if (number) 44.sp else 52.sp, stepSize = 2.sp),
                                    )
                                    if (call.participants.isNotEmpty() && !ended) {
                                        // the button's padding pulled back, so its icon lines up under the name
                                        TextButton(
                                            onClick = { haptics.play(Haptic.Tap); onPeople() },
                                            modifier = Modifier.graphicsLayer { translationX = -12.dp.toPx() },
                                        ) {
                                            Icon(Icons.Rounded.Groups, null, Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("${call.participants.size} people")
                                        }
                                    } else {
                                        // the number's tap target is padded, so pull it back to line up under the name
                                        Secondary(call, tones, Modifier.graphicsLayer { translationX = -6.dp.toPx() })
                                    }
                                    Spacer(Modifier.height(14.dp))
                                    // the note's row keeps its height while it rings (no note yet; "Add a note" stands 44 dp), and the buttons' area is
                                    // the same height ringing, talking and ended: answering doesn't move the name
                                    Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) { hints() }
                                    Spacer(Modifier.height(24.dp))
                                    val reserve = max(sizes(width).big, LOCKED_HEIGHT)
                                    Box(Modifier.fillMaxWidth().heightIn(min = reserve)) {
                                        AnimatedContent(
                                            targetState = mode,
                                            modifier = Modifier.fillMaxWidth().heightIn(min = reserve),
                                            contentAlignment = Alignment.BottomStart,
                                            transitionSpec = {
                                                val enter = fadeIn(motion.defaultEffectsSpec()) + slideInVertically(motion.defaultSpatialSpec()) { it / 4 } + scaleIn(motion.defaultSpatialSpec(), initialScale = 0.92f)
                                                val exit = fadeOut(motion.fastEffectsSpec()) + slideOutVertically(motion.fastSpatialSpec()) { it / 4 } + scaleOut(motion.fastSpatialSpec(), targetScale = 0.92f)
                                                (enter togetherWith exit) using SizeTransform(clip = true) { _, _ ->
                                                    spring(dampingRatio = 0.92f, stiffness = 540f)
                                                }
                                            },
                                            label = "mode",
                                        ) { shown ->
                                            when (shown) {
                                                Mode.Incoming -> PhotoIncoming(call, locked, onMessage = onReplies)
                                                Mode.Controls -> PhotoControls(call, callActions(call, audio, others, { onKeypad(true) }, onRoutes, onAddCall))
                                                Mode.Keypad -> KeypadArea(call, onTone, onHide = { onKeypad(false) })
                                                Mode.Sim -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { SimChooser(call) }
                                                Mode.Ended -> if (LocalDropped.current) DroppedOffer(call) else Spacer(Modifier.height(1.dp))
                                            }
                                        }
                                        // one big round button for the whole call, at the same spot ringing and talking: Answer, and
                                        // answered, the same button turns red as its handset tips down into End. The rest changes around it
                                        val answering = when {
                                            mode == Mode.Incoming && !locked -> true
                                            mode == Mode.Controls -> false
                                            else -> null
                                        }
                                        var lastAnswering by remember { mutableStateOf(answering ?: true) }
                                        if (answering != null) lastAnswering = answering
                                        androidx.compose.animation.AnimatedVisibility(
                                            answering != null,
                                            modifier = Modifier.align(Alignment.BottomEnd),
                                            enter = fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.defaultSpatialSpec(), initialScale = 0.8f),
                                            // ending or opening Keypad, it dissolves cleanly without overlapping KeypadArea
                                            exit = fadeOut(tween(90, easing = FastOutSlowInEasing)) + scaleOut(tween(100, easing = FastOutSlowInEasing), targetScale = 0.86f),
                                        ) { MorphRound(call, lastAnswering, sizes(width).big) }
                                    }
                                    Spacer(Modifier.height(28.dp))
                                }
                            },
                        ),
                        modifier = Modifier.fillMaxSize(),
                    ) { (heroes, contents), constraints ->
                        val width = constraints.maxWidth
                        val height = constraints.maxHeight
                        val content = contents.first().measure(Constraints(minWidth = width, maxWidth = width, maxHeight = height))
                        val top = height - content.height
                        // the photo is square at the top; when the words climb higher (a short phone, the keypad open),
                        // it slides up with them so its faded edge stays behind the name instead of the name sitting on the photo
                        val side = width
                        // the photo's square is at the top of it; the rest reaches down behind the words to the bottom of the page.
                        // It's measured once at the tallest it can need and only moves: resized as the keypad slid in, the blur
                        // was redone over the whole photo every frame, 250 ms and more a frame (user, 12-04: "the ui lags a lot")
                        val tallest = height + maxOf(0, side - OVERLAP.roundToPx())
                        val heroTop = min(0, top + OVERLAP.roundToPx() - side).coerceAtLeast(height - tallest)
                        val hero = heroes.first().measure(Constraints.fixed(width, tallest))
                        layout(width, height) {
                            reach.intValue = height - heroTop
                            contentTopPx.intValue = top
                            hero.place(0, heroTop)
                            content.place(0, top)
                        }
                    }
                    // a held second call stays a calm pill over the photo under the status bar
                    val heldOther = other?.takeIf { it.phase != Phase.Ringing && !ended }
                    var lastHeld by remember { mutableStateOf(heldOther) }
                    if (heldOther != null) lastHeld = heldOther
                    AnimatedVisibility(
                        heldOther != null,
                        modifier = Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 16.dp, vertical = 12.dp),
                        enter = slideInVertically(motion.defaultSpatialSpec()) { -it / 2 } + fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.defaultSpatialSpec(), initialScale = 0.94f),
                        exit = slideOutVertically(motion.fastSpatialSpec()) { -it / 2 } + fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 0.94f),
                    ) {
                        lastHeld?.let { OtherCall(it) }
                    }
                    // active-call assistant (IVR menu or Hold for Me) sits strictly above the call timer/name block
                    val assistHeadroom = with(density) {
                        val topPx = contentTopPx.intValue
                        if (topPx > statusTopPx) ((topPx - statusTopPx).toDp() - 28.dp).coerceAtLeast(148.dp) else (pageHeight * 0.36f)
                    }
                    AnimatedVisibility(
                        assistActive,
                        modifier = Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 16.dp, vertical = 12.dp),
                        enter = slideInVertically(motion.defaultSpatialSpec()) { -it / 2 } + fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.defaultSpatialSpec(), initialScale = 0.94f),
                        exit = slideOutVertically(motion.fastSpatialSpec()) { -it / 2 } + fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 0.94f),
                    ) {
                        CallAssistCard(
                            assist = assist,
                            onSelectOption = onSelectIvr,
                            onSwitchToHold = onStartHold,
                            onReturnFromHold = onReturnFromHold,
                            onClose = onStopAssist,
                            maxHeight = assistHeadroom,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LandscapeHeroVisual(
    art: CallArt,
    scale: Float,
    colour: Float,
    alpha: Float,
    moving: Boolean,
    dialing: Boolean,
    bloom: Float,
    birthday: Boolean,
    dim: Float,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier
            .fillMaxSize()
            .graphicsLayer {
                clip = true
                this.alpha = alpha
            },
    ) {
        if (art is CallArt.Photo) {
            Image(
                art.image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = if (colour < 1f) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(colour) }) else null,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin(0.5f, 0.38f)
                    },
            )
            if (birthday) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = TransformOrigin(0.5f, 0.38f)
                        },
                ) { PhotoCap(art.image) }
            }
        } else {
            MadeTop(art, scale, colour, moving)
        }
        if (dialing || bloom > 0f) {
            DialingAura(art = art, dialing = dialing, bloom = bloom, modifier = Modifier.matchParentSize())
        }
        if (dim > 0f) {
            Box(Modifier.matchParentSize().graphicsLayer { this.alpha = dim }.background(scheme.surface))
        }
    }
}

/**
 * Full-page photo takeover when a second call rings over an active call:
 * - Incoming caller's own Photo or CallArt breathes across the top in their PhotoTheme palette
 * - Active call stays visible in a calm top pill ("On call · Name · 1:16") with zero risk of accidental hang-up
 * - Decline, Hold & answer (with luminous spotlight rim), and End current & answer sit in the thumb zone
 */
@Composable
private fun PhotoWaitingTakeover(
    activeCall: CallUi,
    incoming: CallUi,
    canHoldCurrent: Boolean,
    pageHeight: Dp,
) {
    val fallbackArt = remember(incoming.participants, incoming.person, incoming.outcome?.guess) { madeArt(incoming) }
    val incomingArt = when (val state = rememberCallArt(incoming, CallStyle.Photo)) {
        is ArtState.Ready -> state.art
        else -> fallbackArt
    }
    PhotoTheme(incomingArt.seed) {
        val scheme = MaterialTheme.colorScheme
        val dark = io.github.jaswantk917.sheet.LocalDarkTheme.current
        val haptics = rememberHaptics()
        val accent = if (dark) Color(0xFF7BE89A) else AnswerGreen
        val accentInk = if (dark) Color(0xFF9DF2B0) else Color(0xFF136F2E)
        val breath = remember { Animatable(1f) }
        LaunchedEffect(incoming.call) {
            while (true) {
                breath.animateTo(1.035f, tween(2_200, easing = FastOutSlowInEasing))
                breath.animateTo(1f, tween(2_200, easing = FastOutSlowInEasing))
            }
        }
        val pulse = rememberInfiniteTransition(label = "waiting-pulse").animateFloat(
            0f, 1f, infiniteRepeatable(tween(1_500, easing = LinearEasing)), label = "ring",
        )
        val reach = remember { mutableIntStateOf(0) }

        val incomingIdentity: @Composable () -> Unit = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(AnswerGreen.copy(alpha = if (dark) 0.28f else 0.16f))
                        .border(1.dp, accent.copy(alpha = 0.45f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(12.dp).drawBehind {
                            val p = pulse.value
                            drawCircle(accent.copy(alpha = 0.55f * (1f - p)), radius = size.minDimension * (0.28f + 0.34f * p))
                            drawCircle(accent, radius = size.minDimension * 0.28f)
                        },
                    )
                    Spacer(Modifier.width(7.dp))
                    Text("Also calling", style = MaterialTheme.typography.labelLarge, color = accentInk, maxLines = 1)
                }
                if (incoming.silenced) {
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .background(scheme.surfaceContainerHigh)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.NotificationsOff, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Silent", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            val numberTitle = incoming.title.isNumber()
            Text(
                incoming.title,
                style = MaterialTheme.typography.displayMediumEmphasized.copy(lineHeight = 1.06.em),
                color = scheme.onSurface,
                maxLines = if (numberTitle) 1 else 2,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = if (numberTitle) 42.sp else 50.sp, stepSize = 2.sp),
            )
            val guess = incoming.outcome?.guess
            if (guess != null) {
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(scheme.surfaceContainerHigh.copy(alpha = 0.92f))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        when {
                            guess.confident -> Icons.Rounded.Verified
                            guess.ride -> Icons.Rounded.LocalTaxi
                            else -> Icons.Rounded.DeliveryDining
                        },
                        contentDescription = null,
                        tint = accentInk,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        guess.title + (guess.detail?.let { " · $it" } ?: ""),
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                val sub = when {
                    incoming.person != null || incoming.networkName != null -> incoming.number.takeIf { it.isNotBlank() }
                    incoming.number.isNotBlank() -> "Not in your contacts"
                    else -> null
                }
                if (sub != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        sub,
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.StartEllipsis,
                    )
                }
            }
        }

        val waitingActions: @Composable () -> Unit = {
            if (activeCall.phase == Phase.Active && canHoldCurrent) {
                val endInteraction = remember { MutableInteractionSource() }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .pressScale(endInteraction, 0.96f)
                        .clip(CircleShape)
                        .background(scheme.surfaceContainerHigh)
                        .clickable(interactionSource = endInteraction, indication = null, role = Role.Button) {
                            haptics.play(Haptic.Tap)
                            Calls.hangUp(activeCall.call)
                            Calls.answer(incoming.call)
                        }
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.CallEnd, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "End current & answer",
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WaitingActionPill(
                    icon = Icons.Rounded.CallEnd,
                    label = "Decline",
                    container = DeclineRed,
                    bob = false,
                    height = 64.dp,
                    modifier = Modifier.weight(0.42f),
                ) { haptics.play(Haptic.Delete); Calls.decline(incoming.call) }
                WaitingActionPill(
                    icon = Icons.Rounded.Call,
                    label = if (canHoldCurrent) "Hold & answer" else "Answer",
                    container = AnswerGreen,
                    bob = true,
                    spotlight = true,
                    height = 64.dp,
                    modifier = Modifier.weight(0.58f),
                ) { haptics.play(Haptic.Success); Calls.answer(incoming.call) }
            }
        }

        BoxWithConstraints(Modifier.fillMaxSize().background(scheme.surface)) {
            val isCompactLandscape = maxWidth > maxHeight && maxHeight < 520.dp
            if (isCompactLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(28.dp)),
                    ) {
                        LandscapeHeroVisual(
                            art = incomingArt,
                            scale = breath.value,
                            colour = 1f,
                            alpha = 1f,
                            moving = true,
                            dialing = false,
                            bloom = 0f,
                            birthday = Birthdays.isToday(incoming.person?.birthday, LocalDate.now()),
                            dim = 0f,
                        )
                        Box(
                            Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        0.35f to Color.Transparent,
                                        0.72f to scheme.surface.copy(alpha = 0.8f),
                                        1f to scheme.surface.copy(alpha = 0.96f),
                                    ),
                                ),
                        )
                        Column(
                            Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            incomingIdentity()
                        }
                    }
                    Column(
                        modifier = Modifier.weight(0.54f).fillMaxHeight(),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        ActiveCallPill(
                            active = activeCall,
                            canHoldCurrent = canHoldCurrent,
                            modifier = Modifier.padding(bottom = 16.dp),
                        )
                        waitingActions()
                    }
                }
            } else {
                Layout(
                    contents = listOf(
                        {
                            Hero(
                                art = incomingArt,
                                scale = breath.value,
                                colour = 1f,
                                alpha = 1f,
                                moving = true,
                                pageHeight = pageHeight,
                                reach = { reach.intValue },
                                birthday = Birthdays.isToday(incoming.person?.birthday, LocalDate.now()),
                            )
                        },
                        {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 24.dp),
                            ) {
                                incomingIdentity()
                                Spacer(Modifier.height(22.dp))
                                waitingActions()
                                Spacer(Modifier.height(28.dp))
                            }
                        },
                    ),
                    modifier = Modifier.fillMaxSize(),
                ) { (heroes, contents), constraints ->
                    val width = constraints.maxWidth
                    val height = constraints.maxHeight
                    val content = contents.first().measure(Constraints(minWidth = width, maxWidth = width, maxHeight = height))
                    val top = height - content.height
                    val side = width
                    val tallest = height + maxOf(0, side - OVERLAP.roundToPx())
                    val heroTop = min(0, top + OVERLAP.roundToPx() - side).coerceAtLeast(height - tallest)
                    val hero = heroes.first().measure(Constraints.fixed(width, tallest))
                    layout(width, height) {
                        reach.intValue = height - heroTop
                        hero.place(0, heroTop)
                        content.place(0, top)
                    }
                }
                // Calm top status pill keeping the ongoing call grounded and visible while you decide
                ActiveCallPill(
                    active = activeCall,
                    canHoldCurrent = canHoldCurrent,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun ActiveCallPill(active: CallUi, canHoldCurrent: Boolean, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val dark = io.github.jaswantk917.sheet.LocalDarkTheme.current
    val dot = if (dark) Color(0xFF7BE89A) else AnswerGreen
    val surface = if (dark) scheme.surfaceContainerHigh.copy(alpha = 0.92f) else scheme.surfaceContainerLowest.copy(alpha = 0.94f)
    Row(
        modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(surface)
            .border(1.dp, scheme.outlineVariant.copy(alpha = if (dark) 0.45f else 0.6f), CircleShape)
            .padding(start = 8.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(
            name = active.person?.name,
            photo = active.person?.photo,
            seed = active.number,
            size = 36.dp,
            picture = active.person?.picture,
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(dot))
                Spacer(Modifier.width(6.dp))
                Text(
                    "On call",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Text(
                active.title,
                style = MaterialTheme.typography.titleSmall,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (canHoldCurrent) {
            Spacer(Modifier.width(8.dp))
            Text(
                "Will hold",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(scheme.surfaceContainerHighest)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
    }
}

@Composable
private fun WaitingActionPill(
    icon: ImageVector,
    label: String,
    container: Color,
    bob: Boolean,
    spotlight: Boolean = false,
    height: Dp = 56.dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val nudge = if (bob) {
        rememberInfiniteTransition(label = "waiting-bob").animateFloat(0f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "bob").value
    } else 0f
    Box(
        modifier
            .height(height)
            .pressScale(interaction, 0.95f)
            .clip(CircleShape)
            .background(container)
            .then(
                if (spotlight) {
                    Modifier.spotlit(
                        shape = CircleShape,
                        beam = Color.White.copy(alpha = 0.72f),
                        restingRim = Color.White.copy(alpha = 0.28f),
                    )
                } else Modifier,
            )
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp).graphicsLayer {
                    translationY = -2.5.dp.toPx() * nudge
                    val s = 1f + 0.06f * nudge
                    scaleX = s
                    scaleY = s
                },
            )
            Spacer(Modifier.width(8.dp))
            Text(
                label,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 16.sp, stepSize = 1.sp),
            )
        }
    }
}

/**
 * Luminous sonar waves radiating from the caller's detected face (via on-device [CapSpots.findFace])
 * while an outgoing call waits to connect — falling back cleanly to a centered halo `(0.5, 0.42)`
 * when no face is found or on made art. Drawn in a lightweight Canvas overlay so the blurred photo
 * layer is never re-blurred per frame.
 */
@Composable
private fun DialingAura(art: CallArt, dialing: Boolean, bloom: Float, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val dark = io.github.jaswantk917.sheet.LocalDarkTheme.current
    val photo = (art as? CallArt.Photo)?.image
    val face by produceState<FaceSpot?>(null, photo) {
        value = photo?.let { img -> withContext(Dispatchers.Default) { CapSpots.findFace(img.asAndroidBitmap()) } }
    }
    val wave by rememberInfiniteTransition(label = "dialing-wave").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2_200, easing = LinearEasing)),
        label = "wave",
    )
    val auraAlpha by animateFloatAsState(
        if (dialing) 1f else 0f,
        MaterialTheme.motionScheme.slowEffectsSpec(),
        label = "dialing-aura-alpha",
    )
    val ringColor = scheme.primary
    val glowColor = if (dark) scheme.primaryContainer else scheme.primary
    Canvas(modifier) {
        val side = size.width
        val placed = if (face != null && photo != null) {
            CapSpots.placeFace(face!!, photo.width.toFloat(), photo.height.toFloat(), side)
        } else {
            FacePlace(x = side * 0.5f, y = side * 0.42f, radius = side * 0.16f)
        }
        val center = Offset(placed.x, placed.y)
        val baseRadius = placed.radius
        val travel = side * 0.48f

        if (auraAlpha > 0.01f) {
            // Soft atmospheric radial sheen pulsing gently behind the waves
            val breathe = 0.5f + 0.5f * kotlin.math.sin(wave * 2f * kotlin.math.PI.toFloat())
            val glowRadius = baseRadius + travel * 0.95f
            drawCircle(
                brush = Brush.radialGradient(
                    0f to glowColor.copy(alpha = (if (dark) 0.24f else 0.16f) * auraAlpha * (0.75f + 0.25f * breathe)),
                    0.65f to glowColor.copy(alpha = (if (dark) 0.08f else 0.05f) * auraAlpha),
                    1f to Color.Transparent,
                    center = center,
                    radius = glowRadius,
                ),
                radius = glowRadius,
                center = center,
            )

            // Three staggered expanding sonar rings radiating outward from the face / center halo
            for (i in 0 until 3) {
                val p = (wave + i / 3f) % 1f
                val eased = 1f - (1f - p) * (1f - p)
                val radius = baseRadius + travel * eased
                val fadeIn = (p / 0.14f).coerceIn(0f, 1f)
                val fadeOut = (1f - p) * (1f - p)
                val alpha = fadeIn * fadeOut * (if (dark) 0.62f else 0.52f) * auraAlpha
                val strokeWidth = (3.5f - 1.8f * eased).dp.toPx()
                drawCircle(
                    color = ringColor.copy(alpha = alpha),
                    radius = radius,
                    center = center,
                    style = Stroke(width = strokeWidth),
                )
            }
        }

        if (bloom > 0.01f) {
            val radius = baseRadius + travel * (0.35f + 0.65f * (1f - bloom))
            drawCircle(
                brush = Brush.radialGradient(
                    0f to AnswerGreen.copy(alpha = 0.28f * bloom),
                    0.6f to scheme.primary.copy(alpha = 0.16f * bloom),
                    1f to Color.Transparent,
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )
        }
    }
}

/** how far the photo's faded edge reaches under the top of the words */
private val OVERLAP = 96.dp

/** the locked ringing block: the reply pill, its gap and the slider */
private val LOCKED_HEIGHT = 48.dp + 20.dp + 88.dp

@Composable
private fun Hero(art: CallArt, scale: Float, colour: Float, alpha: Float, moving: Boolean, pageHeight: Dp, reach: () -> Int, birthday: Boolean = false) {
    val page = MaterialTheme.colorScheme.surface
    // where the phone can blur (Pixels, by default), the photo's lower half goes soft and carries on down the
    // page behind the name and the buttons: under the square is its own reflection, blurred past recognising,
    // so the colours run on unbroken. Elsewhere the colour alone fades the square into the page
    val blur = LocalBlur.current
    // once it's still, drawn whole into its own layer: the blur is worked out inside it, where nothing moves, so
    // sliding the photo up with the words moves a finished picture instead of blurring it again every frame. While
    // it breathes (ringing, connecting) it's redrawn every frame anyway, and the layer would only add to that
    BoxWithConstraints(
        Modifier.fillMaxSize().graphicsLayer {
            clip = true
            this.alpha = alpha
            compositingStrategy = if (moving) CompositingStrategy.Auto else CompositingStrategy.Offscreen
        },
    ) {
        val side = maxWidth
        val total = maxHeight
        // where the square ends, and the page's bottom when the photo sits at the top, as shares of the whole
        val square = (side / total).coerceIn(0f, 1f)
        val bottom = (pageHeight / total).coerceIn(square, 1f)
        val picture: @Composable (Modifier) -> Unit = { modifier ->
            Box(modifier.clipToBounds()) {
                if (art is CallArt.Photo) {
                    Image(
                        art.image,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        colorFilter = if (colour < 1f) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(colour) }) else null,
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            // faces sit a little above the middle of a contact photo
                            transformOrigin = TransformOrigin(0.5f, 0.4f)
                        },
                    )
                } else {
                    MadeTop(art, scale, colour, moving)
                }
            }
        }
        if (blur) {
            val stops = meltStops(square, bottom)
            // the soft part is worked out on a sixteenth of the pixels and stretched back: blurred that far it's only
            // colours, so it looks the same. At full size it was blurred again every frame while the photo breathes,
            // 450 ms of the GPU a frame on the Realme (user, 12-04: "waiting screen still has the problem")
            Box(Modifier.fillMaxSize().shrunk(SHRINK, Modifier.melt(stops, shrink = SHRINK))) {
                picture(Modifier.size(side))
                // mirrored, its top edge is the square's bottom edge: no seam under the blur
                picture(Modifier.offset(y = side).size(side).graphicsLayer { scaleY = -1f })
                if (total > side * 2) picture(Modifier.offset(y = side * 2).size(side))
            }
            // the face stays full size: a sharp copy of the top of the square over the soft one, giving way to it
            // where the blur is past showing any detail, and ending there: the full-size blur costs the most lower down
            val sharp = side * SHARP_TO
            Box(
                Modifier.fillMaxWidth().height(sharp)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(Brush.verticalGradient(0f to Color.Black, GIVE_WAY / SHARP_TO to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
                    }
                    .melt(stops, share = sharp / total),
            ) {
                // the whole square, cut off by the layer: squeezed into it, the photo was cropped again and sat higher
                picture(Modifier.wrapContentHeight(Alignment.Top, unbounded = true).size(side))
            }
        } else {
            picture(Modifier.size(side))
        }
        // on their birthday, a party cap on the head the phone finds, breathing with the photo
        if (birthday && art is CallArt.Photo) {
            Box(Modifier.size(side).graphicsLayer { scaleX = scale; scaleY = scale; transformOrigin = TransformOrigin(0.5f, 0.4f) }) {
                PhotoCap(art.image)
            }
        }
        // the photo melts into the page; most of the change happens late, so the face stays clear. With the blur
        // carrying the colours on, the page's colour only veils them, a little more where the words and buttons sit.
        // The veil ends at the page's bottom wherever the photo sits; it's only drawn, so following it costs nothing
        Box(
            Modifier.fillMaxSize().drawBehind {
                val end = reach().toFloat().coerceAtLeast(size.width)
                val sq = size.width / end
                val stops = if (blur) {
                    arrayOf(
                        0f to Color.Transparent,
                        sq * 0.5f to Color.Transparent,
                        sq * 0.72f to page.copy(alpha = 0.3f),
                        sq to page.copy(alpha = 0.5f),
                        1f to page.copy(alpha = 0.72f),
                    )
                } else {
                    arrayOf(
                        0f to Color.Transparent,
                        sq * 0.5f to Color.Transparent,
                        sq * 0.72f to page.copy(alpha = 0.45f),
                        sq * 0.88f to page.copy(alpha = 0.86f),
                        sq to page,
                        1f to page,
                    )
                }
                drawRect(Brush.verticalGradient(*stops, startY = 0f, endY = end))
            },
        )
        // the clock and battery stay readable over a busy photo
        Box(
            Modifier.fillMaxWidth().height(120.dp).background(Brush.verticalGradient(listOf(page.copy(alpha = 0.6f), Color.Transparent))),
        )
    }
}

/**
 * Sharp down past the middle of the square, then softer and softer: eased in, so the chin stays crisp and
 * the square's bottom is a haze. Past it ([square] is where it ends, as a share of the height) the blur
 * keeps growing a little, a third of the way to the page's bottom ([bottom]), and holds, so the reflection
 * under it never comes into focus.
 */
private fun meltStops(square: Float, bottom: Float): List<Pair<Float, Float>> =
    listOf(0f to 0f, MELT_FROM * square to 0f) +
        listOf(0.2f, 0.4f, 0.6f, 0.8f, 1f).map { f -> (MELT_FROM + (1f - MELT_FROM) * f) * square to MELT_RADIUS * f * f * f } +
        listOf((square + (bottom - square) * 0.3f).coerceAtMost(1f) to HELD_RADIUS, 1f to HELD_RADIUS)

/**
 * The melt's [stops] (where, as a share of the whole picture's height, and how soft in dp) on a layer that holds
 * only the top [share] of the picture, drawn [shrink] times smaller than it shows.
 */
private fun Modifier.melt(stops: List<Pair<Float, Float>>, share: Float = 1f, shrink: Int = 1): Modifier {
    val inside = stops.filter { it.first < share }
    // where the layer ends, the softness there, between the stops either side of it
    val end = stops.firstOrNull { it.first >= share }?.let { next ->
        val last = inside.last()
        share to last.second + (next.second - last.second) * (share - last.first) / (next.first - last.first)
    }
    val spec = BlurRadiusSpec.verticalGradient((inside + listOfNotNull(end)).map { (at, radius) -> BlurStop(at / share, (radius / shrink).dp) })
    return blur { blurRadiusSpec = spec }
}

/**
 * The content laid out full size but drawn [by] times smaller into its own layer, which [effect] works on at that
 * size, and the layer stretched back over the whole box.
 */
private fun Modifier.shrunk(by: Int, effect: Modifier) = this
    .layout { measurable, constraints ->
        val small = measurable.measure(Constraints.fixed((constraints.maxWidth + by - 1) / by, (constraints.maxHeight + by - 1) / by))
        layout(constraints.maxWidth, constraints.maxHeight) {
            small.placeWithLayer(0, 0) {
                scaleX = by.toFloat()
                scaleY = by.toFloat()
                transformOrigin = TransformOrigin(0f, 0f)
            }
        }
    }
    .then(effect)
    .layout { measurable, constraints ->
        val full = measurable.measure(Constraints.fixed(constraints.maxWidth * by, constraints.maxHeight * by))
        layout(constraints.maxWidth, constraints.maxHeight) {
            full.placeWithLayer(0, 0) {
                scaleX = 1f / by
                scaleY = 1f / by
                transformOrigin = TransformOrigin(0f, 0f)
            }
        }
    }

// the face sits around 40% down a contact photo and the chin near 65%: the blur starts at half and is
// still under 2 dp at the chin
private const val MELT_FROM = 0.5f
private const val MELT_RADIUS = 36f
// what the reflection under the square is blurred to: colours, no shapes
private const val HELD_RADIUS = 56f
// how much smaller the soft layer is drawn, each way
private const val SHRINK = 4
// how far down the square the sharp copy starts giving way to the soft one (the blur is under 5 dp there), and
// where it's gone (18 dp)
private const val GIVE_WAY = 0.75f
private const val SHARP_TO = 0.9f

/** the button block's sizes from its width: three columns of pills on the left, a big circle on the right */
private class Sizes(val big: Dp, val pill: Dp, val tall: Dp, val small: Dp, val gap: Dp, val column: Dp)

private fun sizes(width: Dp): Sizes {
    val gap = 10.dp
    val big = (width * 0.42f).coerceIn(128.dp, 168.dp)
    val column = width - big - SPLIT
    val pill = (column - gap * 2) / 3
    val small = 52.dp
    return Sizes(big = big, pill = pill, tall = big - small - gap, small = small, gap = gap, column = column)
}

private val SPLIT = 16.dp

@Composable
private fun PhotoControls(call: CallUi, actions: List<CallAction>) {
    val haptics = rememberHaptics()
    val byKind = actions.associateBy { it.kind }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val s = sizes(maxWidth)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(s.gap)) {
                Row(horizontalArrangement = Arrangement.spacedBy(s.gap)) {
                    listOf(CallAction.Kind.Mute, CallAction.Kind.Speaker, CallAction.Kind.Keypad).forEach {
                        PillButton(byKind.getValue(it), s.pill, s.tall, tall = true)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(s.gap)) {
                    listOf(CallAction.Kind.Hold, CallAction.Kind.Add, CallAction.Kind.Extra).forEach {
                        PillButton(byKind.getValue(it), s.pill, s.small, tall = false)
                    }
                }
            }
            Spacer(Modifier.width(SPLIT))
            // the big round button is drawn over this room, the same one that answered
            Spacer(Modifier.size(s.big))
        }
    }
}

@Composable
private fun PhotoIncoming(call: CallUi, locked: Boolean, onMessage: () -> Unit) {
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    // unlocking with a finger mid-ring brings the buttons back
    AnimatedContent(
        locked,
        transitionSpec = {
            (fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.defaultSpatialSpec(), initialScale = 0.94f)) togetherWith
                (fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.defaultSpatialSpec(), targetScale = 0.94f))
        },
        label = "lock",
    ) { swipe ->
        if (swipe) {
            Column {
                if (call.number.isNotBlank()) {
                    WidePill(Icons.Rounded.Sms, "Reply with a message", scheme.surfaceContainerHigh, scheme.onSurface, height = 48.dp) {
                        haptics.play(Haptic.Tap); onMessage()
                    }
                    Spacer(Modifier.height(20.dp))
                }
                SwipeToAnswer(onAnswer = { Calls.answer(call.call) }, onDecline = { Calls.decline(call.call) })
            }
        } else {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val s = sizes(maxWidth)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.width(s.column), verticalArrangement = Arrangement.spacedBy(s.gap)) {
                        val message = call.number.isNotBlank()
                        WidePill(Icons.Rounded.CallEnd, "Decline", DeclineRed, Color.White, height = if (message) s.tall else s.big) {
                            haptics.play(Haptic.Delete); Calls.decline(call.call)
                        }
                        if (message) {
                            WidePill(Icons.Rounded.Sms, "Message", scheme.surfaceContainerHigh, scheme.onSurface, height = s.small) {
                                haptics.play(Haptic.Tap); onMessage()
                            }
                        }
                    }
                    Spacer(Modifier.width(SPLIT))
                    // the big round Answer is drawn over this room, and stays to become End
                    Spacer(Modifier.size(s.big))
                }
            }
        }
    }
}

/**
 * The call's big round button, ringing and talking alike: green with the handset up to answer (bobbing as it
 * rings), and once answered the same button warms to red as the handset tips down 135° into End.
 */
@Composable
private fun MorphRound(call: CallUi, answering: Boolean, size: Dp) {
    val haptics = rememberHaptics()
    val motion = MaterialTheme.motionScheme
    val colour by animateColorAsState(if (answering) AnswerGreen else DeclineRed, motion.slowEffectsSpec(), label = "round colour")
    val tip by animateFloatAsState(if (answering) 0f else 135f, motion.slowSpatialSpec(), label = "handset")
    val bob = rememberInfiniteTransition(label = "bob").animateFloat(0f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "bob")
    val bobbing by animateFloatAsState(if (answering) 1f else 0f, motion.defaultSpatialSpec(), label = "bobbing")
    BigRound(
        Icons.Rounded.Call, if (answering) "Answer" else "End call", colour, size,
        Modifier.graphicsLayer { translationY = -6.dp.toPx() * bob.value * bobbing },
        iconModifier = Modifier.graphicsLayer { rotationZ = tip },
    ) {
        if (answering) { haptics.play(Haptic.Success); Calls.answer(call.call) } else { haptics.play(Haptic.Delete); Calls.hangUp(call.call) }
    }
}

/** the big round button: end while talking, answer while it rings */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BigRound(icon: ImageVector, label: String, color: Color, size: Dp, modifier: Modifier = Modifier, iconModifier: Modifier = Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .size(size)
            .pressScale(interaction, 0.94f)
            .clip(pressMorph(MaterialShapes.Circle, MaterialShapes.Cookie9Sided, interaction))
            .background(color)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = Color.White, modifier = iconModifier.size(size * 0.3f)) }
}

/** a pill as wide as the left column, with its words: decline, or a message */
@Composable
private fun WidePill(icon: ImageVector, label: String, container: Color, content: Color, height: Dp, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(min(height / 2, 36.dp))
    Row(
        Modifier
            .fillMaxWidth()
            .height(height)
            .pressScale(interaction, 0.95f)
            .clip(shape)
            .background(container)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = content, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.titleMedium, color = content, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * A call button as a pill: round while off; on, it squares up and fills with the photo's colour, as the
 * selected button does on the music player this page follows. Icons only, as there: the app's heavy
 * type cut "Speaker" short in a pill this narrow. Each still says its name to a screen reader.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PillButton(action: CallAction, width: Dp, height: Dp, tall: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val round = min(width, height) / 2
    val corner by animateDpAsState(if (action.checked) round * 0.45f else round, MaterialTheme.motionScheme.fastSpatialSpec(), label = "corner")
    val container by animateColorAsState(if (action.checked) scheme.primary else scheme.surfaceContainerHigh, MaterialTheme.motionScheme.fastEffectsSpec(), label = "fill")
    val content by animateColorAsState(if (action.checked) scheme.onPrimary else scheme.onSurface, MaterialTheme.motionScheme.fastEffectsSpec(), label = "ink")
    val edge by animateColorAsState(
        if (tall && !action.checked) scheme.outline.copy(alpha = 0.4f) else Color.Transparent,
        MaterialTheme.motionScheme.fastEffectsSpec(), label = "edge",
    )
    val shape = RoundedCornerShape(corner)
    Box(
        Modifier
            .size(width, height)
            .graphicsLayer { alpha = if (action.enabled) 1f else 0.38f }
            .pressScale(interaction, 0.9f)
            .clip(shape)
            .background(container)
            .border(1.dp, edge, shape)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                enabled = action.enabled,
                role = Role.Button,
                onLongClick = action.onLongClick,
                onClick = action.onClick,
            )
            .semantics { if (action.checked) stateDescription = "On" },
        contentAlignment = Alignment.Center,
    ) {
        // only the pulsing one runs a clock, so idle buttons don't redraw every frame
        val beat = if (action.pulse) {
            rememberInfiniteTransition(label = "pulse").animateFloat(1f, 0.72f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "pulse").value
        } else 1f
        Icon(
            action.icon,
            action.label,
            tint = content,
            modifier = Modifier.size(if (tall) 30.dp else 24.dp).graphicsLayer { scaleX = beat; scaleY = beat },
        )
    }
}
