package io.github.jaswantk917.ghanti.ui.home

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.LocalTaxi
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Portrait
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import io.github.jaswantk917.chitthi.BuildConfig
import io.github.jaswantk917.ghanti.data.AutoRecord
import io.github.jaswantk917.ghanti.data.CallStyle
import io.github.jaswantk917.ghanti.data.Prefs
import io.github.jaswantk917.ghanti.data.Settings
import io.github.jaswantk917.ghanti.incall.Recorder
import io.github.jaswantk917.ghanti.signals.DeliveryRules
import io.github.jaswantk917.ghanti.signals.Signal
import io.github.jaswantk917.ghanti.signals.StrangersRing
import io.github.jaswantk917.ghanti.signals.Strength
import io.github.jaswantk917.ghanti.ui.components.SpringSegments
import io.github.jaswantk917.ghanti.ui.theme.Palette
import io.github.jaswantk917.ghanti.ui.theme.colorScheme
import io.github.jaswantk917.ghanti.ui.util.Haptic
import io.github.jaswantk917.ghanti.ui.util.clockTime
import io.github.jaswantk917.ghanti.ui.util.rememberHaptics
import io.github.jaswantk917.block.BlockedScreen
import io.github.jaswantk917.sheet.AppFont
import io.github.jaswantk917.sheet.CardPosition
import io.github.jaswantk917.sheet.DarkMode
import io.github.jaswantk917.sheet.NestedDepthPushHost
import io.github.jaswantk917.sheet.PaletteOption
import io.github.jaswantk917.sheet.PaletteSwatchStrip
import io.github.jaswantk917.sheet.SecondaryPageTopBar
import io.github.jaswantk917.sheet.SettingsActionRow
import io.github.jaswantk917.sheet.SettingsCard
import io.github.jaswantk917.sheet.SettingsChoiceRow
import io.github.jaswantk917.sheet.SettingsGroup
import io.github.jaswantk917.sheet.SettingsSectionLabel
import io.github.jaswantk917.sheet.SettingsSwitchRow
import io.github.jaswantk917.sheet.SheetColumn
import io.github.jaswantk917.sheet.SuiteFooter
import io.github.jaswantk917.sheet.ThemeModeStrip
import io.github.jaswantk917.sheet.cardPosition
import io.github.jaswantk917.sheet.isDark
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter

private const val REPO_URL = "https://github.com/jaswantk917/chitthi-ghanti"

/**
 * Ghanti Settings secondary page following the suite-standard M3 Expressive grammar (Samay v0.2.5,
 * Tring, Tring++): pinned [SecondaryPageTopBar], segmented `24 dp / 4 dp` card stacks, visual-first
 * Look hero card, inline-expanding choice pills, and a ColorOS-smooth Level-2 [NestedDepthPushHost]
 * into [BlockedScreen] with 1:1 Predictive Back.
 */
@Composable
fun SettingsSheet(
    settings: Settings,
    setup: Setup,
    onChange: ((Settings) -> Settings) -> Unit,
    onMakeDefault: () -> Unit,
    onAllowNotifications: () -> Unit,
    onOpenBlocked: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    highlightKey: String? = null,
    hasRecorder: Boolean = LocalContext.current.let { remember { Recorder.installed(it) } },
) {
    var expandedKey by remember { mutableStateOf<String?>(null) }
    var showBlocked by remember { mutableStateOf(false) }
    fun toggle(key: String) {
        expandedKey = if (expandedKey == key) null else key
    }

    NestedDepthPushHost(
        visible = showBlocked,
        onDismissRequest = { showBlocked = false },
        blurEnabled = settings.blur,
        parentContent = { parentModifier ->
            Column(
                modifier = parentModifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                SecondaryPageTopBar(
                    title = "Settings",
                    onNavigateUp = onDismiss,
                )
                SheetColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp)) {
                    LookSection(
                        settings = settings,
                        expanded = expandedKey == "font",
                        onToggleFont = { toggle("font") },
                        onChange = onChange,
                    )
                    CallsSection(
                        settings = settings,
                        setup = setup,
                        hasRecorder = hasRecorder,
                        expandedKey = expandedKey,
                        highlightKey = highlightKey,
                        onToggleExpand = ::toggle,
                        onMakeDefault = onMakeDefault,
                        onChange = onChange,
                    )
                    ScreeningSection(
                        settings = settings,
                        setup = setup,
                        onAllowNotifications = onAllowNotifications,
                        onChange = onChange,
                    )
                    MoreSection(onOpenBlocked = onOpenBlocked ?: { showBlocked = true })
                    SuiteFooter("Tring ${BuildConfig.VERSION_NAME} · On-device · Open source")
                }
            }
        },
        childContent = {
            BlockedScreen(onBack = { showBlocked = false })
        },
    )
}

@Composable
private fun LookSection(
    settings: Settings,
    expanded: Boolean,
    onToggleFont: () -> Unit,
    onChange: ((Settings) -> Settings) -> Unit,
) {
    val context = LocalContext.current
    val showPureBlack = settings.darkMode != DarkMode.LIGHT
    val effectiveDark = settings.darkMode.isDark()
    val palettes = remember(context, effectiveDark) {
        Palette.entries
            .filter { it != Palette.Wallpaper || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S }
            .map { PaletteOption(it, it.displayName, it.colorScheme(context, effectiveDark)) }
    }

    SettingsSectionLabel("Look")
    SettingsGroup {
        SettingsCard(position = CardPosition.TOP) {
            ThemeModeStrip(
                selected = settings.darkMode,
                onSelect = { mode -> onChange { it.copy(darkMode = mode) } },
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
            )
            PaletteSwatchStrip(
                options = palettes,
                selected = settings.palette,
                onSelect = { p -> onChange { it.copy(palette = p) } },
            )
        }

        if (showPureBlack) {
            SettingsSwitchRow(
                icon = Icons.Rounded.DarkMode,
                title = "Pure black",
                checked = settings.amoled,
                position = CardPosition.MIDDLE,
                onChange = { on -> onChange { it.copy(amoled = on) } },
            )
        }

        SettingsChoiceRow(
            icon = Icons.Rounded.TextFields,
            title = "Font",
            options = AppFont.entries,
            selected = settings.font,
            valueLabel = { it.label },
            optionLabel = { it.label },
            expanded = expanded,
            position = CardPosition.MIDDLE,
            onToggleExpand = onToggleFont,
            onSelect = { font ->
                onChange { it.copy(font = font) }
                onToggleFont()
            },
        )

        SettingsSwitchRow(
            icon = Icons.Rounded.BlurOn,
            title = "Edge blur",
            checked = settings.blur,
            position = CardPosition.BOTTOM,
            onChange = { on -> onChange { it.copy(blur = on) } },
        )
    }
}

@Composable
private fun CallsSection(
    settings: Settings,
    setup: Setup,
    hasRecorder: Boolean,
    expandedKey: String?,
    highlightKey: String?,
    onToggleExpand: (String) -> Unit,
    onMakeDefault: () -> Unit,
    onChange: ((Settings) -> Settings) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val needsPhone = !setup.isPhoneApp
    val needsScreeningRole = setup.isPhoneApp && !setup.screensCalls
    val prefix = (if (needsPhone) 1 else 0) + (if (needsScreeningRole) 1 else 0)
    val total = prefix + 4 + (if (hasRecorder) 1 else 0)
    val phonePos = cardPosition(0, total)
    val screeningPos = cardPosition(if (needsPhone) 1 else 0, total)
    val callStylePos = cardPosition(prefix, total)
    val buzzPos = cardPosition(prefix + 1, total)
    val deliveriesPos = cardPosition(prefix + 2, total)
    val waPos = cardPosition(prefix + 3, total)
    val recordPos = cardPosition(prefix + 4, total)

    var highlightWhatsApp by remember(highlightKey) { mutableStateOf(false) }
    val whatsAppRequester = remember { BringIntoViewRequester() }
    LaunchedEffect(highlightKey) {
        if (highlightKey == "whatsapp") {
            delay(220L)
            whatsAppRequester.bringIntoView()
            highlightWhatsApp = true
            delay(1_250L)
            highlightWhatsApp = false
        }
    }

    SettingsSectionLabel("Calls")
    SettingsGroup {
        if (needsPhone) {
            SettingsActionRow(
                icon = Icons.Rounded.Call,
                title = "Default phone app",
                subtitle = "Not handling calls",
                trailingText = "Switch",
                position = phonePos,
                containerColor = scheme.tertiaryContainer,
                badgeColor = scheme.tertiary,
                badgeIconColor = scheme.onTertiary,
                onClick = onMakeDefault,
            )
        }

        if (needsScreeningRole) {
            SettingsActionRow(
                icon = Icons.Rounded.NotificationsOff,
                title = "Caller ID & spam",
                subtitle = "Needed to filter calls",
                trailingText = "Allow",
                position = screeningPos,
                containerColor = scheme.tertiaryContainer,
                badgeColor = scheme.tertiary,
                badgeIconColor = scheme.onTertiary,
                onClick = onMakeDefault,
            )
        }

        SettingsChoiceRow(
            icon = Icons.Rounded.Portrait,
            title = "Call screen",
            selected = settings.callStyle,
            options = CallStyle.entries,
            valueLabel = { if (it == CallStyle.Photo) "Photo" else "Classic" },
            expanded = expandedKey == "callStyle",
            position = callStylePos,
            onToggleExpand = { onToggleExpand("callStyle") },
            onSelect = { style ->
                onChange { it.copy(callStyle = style) }
                onToggleExpand("callStyle")
            },
        )

        SettingsSwitchRow(
            icon = Icons.Rounded.Vibration,
            title = "Vibrate on connect",
            checked = settings.callBuzz,
            position = buzzPos,
            onChange = { on -> onChange { it.copy(callBuzz = on) } },
        )

        SettingsSwitchRow(
            icon = Icons.Rounded.DeliveryDining,
            title = "Hide old deliveries",
            subtitle = "After 2 hours",
            checked = settings.hideOldDeliveries,
            position = deliveriesPos,
            onChange = { on -> onChange { it.copy(hideOldDeliveries = on) } },
        )

        val waHighlightBg = scheme.primaryContainer.copy(alpha = 0.36f).compositeOver(scheme.surfaceContainerHigh)
        val waBg by animateColorAsState(
            targetValue = if (highlightWhatsApp) waHighlightBg else scheme.surfaceContainerHigh,
            animationSpec = tween(durationMillis = if (highlightWhatsApp) 280 else 420),
            label = "waHighlightBg",
        )
        val waBorder by animateColorAsState(
            targetValue = if (highlightWhatsApp) scheme.primary else Color.Transparent,
            animationSpec = tween(durationMillis = if (highlightWhatsApp) 280 else 420),
            label = "waHighlightBorder",
        )
        SettingsSwitchRow(
            icon = Icons.Rounded.Forum,
            title = "WhatsApp mode",
            subtitle = "Call via WhatsApp first",
            checked = settings.whatsAppMode,
            position = waPos,
            containerColor = waBg,
            border = BorderStroke(1.5.dp, waBorder).takeIf { waBorder.alpha > 0.01f },
            modifier = Modifier.bringIntoViewRequester(whatsAppRequester),
            onChange = { on ->
                highlightWhatsApp = false
                onChange { it.copy(whatsAppMode = on) }
            },
        )

        if (hasRecorder) {
            SettingsChoiceRow(
                icon = Icons.Rounded.FiberManualRecord,
                title = "Auto-record",
                selected = settings.autoRecord,
                options = AutoRecord.entries,
                valueLabel = ::autoRecordLabel,
                expanded = expandedKey == "autoRecord",
                proportionalWeights = true,
                position = recordPos,
                onToggleExpand = { onToggleExpand("autoRecord") },
                onSelect = { mode ->
                    onChange { it.copy(autoRecord = mode) }
                    onToggleExpand("autoRecord")
                },
            )
        }
    }
}

private fun autoRecordLabel(mode: AutoRecord): String = when (mode) {
    AutoRecord.Off -> "Off"
    AutoRecord.Chosen -> "Picked"
    AutoRecord.Strangers -> "Strangers"
    AutoRecord.Everyone -> "All"
}

@Composable
private fun ScreeningSection(
    settings: Settings,
    setup: Setup,
    onAllowNotifications: () -> Unit,
    onChange: ((Settings) -> Settings) -> Unit,
) {
    val silencing = settings.screen.silenceUnknown

    SettingsSectionLabel("Screening")
    SettingsGroup {
        SettingsSwitchRow(
            icon = Icons.Rounded.NotificationsOff,
            title = "Silence strangers",
            checked = silencing,
            position = if (silencing) CardPosition.TOP else CardPosition.SINGLE,
            onChange = { on -> onChange { it.copy(screen = it.screen.copy(silenceUnknown = on)) } },
        )

        if (silencing) {
            if (setup.readsNotifications) {
                SettingsSwitchRow(
                    icon = Icons.Rounded.DeliveryDining,
                    title = "Delivery calls",
                    checked = settings.screen.letDeliveries,
                    position = CardPosition.MIDDLE,
                    onChange = { on -> onChange { it.copy(screen = it.screen.copy(letDeliveries = on)) } },
                )
            } else {
                SettingsActionRow(
                    icon = Icons.Rounded.DeliveryDining,
                    title = "Delivery calls",
                    subtitle = "Needs notification access",
                    trailingText = "Allow",
                    position = CardPosition.MIDDLE,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    badgeColor = MaterialTheme.colorScheme.tertiary,
                    badgeIconColor = MaterialTheme.colorScheme.onTertiary,
                    onClick = onAllowNotifications,
                )
            }

            SettingsSwitchRow(
                icon = Icons.Rounded.Replay,
                title = "Repeat callers",
                checked = settings.screen.repeatCallers,
                position = CardPosition.BOTTOM,
                onChange = { on -> onChange { it.copy(screen = it.screen.copy(repeatCallers = on)) } },
            )
        }
    }
}

@Composable
private fun MoreSection(onOpenBlocked: () -> Unit) {
    val links = LocalUriHandler.current

    SettingsSectionLabel("More")
    SettingsGroup {
        SettingsActionRow(
            icon = Icons.Rounded.Block,
            title = "Blocked",
            position = CardPosition.TOP,
            onClick = onOpenBlocked,
        )
        SettingsActionRow(
            icon = Icons.Rounded.Code,
            title = "Source code",
            trailingText = "GitHub",
            position = CardPosition.BOTTOM,
            onClick = { links.openUri(REPO_URL) },
        )
    }
}

/** what's on its way, and so who gets to ring; swipe one away once it's here */
@Composable
fun ExpectingSheet(
    expecting: List<Signal>,
    setup: Setup,
    strangers: Prefs.StrangersRing,
    onStrangersRing: (hours: Int?) -> Unit,
    onAllowNotifications: () -> Unit,
    onClear: (brand: String) -> Unit,
    onDismiss: () -> Unit,
    showSwipeHint: Boolean = false,
    onSwipeUsed: () -> Unit = {},
) {
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    val byBrand = expecting.sortedByDescending { it.at }.distinctBy { it.brand }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 24.dp).animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec())) {
            NewNumber(strangers, onStrangersRing)
            Spacer(Modifier.height(28.dp))
            Text(
                if (byBrand.isEmpty()) "Nothing on its way" else "On its way",
                style = MaterialTheme.typography.headlineMediumEmphasized,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                if (byBrand.isEmpty()) "Strangers ring silently. When an order or a ride is coming, their calls ring out loud."
                else "Until these arrive, strangers ring out loud: it's probably the rider.",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                byBrand.forEachIndexed { i, s ->
                    val big = 20.dp
                    val small = 4.dp
                    val shape = RoundedCornerShape(if (i == 0) big else small, if (i == 0) big else small, if (i == byBrand.lastIndex) big else small, if (i == byBrand.lastIndex) big else small)
                    key(s.brand) {
                        ExpectingRow(
                            s = s,
                            shape = shape,
                            showSwipeHint = showSwipeHint && i == 0,
                            onClear = {
                                onSwipeUsed()
                                onClear(s.brand)
                            },
                        )
                    }
                }
            }
            if (!setup.readsNotifications) {
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = { haptics.play(Haptic.Tap); onAllowNotifications() }) { Text("Let Ghanti see delivery notifications") }
            }
        }
    }
}

/** "Expecting a new number?": one tap lets strangers ring for a while; the same tap again stops it */
@Composable
private fun NewNumber(strangers: Prefs.StrangersRing, onRing: (hours: Int?) -> Unit) {
    val haptics = rememberHaptics()
    val now = System.currentTimeMillis()
    val on = strangers.on(now)
    Text("Expecting a new number?", style = MaterialTheme.typography.headlineMediumEmphasized)
    Spacer(Modifier.height(6.dp))
    AnimatedContent(if (on) "Strangers ring out loud ${StrangersRing.until(strangers.until, now)}." else "Let strangers ring out loud for a while.", label = "new number") { line ->
        Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Spacer(Modifier.height(12.dp))
    // the picked length's pill springs between choices; tapping the picked one again stops it
    SpringSegments(
        labels = StrangersRing.choices.map { it.second },
        selected = StrangersRing.choices.indexOfFirst { it.first == strangers.hours }.takeIf { on && it >= 0 },
        onSelect = { i ->
            val hours = StrangersRing.choices[i].first
            val picked = on && strangers.hours == hours
            haptics.play(if (picked) Haptic.ToggleOff else Haptic.ToggleOn)
            onRing(if (picked) null else hours)
        },
    )
    AnimatedVisibility(on) {
        TextButton(onClick = { haptics.play(Haptic.ToggleOff); onRing(null) }, modifier = Modifier.padding(top = 4.dp)) { Text("Stop, silence strangers") }
    }
}

@Composable
private fun ExpectingRow(s: Signal, shape: Shape, showSwipeHint: Boolean = false, onClear: () -> Unit) {
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    val density = androidx.compose.ui.platform.LocalDensity.current
    val swipe = rememberSwipeToDismissBoxState()
    // One-time visual-only horizontal peek showing the row can be swiped away once it arrives.
    val peekX = remember { androidx.compose.animation.core.Animatable(0f) }
    var hintedThisSession by remember { mutableStateOf(false) }
    LaunchedEffect(showSwipeHint) {
        if (showSwipeHint && !hintedThisSession) {
            hintedThisSession = true
            kotlinx.coroutines.delay(500L)
            if (swipe.dismissDirection == SwipeToDismissBoxValue.Settled) {
                val shiftPx = with(density) { 28.dp.toPx() }
                peekX.animateTo(
                    shiftPx,
                    androidx.compose.animation.core.spring(
                        dampingRatio = 0.72f,
                        stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow,
                    ),
                )
                peekX.animateTo(
                    0f,
                    androidx.compose.animation.core.spring(
                        dampingRatio = 0.65f,
                        stiffness = androidx.compose.animation.core.Spring.StiffnessMedium,
                    ),
                )
            }
        }
    }
    // one tick as the swipe crosses the line where letting go clears it
    LaunchedEffect(swipe) {
        snapshotFlow { swipe.targetValue != SwipeToDismissBoxValue.Settled }.drop(1).filter { it }.collect { haptics.play(Haptic.Threshold) }
    }
    SwipeToDismissBox(
        state = swipe,
        onDismiss = { onClear() },
        backgroundContent = {
            val peeking = swipe.dismissDirection == SwipeToDismissBoxValue.Settled && peekX.value > 0.5f
            val toEnd = swipe.dismissDirection == SwipeToDismissBoxValue.StartToEnd || peeking
            Row(
                Modifier.fillMaxSize().padding(horizontal = 20.dp).graphicsLayer {
                    // fades in with the swipe; progress reads 1 while settled, so go by the offset
                    val swipeAlpha = (abs(runCatching { swipe.requireOffset() }.getOrDefault(0f)) / (size.width * 0.35f)).coerceIn(0f, 1f)
                    val peekAlpha = if (peeking) (peekX.value / 28.dp.toPx()).coerceIn(0f, 0.55f) else 0f
                    alpha = maxOf(swipeAlpha, peekAlpha)
                },
                horizontalArrangement = if (toEnd) Arrangement.Start else Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Check, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text("It's here", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
            }
        },
    ) {
        Row(
            Modifier.fillMaxWidth()
                .graphicsLayer {
                    translationX = if (swipe.dismissDirection == SwipeToDismissBoxValue.Settled) peekX.value else 0f
                }
                .clip(shape)
                .background(scheme.surfaceContainerHigh)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(scheme.tertiaryContainer), contentAlignment = Alignment.Center) {
                Icon(
                    when {
                        s.strength == Strength.Today -> Icons.Rounded.Today
                        s.brand in setOf("Uber", "Ola", "Rapido", "BluSmart", "Namma Yatri", "inDrive") -> Icons.Rounded.LocalTaxi
                        else -> Icons.Rounded.DeliveryDining
                    },
                    null, tint = scheme.onTertiaryContainer,
                )
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(if (s.brand == DeliveryRules.DELIVERY) "A delivery" else s.brand, style = MaterialTheme.typography.titleMedium)
                Text(
                    (if (s.strength == Strength.Live) "On the way" else "Arriving today") + " · " + seen(s.at),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun seen(at: Long): String {
    val minutes = (System.currentTimeMillis() - at) / 60_000
    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "$minutes min ago"
        else -> "since " + clockTime(at)
    }
}

/** what *#06# shows: one IMEI per SIM slot, each copied with a tap */
@Composable
fun ImeiSheet(imeis: List<String>, onCopy: (String) -> Unit, onDismiss: () -> Unit) {
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 24.dp)) {
            Text("IMEI", style = MaterialTheme.typography.headlineMediumEmphasized)
            Spacer(Modifier.height(6.dp))
            Text(
                if (imeis.size > 1) "One for each SIM slot. Tap one to copy it." else "Tap it to copy it.",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                imeis.forEachIndexed { i, imei ->
                    val big = 20.dp
                    val small = 4.dp
                    Column(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(if (i == 0) big else small, if (i == 0) big else small, if (i == imeis.lastIndex) big else small, if (i == imeis.lastIndex) big else small))
                            .background(scheme.surfaceContainerHigh)
                            .clickable { haptics.play(Haptic.Copy); onCopy(imei) }
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                    ) {
                        if (imeis.size > 1) Text("SIM ${i + 1}", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                        Text(imei, style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }
    }
}
