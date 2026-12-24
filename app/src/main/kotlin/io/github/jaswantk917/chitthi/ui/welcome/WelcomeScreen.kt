package io.github.jaswantk917.chitthi.ui.welcome

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import io.github.jaswantk917.chitthi.ui.util.Haptic
import io.github.jaswantk917.chitthi.ui.util.rememberHaptics
import kotlinx.coroutines.delay

private val shapes = listOf(
    MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny,
    MaterialShapes.Flower, MaterialShapes.SoftBurst, MaterialShapes.Cookie6Sided,
)

data class ChitthiOnboardingState(
    val isSmsApp: Boolean = false,
    val hasPermissions: Boolean = false,
    val declined: Boolean = false,
)

@Composable
fun WelcomeScreen(
    state: ChitthiOnboardingState,
    onAskSmsApp: () -> Unit,
    onAskPermissions: () -> Unit,
    onFinish: () -> Unit,
    initialStep: Int = 0,
) {
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    var step by rememberSaveable { mutableIntStateOf(initialStep.coerceIn(0, 1)) }
    var previous by remember { mutableIntStateOf(step) }

    fun goTo(next: Int) {
        previous = step
        step = next.coerceIn(0, 1)
    }

    Surface(Modifier.fillMaxSize(), color = scheme.surface) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 12.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (step > 0) {
                    IconButton(onClick = { haptics.play(Haptic.Tap); goTo(0) }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = scheme.onSurface)
                    }
                } else {
                    Spacer(Modifier.size(48.dp))
                }
                Spacer(Modifier.weight(1f))
                ChitthiStepDots(total = 2, current = step)
                Spacer(Modifier.weight(1f))
                if (step == 0) {
                    TextButton(onClick = { haptics.play(Haptic.Tap); if (state.isSmsApp) onFinish() else goTo(1) }) { Text("Skip") }
                } else {
                    Spacer(Modifier.size(48.dp))
                }
            }

            Box(Modifier.weight(1f).fillMaxWidth()) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState >= previous
                        val slide = motion.defaultSpatialSpec<IntOffset>()
                        if (forward) {
                            (slideInHorizontally(slide) { it / 3 } + fadeIn(motion.defaultEffectsSpec())) togetherWith
                                (slideOutHorizontally(slide) { -it / 4 } + fadeOut(motion.fastEffectsSpec()))
                        } else {
                            (slideInHorizontally(slide) { -it / 3 } + fadeIn(motion.defaultEffectsSpec())) togetherWith
                                (slideOutHorizontally(slide) { it / 4 } + fadeOut(motion.fastEffectsSpec()))
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                    label = "chitthi-onboarding",
                ) { page ->
                    if (page == 0) {
                        ChitthiIntroStep()
                    } else {
                        ChitthiSetupStep(
                            state = state,
                            onAskSmsApp = onAskSmsApp,
                            onAskPermissions = onAskPermissions,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            if (step == 0) {
                Button(
                    onClick = { haptics.play(Haptic.Tap); goTo(1) },
                    contentPadding = ButtonDefaults.contentPaddingFor(58.dp),
                    modifier = Modifier.fillMaxWidth().height(58.dp),
                ) { Text("Continue", style = MaterialTheme.typography.titleMediumEmphasized) }
            } else {
                val primaryLabel = when {
                    !state.isSmsApp -> "Set as default SMS app"
                    !state.hasPermissions -> "Allow contacts & alerts"
                    else -> "Open Chitthi"
                }
                Button(
                    onClick = {
                        when {
                            !state.isSmsApp -> { haptics.play(Haptic.Tap); onAskSmsApp() }
                            !state.hasPermissions -> { haptics.play(Haptic.Tap); onAskPermissions() }
                            else -> { haptics.play(Haptic.Success); onFinish() }
                        }
                    },
                    contentPadding = ButtonDefaults.contentPaddingFor(58.dp),
                    modifier = Modifier.fillMaxWidth().height(58.dp),
                ) { Text(primaryLabel, style = MaterialTheme.typography.titleMediumEmphasized) }
                if (state.isSmsApp && !state.hasPermissions) {
                    TextButton(
                        onClick = { haptics.play(Haptic.Tap); onFinish() },
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    ) { Text("Open Chitthi anyway") }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ChitthiStepDots(total: Int, current: Int) {
    val scheme = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(total) { i ->
            val width by animateDpAsState(if (i == current) 26.dp else 8.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "c-dot-w")
            val color by animateColorAsState(
                if (i <= current) scheme.primary else scheme.surfaceContainerHighest,
                MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "c-dot-c",
            )
            Box(Modifier.height(8.dp).width(width).clip(CircleShape).background(color))
        }
    }
}

@Composable
private fun ChitthiIntroStep() {
    val scheme = MaterialTheme.colorScheme
    var index by remember { mutableIntStateOf(0) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1500)
            progress.snapTo(0f)
            index += 1
            progress.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = 120f))
        }
    }
    val morph = remember(index) { Morph(shapes[index % shapes.size], shapes[(index + 1) % shapes.size]) }
    val spin by rememberInfiniteTransition(label = "spin").animateFloat(
        0f, 360f, infiniteRepeatable(tween(20_000, easing = LinearEasing), RepeatMode.Restart), label = "spin",
    )
    val path = remember { Path() }
    val matrix = remember { Matrix() }

    val scroll = rememberScrollState()
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(2.dp))
            Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val side = size.minDimension
                    path.rewind()
                    morph.toPath(progress.value, path)
                    matrix.reset()
                    matrix.scale(side, side)
                    path.transform(matrix)
                    rotate(spin, Offset(side / 2f, side / 2f)) { drawPath(path, scheme.primaryContainer) }
                }
                Icon(Icons.Rounded.Mail, null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(44.dp))
            }
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                PreviewChip(Icons.Rounded.Password, "OTPs · 1-tap copy")
                PreviewChip(Icons.Rounded.AccountBalance, "Banks & bills")
                PreviewChip(Icons.Rounded.MarkEmailRead, "Promos tucked away")
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Your SMS, sorted.",
                style = MaterialTheme.typography.headlineMediumEmphasized,
                textAlign = TextAlign.Center,
                color = scheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Codes and bank alerts up top, people in their own place, promos quiet — all on this phone.",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))

            val items = listOf(
                Triple(Icons.Rounded.Password, "Instant OTP actions", "Copy codes from notifications and auto-sweep expired OTPs."),
                Triple(Icons.Rounded.AutoAwesome, "On-device sorting", "Local rules + Gemini Nano keep important messages up top."),
                Triple(Icons.Rounded.Lock, "Zero cloud uploads", "Your texts never leave your phone — no tracking, no ads."),
            )
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                items.forEachIndexed { idx, (icon, title, detail) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(chitthiGroupShape(idx, items.size))
                            .background(scheme.surfaceContainerLow)
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(38.dp).clip(CircleShape).background(scheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(icon, null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(19.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                            Spacer(Modifier.height(2.dp))
                            Text(detail, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        if (scroll.canScrollForward) {
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(20.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, scheme.surface))),
            )
        }
    }
}

@Composable
private fun PreviewChip(icon: ImageVector, label: String) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .clip(CircleShape)
            .background(scheme.secondaryContainer)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = scheme.onSecondaryContainer)
    }
}

@Composable
private fun ChitthiSetupStep(
    state: ChitthiOnboardingState,
    onAskSmsApp: () -> Unit,
    onAskPermissions: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberHaptics()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(12.dp))
        Text(
            "Make Chitthi your SMS app",
            style = MaterialTheme.typography.headlineLargeEmphasized,
            textAlign = TextAlign.Center,
            color = scheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Android only lets your default SMS app read and sort messages. You can switch back anytime.",
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        AnimatedVisibility(state.declined, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Text(
                "Tap below and choose Chitthi in the system dialog to continue.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
        Spacer(Modifier.height(22.dp))

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            ChitthiCheckRow(
                icon = Icons.Rounded.Sms,
                title = "Default SMS app",
                detail = "Required to read, sort, and send your SMS messages.",
                badge = "Required",
                done = state.isSmsApp,
                actionLabel = "Set",
                shape = chitthiGroupShape(0, 2),
            ) { haptics.play(Haptic.Tap); onAskSmsApp() }

            ChitthiCheckRow(
                icon = Icons.Rounded.Contacts,
                title = "Contacts & notifications",
                detail = "Shows saved contact names and notifies you for people & OTPs.",
                badge = "Recommended",
                done = state.hasPermissions,
                actionLabel = "Allow",
                shape = chitthiGroupShape(1, 2),
            ) { haptics.play(Haptic.Tap); onAskPermissions() }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun ChitthiCheckRow(
    icon: ImageVector,
    title: String,
    detail: String,
    badge: String,
    done: Boolean,
    actionLabel: String,
    shape: RoundedCornerShape,
    onAction: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val iconBg by animateColorAsState(if (done) scheme.primary else scheme.surfaceContainerHighest, label = "c-bg")
    val iconTint by animateColorAsState(if (done) scheme.onPrimary else scheme.onSurfaceVariant, label = "c-tint")
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(scheme.surfaceContainerLow)
            .clickable(enabled = !done, onClick = onAction)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(iconBg), contentAlignment = Alignment.Center) {
            AnimatedContent(done, transitionSpec = { (scaleIn(initialScale = 0.7f) + fadeIn()) togetherWith fadeOut() }, label = "c-chk") { checked ->
                Icon(if (checked) Icons.Rounded.Check else icon, null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            if (!done) {
                Text(
                    badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (badge == "Required") scheme.primary else scheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Text(title, style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
            Spacer(Modifier.height(2.dp))
            Text(detail, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }
        if (!done) {
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(onClick = onAction, modifier = Modifier.heightIn(min = 38.dp)) { Text(actionLabel) }
        }
    }
}

private fun chitthiGroupShape(index: Int, count: Int): RoundedCornerShape = when {
    count <= 1 -> RoundedCornerShape(24.dp)
    index == 0 -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    index == count - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
    else -> RoundedCornerShape(6.dp)
}
