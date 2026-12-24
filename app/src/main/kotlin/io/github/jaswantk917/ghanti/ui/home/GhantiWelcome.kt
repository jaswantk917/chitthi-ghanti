package io.github.jaswantk917.ghanti.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCameraFront
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.material3.toShape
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import io.github.jaswantk917.ghanti.data.CallStyle
import io.github.jaswantk917.ghanti.ui.util.Haptic
import io.github.jaswantk917.ghanti.ui.util.pressScale
import io.github.jaswantk917.ghanti.ui.util.rememberHaptics
import kotlinx.coroutines.delay

private val welcomeShapes = listOf(
    MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny,
    MaterialShapes.Flower, MaterialShapes.SoftBurst, MaterialShapes.Cookie6Sided,
)

data class GhantiOnboardingState(
    val isPhoneApp: Boolean = false,
    val hasPermissions: Boolean = false,
    val screensCalls: Boolean = false,
    val readsNotifications: Boolean = false,
    val callStyle: CallStyle = CallStyle.Photo,
    val declined: Boolean = false,
)

@Composable
fun GhantiWelcome(
    state: GhantiOnboardingState,
    onSelectStyle: (CallStyle) -> Unit,
    onAskPhoneApp: () -> Unit,
    onAskPermissions: () -> Unit,
    onAskScreening: () -> Unit,
    onAllowNotifications: () -> Unit,
    onFinish: () -> Unit,
    initialStep: Int = 0,
) {
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    var step by rememberSaveable { mutableIntStateOf(initialStep.coerceIn(0, 2)) }
    var previous by remember { mutableIntStateOf(step) }

    fun goTo(next: Int) {
        previous = step
        step = next.coerceIn(0, 2)
    }

    Surface(Modifier.fillMaxSize(), color = scheme.surface) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 12.dp),
        ) {
            // Top bar: back on steps 1–2, expressive progress dots, skip on intro steps
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (step > 0) {
                    IconButton(onClick = { haptics.play(Haptic.Tap); goTo(step - 1) }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = scheme.onSurface)
                    }
                } else {
                    Spacer(Modifier.size(48.dp))
                }
                Spacer(Modifier.weight(1f))
                StepIndicator(total = 3, current = step)
                Spacer(Modifier.weight(1f))
                if (step < 2) {
                    TextButton(onClick = {
                        haptics.play(Haptic.Tap)
                        if (state.isPhoneApp && state.hasPermissions) onFinish() else goTo(2)
                    }) {
                        Text("Skip")
                    }
                } else {
                    Spacer(Modifier.size(48.dp))
                }
            }

            // Middle content scrolls cleanly on compact screens while primary CTA stays pinned below
            Box(Modifier.weight(1f).fillMaxWidth()) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState >= previous
                        val slide = motion.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
                        if (forward) {
                            (slideInHorizontally(slide) { it / 3 } + fadeIn(motion.defaultEffectsSpec())) togetherWith
                                (slideOutHorizontally(slide) { -it / 4 } + fadeOut(motion.fastEffectsSpec()))
                        } else {
                            (slideInHorizontally(slide) { -it / 3 } + fadeIn(motion.defaultEffectsSpec())) togetherWith
                                (slideOutHorizontally(slide) { it / 4 } + fadeOut(motion.fastEffectsSpec()))
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                    label = "ghanti-onboarding",
                ) { page ->
                    when (page) {
                        0 -> GhantiIntroStep()
                        1 -> CallStyleStep(selected = state.callStyle, onSelect = {
                            haptics.play(Haptic.Tap)
                            onSelectStyle(it)
                        })
                        else -> GhantiSetupStep(
                            state = state,
                            onAskPhoneApp = onAskPhoneApp,
                            onAskPermissions = onAskPermissions,
                            onAskScreening = onAskScreening,
                            onAllowNotifications = onAllowNotifications,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Pinned bottom CTA — always visible without scrolling
            when (step) {
                0 -> {
                    Button(
                        onClick = { haptics.play(Haptic.Tap); goTo(1) },
                        contentPadding = ButtonDefaults.contentPaddingFor(58.dp),
                        modifier = Modifier.fillMaxWidth().height(58.dp),
                    ) { Text("Continue", style = MaterialTheme.typography.titleMediumEmphasized) }
                }
                1 -> {
                    Button(
                        onClick = { haptics.play(Haptic.Tap); goTo(2) },
                        contentPadding = ButtonDefaults.contentPaddingFor(58.dp),
                        modifier = Modifier.fillMaxWidth().height(58.dp),
                    ) { Text("Continue", style = MaterialTheme.typography.titleMediumEmphasized) }
                }
                else -> {
                    val primaryLabel = when {
                        !state.isPhoneApp -> "Set as default phone app"
                        !state.hasPermissions -> "Allow phone & contacts"
                        else -> "Start using Ghanti"
                    }
                    Button(
                        onClick = {
                            when {
                                !state.isPhoneApp -> { haptics.play(Haptic.Tap); onAskPhoneApp() }
                                !state.hasPermissions -> { haptics.play(Haptic.Tap); onAskPermissions() }
                                else -> { haptics.play(Haptic.Success); onFinish() }
                            }
                        },
                        contentPadding = ButtonDefaults.contentPaddingFor(58.dp),
                        modifier = Modifier.fillMaxWidth().height(58.dp),
                    ) { Text(primaryLabel, style = MaterialTheme.typography.titleMediumEmphasized) }
                    if (state.isPhoneApp && !state.hasPermissions) {
                        TextButton(
                            onClick = { haptics.play(Haptic.Tap); onFinish() },
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        ) { Text("Continue to Ghanti") }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun StepIndicator(total: Int, current: Int) {
    val scheme = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(total) { i ->
            val width by animateDpAsState(if (i == current) 26.dp else 8.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "dot-w")
            val color by animateColorAsState(
                if (i <= current) scheme.primary else scheme.surfaceContainerHighest,
                MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "dot-c",
            )
            Box(Modifier.height(8.dp).width(width).clip(CircleShape).background(color))
        }
    }
}

@Composable
private fun GhantiIntroStep() {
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
    val morph = remember(index) { Morph(welcomeShapes[index % welcomeShapes.size], welcomeShapes[(index + 1) % welcomeShapes.size]) }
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
            Box(Modifier.size(108.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val side = size.minDimension
                    path.rewind()
                    morph.toPath(progress.value, path)
                    matrix.reset()
                    matrix.scale(side, side)
                    path.transform(matrix)
                    rotate(spin, Offset(side / 2f, side / 2f)) { drawPath(path, scheme.primaryContainer) }
                }
                Icon(Icons.Rounded.Call, null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(46.dp))
            }
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(scheme.tertiaryContainer)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.DeliveryDining, null, tint = scheme.onTertiaryContainer, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text("Swiggy delivery", style = MaterialTheme.typography.labelMedium, color = scheme.onTertiaryContainer, maxLines = 1)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Calls that know who's calling",
                style = MaterialTheme.typography.headlineMediumEmphasized,
                textAlign = TextAlign.Center,
                color = scheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "A calmer phone app built for India — smart caller context, photo call screens, and total privacy.",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))

            FeatureGroup(
                items = listOf(
                    FeatureItem(
                        Icons.Rounded.DeliveryDining,
                        "Deliveries & rides ring through",
                        "Strangers stay quiet while expected Swiggy, Blinkit, Zomato or Uber calls ring.",
                    ),
                    FeatureItem(
                        Icons.Rounded.PhotoCameraFront,
                        "Full-bleed photo calls",
                        "Contacts fill your call screen in their own colours, with per-contact ignore schedules.",
                    ),
                    FeatureItem(
                        Icons.Rounded.Lock,
                        "100% on this phone",
                        "No servers, no contact uploads, no ads. Everything runs locally on your device.",
                    ),
                ),
            )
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
internal fun CallStyleStep(selected: CallStyle, onSelect: (CallStyle) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(12.dp))
        Text(
            "Choose your call screen",
            style = MaterialTheme.typography.headlineLargeEmphasized,
            textAlign = TextAlign.Center,
            color = scheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Pick the look you love. You can switch anytime in Settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StylePreviewCard(
                title = "Photo",
                subtitle = "Full-bleed art & live aura",
                selected = selected == CallStyle.Photo,
                isPhoto = true,
                onClick = { onSelect(CallStyle.Photo) },
                modifier = Modifier.weight(1f),
            )
            StylePreviewCard(
                title = "Classic",
                subtitle = "Clean centered avatar",
                selected = selected == CallStyle.Classic,
                isPhoto = false,
                onClick = { onSelect(CallStyle.Classic) },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun StylePreviewCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    isPhoto: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val border by animateColorAsState(
        if (selected) scheme.primary else scheme.outlineVariant.copy(alpha = 0.6f),
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "style-border",
    )
    val bg by animateColorAsState(
        if (selected) scheme.primaryContainer.copy(alpha = 0.36f) else scheme.surfaceContainerLow,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "style-bg",
    )
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier
            .pressScale(interaction, 0.96f)
            .clip(shape)
            .background(bg)
            .border(if (selected) 2.dp else 1.dp, border, shape)
            .clickable(interactionSource = interaction, indication = null, role = Role.RadioButton, onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Miniature phone mockup
        Box(
            Modifier
                .fillMaxWidth()
                .height(188.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(if (isPhoto) scheme.primaryContainer else scheme.surfaceContainerHighest),
        ) {
            if (isPhoto) {
                // Photo mockup: warm gradient backdrop + subtle sonar ring + left-aligned name + round end button
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            0f to scheme.primary.copy(alpha = 0.28f),
                            0.55f to scheme.primaryContainer,
                            1f to scheme.surfaceContainerHigh,
                        ),
                    ),
                )
                Canvas(Modifier.fillMaxSize()) {
                    val c = Offset(size.width * 0.5f, size.height * 0.30f)
                    drawCircle(scheme.primary.copy(alpha = 0.35f), radius = size.width * 0.30f, center = c, style = Stroke(2.dp.toPx()))
                    drawCircle(scheme.primary.copy(alpha = 0.16f), radius = size.width * 0.44f, center = c, style = Stroke(1.5.dp.toPx()))
                }
                Icon(
                    Icons.Rounded.Person,
                    null,
                    tint = scheme.onPrimaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 24.dp).size(48.dp),
                )
                Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                    Box(Modifier.width(74.dp).height(11.dp).clip(CircleShape).background(scheme.onSurface.copy(alpha = 0.85f)))
                    Spacer(Modifier.height(5.dp))
                    Box(Modifier.width(46.dp).height(6.dp).clip(CircleShape).background(scheme.onSurfaceVariant.copy(alpha = 0.5f)))
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            repeat(3) { Box(Modifier.size(16.dp).clip(CircleShape).background(scheme.surfaceContainerLow)) }
                        }
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.size(34.dp).clip(CircleShape).background(Color(0xFFD93025)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.CallEnd, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            } else {
                // Classic mockup: centered expressive cookie avatar + centered name + centered controls
                Column(
                    Modifier.fillMaxSize().padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier.size(58.dp).clip(MaterialShapes.Cookie9Sided.toShape()).background(scheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Person, null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(28.dp))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.width(68.dp).height(10.dp).clip(CircleShape).background(scheme.onSurface.copy(alpha = 0.82f)))
                        Spacer(Modifier.height(5.dp))
                        Box(Modifier.width(42.dp).height(6.dp).clip(CircleShape).background(scheme.onSurfaceVariant.copy(alpha = 0.5f)))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(3) { Box(Modifier.size(18.dp).clip(CircleShape).background(scheme.surfaceContainerLow)) }
                    }
                    Box(Modifier.width(56.dp).height(24.dp).clip(CircleShape).background(Color(0xFFD93025)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.CallEnd, null, tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
            }
            if (selected) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(scheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Check, "Selected", tint = scheme.onPrimary, modifier = Modifier.size(15.dp))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleMediumEmphasized, color = scheme.onSurface)
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun GhantiSetupStep(
    state: GhantiOnboardingState,
    onAskPhoneApp: () -> Unit,
    onAskPermissions: () -> Unit,
    onAskScreening: () -> Unit,
    onAllowNotifications: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberHaptics()

    val scroll = rememberScrollState()
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(4.dp))
            Text(
                "Quick setup",
                style = MaterialTheme.typography.headlineMediumEmphasized,
                textAlign = TextAlign.Center,
                color = scheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Grant the essentials so Ghanti can handle calls. Everything stays on your phone.",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            AnimatedVisibility(state.declined, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Text(
                    "Choose Ghanti as your phone app to continue — you can switch back anytime in Android Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            Spacer(Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                ChecklistRow(
                    icon = Icons.Rounded.Call,
                    title = "Default phone app",
                    detail = "Required to answer calls and show call history.",
                    badge = "Required",
                    done = state.isPhoneApp,
                    actionLabel = "Set",
                    shape = groupedShape(0, 4),
                ) { haptics.play(Haptic.Tap); onAskPhoneApp() }

                ChecklistRow(
                    icon = Icons.Rounded.Contacts,
                    title = "Phone & contacts",
                    detail = "Shows contact names, photos, and missed call alerts.",
                    badge = "Required",
                    done = state.hasPermissions,
                    actionLabel = "Allow",
                    shape = groupedShape(1, 4),
                ) { haptics.play(Haptic.Tap); onAskPermissions() }

                ChecklistRow(
                    icon = Icons.Rounded.Shield,
                    title = "Smart call screening",
                    detail = "Silences spam and unknown numbers automatically.",
                    badge = "Recommended",
                    done = state.screensCalls,
                    actionLabel = "Enable",
                    shape = groupedShape(2, 4),
                ) { haptics.play(Haptic.Tap); onAskScreening() }

                ChecklistRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Delivery & ride detection",
                    detail = "Reads order notifications locally so delivery calls ring through.",
                    badge = "Optional",
                    done = state.readsNotifications,
                    actionLabel = "Enable",
                    shape = groupedShape(3, 4),
                ) { haptics.play(Haptic.Tap); onAllowNotifications() }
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

private data class FeatureItem(val icon: ImageVector, val title: String, val detail: String)

@Composable
private fun FeatureGroup(items: List<FeatureItem>) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        items.forEachIndexed { index, item ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(groupedShape(index, items.size))
                    .background(scheme.surfaceContainerLow)
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(42.dp).clip(CircleShape).background(scheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(item.icon, null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(21.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.title, style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                    Spacer(Modifier.height(2.dp))
                    Text(item.detail, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ChecklistRow(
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
    val iconBg by animateColorAsState(
        if (done) scheme.primary else scheme.surfaceContainerHighest,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "check-bg",
    )
    val iconTint by animateColorAsState(
        if (done) scheme.onPrimary else scheme.onSurfaceVariant,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "check-tint",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(scheme.surfaceContainerLow)
            .clickable(enabled = !done, onClick = onAction)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(38.dp).clip(CircleShape).background(iconBg),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                done,
                transitionSpec = { (scaleIn(initialScale = 0.7f) + fadeIn()) togetherWith fadeOut() },
                label = "check-icon",
            ) { checked ->
                Icon(if (checked) Icons.Rounded.Check else icon, null, tint = iconTint, modifier = Modifier.size(19.dp))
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
            FilledTonalButton(onClick = onAction, modifier = Modifier.heightIn(min = 38.dp)) {
                Text(actionLabel)
            }
        }
    }
}

private fun groupedShape(index: Int, count: Int): RoundedCornerShape = when {
    count <= 1 -> RoundedCornerShape(24.dp)
    index == 0 -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    index == count - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
    else -> RoundedCornerShape(6.dp)
}
