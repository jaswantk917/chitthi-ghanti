package io.github.jaswantk917.hub

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import io.github.jaswantk917.chitthi.R
import io.github.jaswantk917.chitthi.ui.theme.Palette as ChitthiPalette
import io.github.jaswantk917.chitthi.ui.theme.colorScheme
import io.github.jaswantk917.chitthi.ui.util.Haptic
import io.github.jaswantk917.chitthi.ui.util.rememberHaptics
import io.github.jaswantk917.ghanti.data.CallStyle
import io.github.jaswantk917.ghanti.ui.home.CallStyleStep
import io.github.jaswantk917.sheet.CardPosition
import io.github.jaswantk917.sheet.DarkMode
import io.github.jaswantk917.sheet.PaletteOption
import io.github.jaswantk917.sheet.PaletteSwatchStrip
import io.github.jaswantk917.sheet.SettingsCard
import io.github.jaswantk917.sheet.SettingsGroup
import io.github.jaswantk917.sheet.ThemeModeStrip
import io.github.jaswantk917.sheet.cardPosition
import io.github.jaswantk917.sheet.cardShape
import io.github.jaswantk917.sheet.isDark
import kotlinx.coroutines.delay

private val hubShapes = listOf(
    MaterialShapes.Cookie12Sided,
    MaterialShapes.SoftBurst,
    MaterialShapes.Flower,
    MaterialShapes.Cookie6Sided,
)

private val hubChitthiColors = listOf(Color(0xFF3DB8FF), Color(0xFF1982F5))
private val hubGhantiColors = listOf(Color(0xFF3AE380), Color(0xFF14BA5C))

data class HubOnboardingState(
    val isPhoneApp: Boolean = false,
    val isSmsApp: Boolean = false,
    val hasPermissions: Boolean = false,
    val screensCalls: Boolean = false,
    val readsNotifications: Boolean = false,
    val callStyle: CallStyle = CallStyle.Photo,
    val darkMode: DarkMode = DarkMode.SYSTEM,
    val palette: ChitthiPalette = ChitthiPalette.Chitthi,
)

/**
 * Unified 3-step Material 3 Expressive onboarding launched from Play Store's "Open" button
 * ([HubActivity]) whenever Tring has not been onboarded yet:
 *
 * 1. Meet Tring (Ghanti + Chitthi) & live Look picker applied to both apps at once.
 * 2. Live Ghanti call-screen style chooser.
 * 3. Permissions & default-app setup for both Ghanti and Chitthi in one calm segmented checklist.
 */
@Composable
internal fun TringHubOnboarding(
    state: HubOnboardingState,
    onSelectDarkMode: (DarkMode) -> Unit,
    onSelectPalette: (ChitthiPalette) -> Unit,
    onSelectCallStyle: (CallStyle) -> Unit,
    onAskPhoneApp: () -> Unit,
    onAskSmsApp: () -> Unit,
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

    val essentialsReady = state.isPhoneApp && state.isSmsApp && state.hasPermissions
    val anyRoleReady = state.isPhoneApp || state.isSmsApp

    Surface(Modifier.fillMaxSize(), color = scheme.surface) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 12.dp),
        ) {
            // Top bar: back on steps 1–2, expressive pill dots, skip on intro steps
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
                HubStepDots(total = 3, current = step)
                Spacer(Modifier.weight(1f))
                if (step < 2) {
                    TextButton(
                        onClick = {
                            haptics.play(Haptic.Tap)
                            if (essentialsReady) onFinish() else goTo(2)
                        },
                    ) { Text("Skip") }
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
                    label = "hub-onboarding",
                ) { page ->
                    when (page) {
                        0 -> HubLookIntroStep(
                            darkMode = state.darkMode,
                            palette = state.palette,
                            onSelectDarkMode = onSelectDarkMode,
                            onSelectPalette = onSelectPalette,
                        )
                        1 -> CallStyleStep(
                            selected = state.callStyle,
                            onSelect = {
                                haptics.play(Haptic.Tap)
                                onSelectCallStyle(it)
                            },
                        )
                        else -> HubSetupStep(
                            state = state,
                            onAskPhoneApp = onAskPhoneApp,
                            onAskSmsApp = onAskSmsApp,
                            onAskPermissions = onAskPermissions,
                            onAskScreening = onAskScreening,
                            onAllowNotifications = onAllowNotifications,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            when (step) {
                0, 1 -> {
                    Button(
                        onClick = { haptics.play(Haptic.Tap); goTo(step + 1) },
                        contentPadding = ButtonDefaults.contentPaddingFor(58.dp),
                        modifier = Modifier.fillMaxWidth().height(58.dp),
                    ) { Text("Continue", style = MaterialTheme.typography.titleMediumEmphasized) }
                }
                else -> {
                    val primaryLabel = when {
                        !state.isPhoneApp -> "Set Ghanti as phone app"
                        !state.isSmsApp -> "Set Chitthi as SMS app"
                        !state.hasPermissions -> "Allow contacts & alerts"
                        else -> "Start using Tring"
                    }
                    Button(
                        onClick = {
                            when {
                                !state.isPhoneApp -> { haptics.play(Haptic.Tap); onAskPhoneApp() }
                                !state.isSmsApp -> { haptics.play(Haptic.Tap); onAskSmsApp() }
                                !state.hasPermissions -> { haptics.play(Haptic.Tap); onAskPermissions() }
                                else -> { haptics.play(Haptic.Success); onFinish() }
                            }
                        },
                        contentPadding = ButtonDefaults.contentPaddingFor(58.dp),
                        modifier = Modifier.fillMaxWidth().height(58.dp),
                    ) { Text(primaryLabel, style = MaterialTheme.typography.titleMediumEmphasized) }

                    if (!essentialsReady) {
                        TextButton(
                            onClick = { haptics.play(Haptic.Tap); onFinish() },
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        ) { Text(if (anyRoleReady) "Finish setup" else "Skip for now") }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun HubStepDots(total: Int, current: Int) {
    val scheme = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(total) { i ->
            val width by animateDpAsState(if (i == current) 26.dp else 8.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "h-dot-w")
            val color by animateColorAsState(
                if (i <= current) scheme.primary else scheme.surfaceContainerHighest,
                MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "h-dot-c",
            )
            Box(Modifier.height(8.dp).width(width).clip(CircleShape).background(color))
        }
    }
}

@Composable
private fun HubLookIntroStep(
    darkMode: DarkMode,
    palette: ChitthiPalette,
    onSelectDarkMode: (DarkMode) -> Unit,
    onSelectPalette: (ChitthiPalette) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val effectiveDark = darkMode.isDark()
    val palettes = remember(context, effectiveDark) {
        ChitthiPalette.entries
            .filter { it != ChitthiPalette.Wallpaper || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S }
            .map { p ->
                val label = if (p == ChitthiPalette.Chitthi) "Tring" else p.displayName
                PaletteOption(p, label, p.colorScheme(context, effectiveDark))
            }
    }

    var shapeIdx by remember { mutableIntStateOf(0) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1700)
            progress.snapTo(0f)
            shapeIdx += 1
            progress.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 120f))
        }
    }
    val morph = remember(shapeIdx) { Morph(hubShapes[shapeIdx % hubShapes.size], hubShapes[(shapeIdx + 1) % hubShapes.size]) }
    val haloColor = scheme.primaryContainer

    val scroll = rememberScrollState()
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(8.dp))
            // Paired Ghanti + Chitthi icons nestled inside a gently morphing Expressive shape halo
            Box(Modifier.size(136.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val path = Path()
                            val matrix = Matrix()
                            onDrawBehind {
                                path.rewind()
                                morph.toPath(progress.value.coerceIn(0f, 1f), path)
                                matrix.reset()
                                matrix.scale(size.width, size.height)
                                path.transform(matrix)
                                drawPath(path, color = haloColor)
                            }
                        },
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.linearGradient(hubGhantiColors)),
                    ) {
                        Image(
                            painterResource(R.drawable.ghanti_launcher_foreground),
                            "Ghanti",
                            Modifier.fillMaxSize().graphicsLayer { scaleX = 1.5f; scaleY = 1.5f },
                        )
                    }
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.linearGradient(hubChitthiColors)),
                    ) {
                        Image(
                            painterResource(R.drawable.ic_launcher_foreground),
                            "Chitthi",
                            Modifier.fillMaxSize().graphicsLayer { scaleX = 1.5f; scaleY = 1.5f },
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                "Two apps, one calm phone",
                style = MaterialTheme.typography.headlineMediumEmphasized,
                textAlign = TextAlign.Center,
                color = scheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Ghanti handles calls and deliveries. Chitthi sorts your messages. Both get their own icon on your home screen.",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))

            // Live Look picker applied to both Ghanti and Chitthi right from second 1
            SettingsCard(position = CardPosition.SINGLE, containerColor = scheme.surfaceContainer) {
                ThemeModeStrip(
                    selected = darkMode,
                    onSelect = onSelectDarkMode,
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
                )
                PaletteSwatchStrip(
                    options = palettes,
                    selected = palette,
                    onSelect = onSelectPalette,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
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
private fun HubSetupStep(
    state: HubOnboardingState,
    onAskPhoneApp: () -> Unit,
    onAskSmsApp: () -> Unit,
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
                "Set up Ghanti, Chitthi, or both. You can skip anything you don't need right now.",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(14.dp))

            SettingsGroup {
                HubChecklistRow(
                    icon = Icons.Rounded.Call,
                    title = "Ghanti · Default phone app",
                    detail = "Answer calls, call history & photo call screens",
                    done = state.isPhoneApp,
                    actionLabel = "Set",
                    shape = cardShape(cardPosition(0, 5)),
                ) { haptics.play(Haptic.Tap); onAskPhoneApp() }

                HubChecklistRow(
                    icon = Icons.Rounded.Sms,
                    title = "Chitthi · Default SMS app",
                    detail = "Auto-sorts codes, banks, people & promos",
                    done = state.isSmsApp,
                    actionLabel = "Set",
                    shape = cardShape(cardPosition(1, 5)),
                ) { haptics.play(Haptic.Tap); onAskSmsApp() }

                HubChecklistRow(
                    icon = Icons.Rounded.Contacts,
                    title = "Contacts, phone & alerts",
                    detail = "Names, photos, call log & message notifications",
                    done = state.hasPermissions,
                    actionLabel = "Allow",
                    shape = cardShape(cardPosition(2, 5)),
                ) { haptics.play(Haptic.Tap); onAskPermissions() }

                HubChecklistRow(
                    icon = Icons.Rounded.Shield,
                    title = "Smart call screening",
                    detail = "Optional · Silences spam and unknown callers",
                    done = state.screensCalls,
                    actionLabel = "Enable",
                    shape = cardShape(cardPosition(3, 5)),
                ) { haptics.play(Haptic.Tap); onAskScreening() }

                HubChecklistRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Delivery & ride alerts",
                    detail = "Optional · Swiggy, Zomato & Uber ring through",
                    done = state.readsNotifications,
                    actionLabel = "Enable",
                    shape = cardShape(cardPosition(4, 5)),
                ) { haptics.play(Haptic.Tap); onAllowNotifications() }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                "100% on-device · No ads · Open source",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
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
private fun HubChecklistRow(
    icon: ImageVector,
    title: String,
    detail: String,
    done: Boolean,
    actionLabel: String,
    shape: Shape,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val badgeBg by animateColorAsState(
        if (done) scheme.primary else scheme.surfaceContainerHighest,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "hubBadgeBg",
    )
    val badgeInk by animateColorAsState(
        if (done) scheme.onPrimary else scheme.onSurfaceVariant,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "hubBadgeInk",
    )
    Surface(
        color = scheme.surfaceContainer,
        shape = shape,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(enabled = !done, interactionSource = interaction, indication = null, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (done) Icons.Rounded.Check else icon, null, tint = badgeInk, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(if (done) scheme.primaryContainer else scheme.secondaryContainer)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    if (done) "Done" else actionLabel,
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = if (done) scheme.onPrimaryContainer else scheme.onSecondaryContainer,
                )
            }
        }
    }
}
