package io.github.jaswantk917.hub

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ScheduleSend
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.jaswantk917.block.BlockedScreen
import io.github.jaswantk917.chitthi.BuildConfig
import io.github.jaswantk917.chitthi.ai.NanoStatus
import io.github.jaswantk917.chitthi.ui.theme.Palette as ChitthiPalette
import io.github.jaswantk917.chitthi.ui.theme.colorScheme
import io.github.jaswantk917.chitthi.ui.util.Haptic
import io.github.jaswantk917.chitthi.ui.util.pressScale
import io.github.jaswantk917.chitthi.ui.util.rememberHaptics
import io.github.jaswantk917.ghanti.data.CallStyle
import io.github.jaswantk917.ghanti.ui.components.Avatar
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
import kotlinx.coroutines.launch

internal data class HubFeaturesState(
    val sides: Sides,
    val readsNotifications: Boolean,
    val callStyle: CallStyle,
    val silenceUnknown: Boolean,
    val letDeliveries: Boolean,
    val repeatCallers: Boolean,
    val otpAutoCopy: Boolean,
    val otpDeleteAfterMinutes: Int,
    val mergePersonal: Boolean,
    val useNano: Boolean,
    val nanoStatus: NanoStatus,
    val hasRecorder: Boolean,
    val tringPlusReady: Boolean = false,
    val blockedRulesCount: Int,
    val darkMode: DarkMode,
    val palette: ChitthiPalette,
    val amoled: Boolean,
    val font: AppFont,
    val blurEnabled: Boolean,
)

private enum class FeatureSheet {
    Screening,
    SmartInbox,
    CapsNotes,
    SendLater,
    Nano,
    Look,
}

@Composable
internal fun HubFeaturesPage(
    state: HubFeaturesState,
    onSelectCallStyle: (CallStyle) -> Unit,
    onSetSilenceUnknown: (Boolean) -> Unit,
    onSetLetDeliveries: (Boolean) -> Unit,
    onSetRepeatCallers: (Boolean) -> Unit,
    onAskScreening: () -> Unit,
    onAllowNotifications: () -> Unit,
    onSetOtpAutoCopy: (Boolean) -> Unit,
    onSetOtpDeleteAfter: (Int) -> Unit,
    countExpiredOtps: suspend (Int) -> Int,
    onSetMergePersonal: (Boolean) -> Unit,
    onSetUseNano: (Boolean) -> Unit,
    onSelectDarkMode: (DarkMode) -> Unit,
    onSelectPalette: (ChitthiPalette) -> Unit,
    onSetAmoled: (Boolean) -> Unit,
    onSelectFont: (AppFont) -> Unit,
    onSetBlur: (Boolean) -> Unit,
    onOpenSide: (Side) -> Unit,
    onOpenTringPlus: () -> Unit = {},
    onReplayOnboarding: () -> Unit,
    onBack: () -> Unit,
) {
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var showBlocked by remember { mutableStateOf(false) }
    var openSheet by remember { mutableStateOf<FeatureSheet?>(null) }
    var confirmOtpDelete by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    NestedDepthPushHost(
        visible = showBlocked,
        onDismissRequest = { showBlocked = false },
        blurEnabled = state.blurEnabled,
        parentContent = { parentModifier ->
            Column(
                modifier = parentModifier
                    .fillMaxSize()
                    .background(scheme.surface),
            ) {
                SecondaryPageTopBar(
                    title = "Features",
                    onNavigateUp = onBack,
                )
                SheetColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp)) {
                    Spacer(Modifier.height(6.dp))

                    // 1. Visual Call Screen picker (side-by-side live miniature phones — explicit radio selection)
                    CallScreenBentoCard(
                        selected = state.callStyle,
                        onSelect = { style ->
                            if (style != state.callStyle) {
                                haptics.play(Haptic.Tap)
                                onSelectCallStyle(style)
                            }
                        },
                    )

                    Spacer(Modifier.height(12.dp))

                    // 2. Deliveries + Screening visual bento row
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val deliveriesActive = state.readsNotifications && state.letDeliveries
                        BentoTile(
                            title = "Deliveries",
                            badge = when {
                                !state.readsNotifications -> "Set up"
                                deliveriesActive -> "On"
                                else -> "Off"
                            },
                            active = deliveriesActive,
                            onClick = { haptics.play(Haptic.Tap); openSheet = FeatureSheet.Screening },
                            modifier = Modifier.weight(1f),
                        ) {
                            DeliveryVisual(active = deliveriesActive)
                        }

                        val screeningActive = state.sides.screening && state.silenceUnknown
                        BentoTile(
                            title = "Screening",
                            badge = when {
                                !state.sides.screening -> "Set up"
                                screeningActive -> "On"
                                else -> "Off"
                            },
                            active = screeningActive,
                            onClick = { haptics.play(Haptic.Tap); openSheet = FeatureSheet.Screening },
                            modifier = Modifier.weight(1f),
                        ) {
                            ScreeningVisual(active = screeningActive)
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // 3. Smart Inbox & OTPs visual hero card
                    SmartInboxBentoCard(
                        otpAutoCopy = state.otpAutoCopy,
                        otpDeleteAfterMinutes = state.otpDeleteAfterMinutes,
                        onClick = { haptics.play(Haptic.Tap); openSheet = FeatureSheet.SmartInbox },
                    )

                    Spacer(Modifier.height(12.dp))

                    // 4. Birthday caps & notes + Send later visual bento row
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BentoTile(
                            title = "Caps & notes",
                            badge = null,
                            active = false,
                            onClick = { haptics.play(Haptic.Tap); openSheet = FeatureSheet.CapsNotes },
                            modifier = Modifier.weight(1f),
                        ) {
                            CapsNotesVisual()
                        }

                        BentoTile(
                            title = "Send later",
                            badge = null,
                            active = false,
                            onClick = { haptics.play(Haptic.Tap); openSheet = FeatureSheet.SendLater },
                            modifier = Modifier.weight(1f),
                        ) {
                            SendLaterVisual()
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // 5. Shared blocking + Gemini Nano visual bento row
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BentoTile(
                            title = "Blocked",
                            badge = if (state.blockedRulesCount > 0) "${state.blockedRulesCount}" else "0",
                            active = state.blockedRulesCount > 0,
                            onClick = { haptics.play(Haptic.Tap); showBlocked = true },
                            modifier = Modifier.weight(1f),
                        ) {
                            SharedBlockVisual()
                        }

                        val nanoOn = state.nanoStatus == NanoStatus.Ready && state.useNano
                        val nanoBadge = when (state.nanoStatus) {
                            NanoStatus.Ready -> if (state.useNano) "On" else "Off"
                            NanoStatus.Downloading -> "Loading"
                            NanoStatus.Checking -> "Checking"
                            NanoStatus.Unavailable -> "Rules"
                        }
                        BentoTile(
                            title = "Gemini Nano",
                            badge = nanoBadge,
                            active = nanoOn,
                            onClick = { haptics.play(Haptic.Tap); openSheet = FeatureSheet.Nano },
                            modifier = Modifier.weight(1f),
                        ) {
                            NanoVisual(active = nanoOn)
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // 6. Unified Theme & look visual strip
                    LookBentoCard(
                        darkMode = state.darkMode,
                        palette = state.palette,
                        font = state.font,
                        onClick = { haptics.play(Haptic.Tap); openSheet = FeatureSheet.Look },
                    )

                    Spacer(Modifier.height(12.dp))

                    // 7. Tring++ companion add-on card (Tap & Talk, Voicemail, Recording)
                    TringPlusBentoCard(
                        installed = state.hasRecorder,
                        ready = state.tringPlusReady,
                        onClick = { haptics.play(Haptic.Tap); onOpenTringPlus() },
                    )

                    Spacer(Modifier.height(12.dp))

                    FilledTonalButton(
                        onClick = { haptics.play(Haptic.Tap); onReplayOnboarding() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Palette, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Replay welcome")
                    }

                    SuiteFooter("Tring ${BuildConfig.VERSION_NAME}")
                }
            }
        },
        childContent = {
            BlockedScreen(onBack = { showBlocked = false })
        },
    )

    // Explicit configuration sheets — nothing mutates silently on card tap
    when (openSheet) {
        FeatureSheet.Screening -> ScreeningConfigSheet(
            state = state,
            onSetSilenceUnknown = onSetSilenceUnknown,
            onSetLetDeliveries = onSetLetDeliveries,
            onSetRepeatCallers = onSetRepeatCallers,
            onAskScreening = onAskScreening,
            onAllowNotifications = onAllowNotifications,
            onOpenGhanti = { openSheet = null; onOpenSide(Side.Ghanti) },
            onDismiss = { openSheet = null },
        )
        FeatureSheet.SmartInbox -> SmartInboxConfigSheet(
            state = state,
            onSetOtpAutoCopy = onSetOtpAutoCopy,
            onPickOtpDelete = { minutes ->
                if (minutes == 0) {
                    onSetOtpDeleteAfter(0)
                } else {
                    scope.launch { confirmOtpDelete = minutes to countExpiredOtps(minutes) }
                }
            },
            onSetMergePersonal = onSetMergePersonal,
            onOpenChitthi = { openSheet = null; onOpenSide(Side.Chitthi) },
            onDismiss = { openSheet = null },
        )
        FeatureSheet.CapsNotes -> SimpleFeatureSheet(
            title = "Caps & call notes",
            subtitle = "Add private memos and contact photos in Ghanti. Birthdays wear a cap automatically.",
            cta = "Open Ghanti",
            onCta = { openSheet = null; onOpenSide(Side.Ghanti) },
            onDismiss = { openSheet = null },
            visual = { CapsNotesVisual() },
        )
        FeatureSheet.SendLater -> SimpleFeatureSheet(
            title = "Send later",
            subtitle = "Long-press Send in any Chitthi conversation to schedule a message.",
            cta = "Open Chitthi",
            onCta = { openSheet = null; onOpenSide(Side.Chitthi) },
            onDismiss = { openSheet = null },
            visual = { SendLaterVisual() },
        )
        FeatureSheet.Nano -> NanoConfigSheet(
            state = state,
            onSetUseNano = onSetUseNano,
            onOpenChitthi = { openSheet = null; onOpenSide(Side.Chitthi) },
            onDismiss = { openSheet = null },
        )
        FeatureSheet.Look -> LookConfigSheet(
            darkMode = state.darkMode,
            palette = state.palette,
            amoled = state.amoled,
            font = state.font,
            blurEnabled = state.blurEnabled,
            onSelectDarkMode = onSelectDarkMode,
            onSelectPalette = onSelectPalette,
            onSetAmoled = onSetAmoled,
            onSelectFont = onSelectFont,
            onSetBlur = onSetBlur,
            onDismiss = { openSheet = null },
        )
        null -> Unit
    }

    confirmOtpDelete?.let { (minutes, count) ->
        val label = otpWindowLabel(minutes)
        AlertDialog(
            onDismissRequest = { confirmOtpDelete = null },
            icon = { Icon(Icons.Rounded.DeleteSweep, null) },
            title = { Text("Delete codes after $label?") },
            text = {
                Text(
                    if (count == 0) "Nothing to delete yet. Business OTPs will clear once they're $label old."
                    else "$count old code messages will be deleted now, and future ones after $label. Chats with people are untouched.",
                )
            },
            confirmButton = {
                Button(onClick = {
                    haptics.play(Haptic.Success)
                    onSetOtpDeleteAfter(minutes)
                    confirmOtpDelete = null
                }) { Text(if (count == 0) "Turn on" else "Delete $count") }
            },
            dismissButton = { TextButton(onClick = { confirmOtpDelete = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun CallScreenBentoCard(
    selected: CallStyle,
    onSelect: (CallStyle) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = scheme.surfaceContainerHigh,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Call screen", style = MaterialTheme.typography.titleMediumEmphasized, color = scheme.onSurface, modifier = Modifier.weight(1f))
                StatusPill(text = if (selected == CallStyle.Photo) "Photo" else "Classic", active = true)
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniPhoneOption(
                    label = "Photo",
                    selected = selected == CallStyle.Photo,
                    isPhoto = true,
                    onClick = { onSelect(CallStyle.Photo) },
                    modifier = Modifier.weight(1f),
                )
                MiniPhoneOption(
                    label = "Classic",
                    selected = selected == CallStyle.Classic,
                    isPhoto = false,
                    onClick = { onSelect(CallStyle.Classic) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun MiniPhoneOption(
    label: String,
    selected: Boolean,
    isPhoto: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val border by animateColorAsState(
        if (selected) scheme.primary else scheme.outlineVariant.copy(alpha = 0.45f),
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "mini-border",
    )
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .pressScale(interaction, 0.96f)
            .clip(shape)
            .background(if (selected) scheme.primaryContainer.copy(alpha = 0.25f) else scheme.surfaceContainer)
            .border(if (selected) 2.dp else 1.dp, border, shape)
            .clickable(interactionSource = interaction, indication = null, role = Role.RadioButton, onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(126.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (isPhoto) scheme.primaryContainer else scheme.surfaceContainerHighest),
        ) {
            if (isPhoto) {
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            0f to scheme.primary.copy(alpha = 0.30f),
                            0.55f to scheme.primaryContainer,
                            1f to scheme.surfaceContainerHigh,
                        ),
                    ),
                )
                Canvas(Modifier.fillMaxSize()) {
                    val c = Offset(size.width * 0.5f, size.height * 0.32f)
                    drawCircle(scheme.primary.copy(alpha = 0.32f), radius = size.width * 0.28f, center = c, style = Stroke(1.8.dp.toPx()))
                    drawCircle(scheme.primary.copy(alpha = 0.15f), radius = size.width * 0.42f, center = c, style = Stroke(1.4.dp.toPx()))
                }
                Icon(
                    Icons.Rounded.Person,
                    null,
                    tint = scheme.onPrimaryContainer.copy(alpha = 0.75f),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 18.dp).size(34.dp),
                )
                Column(Modifier.align(Alignment.BottomStart).padding(10.dp)) {
                    Box(Modifier.width(56.dp).height(8.dp).clip(CircleShape).background(scheme.onSurface.copy(alpha = 0.85f)))
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.width(34.dp).height(5.dp).clip(CircleShape).background(scheme.onSurfaceVariant.copy(alpha = 0.5f)))
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            repeat(3) { Box(Modifier.size(13.dp).clip(CircleShape).background(scheme.surfaceContainerLow)) }
                        }
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.size(26.dp).clip(CircleShape).background(Color(0xFFD93025)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.CallEnd, null, tint = Color.White, modifier = Modifier.size(13.dp))
                        }
                    }
                }
            } else {
                Column(
                    Modifier.fillMaxSize().padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Spacer(Modifier.height(2.dp))
                    Box(
                        Modifier.size(40.dp).clip(MaterialShapes.Cookie9Sided.toShape()).background(scheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Person, null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.width(52.dp).height(8.dp).clip(CircleShape).background(scheme.onSurface.copy(alpha = 0.82f)))
                        Spacer(Modifier.height(4.dp))
                        Box(Modifier.width(32.dp).height(5.dp).clip(CircleShape).background(scheme.onSurfaceVariant.copy(alpha = 0.48f)))
                    }
                    Box(Modifier.width(44.dp).height(20.dp).clip(CircleShape).background(Color(0xFFD93025)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.CallEnd, null, tint = Color.White, modifier = Modifier.size(12.dp))
                    }
                }
            }

            // Explicit radio indicator in top-right corner of BOTH cards
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (selected) scheme.primary else scheme.surface.copy(alpha = 0.7f))
                    .border(if (selected) 0.dp else 1.5.dp, if (selected) Color.Transparent else scheme.outline, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(Icons.Rounded.Check, null, tint = scheme.onPrimary, modifier = Modifier.size(13.dp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.labelLargeEmphasized, color = scheme.onSurface)
    }
}

@Composable
private fun BentoTile(
    title: String,
    badge: String?,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    visual: @Composable BoxScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val press = remember { MutableInteractionSource() }
    Surface(
        color = scheme.surfaceContainerHigh,
        shape = RoundedCornerShape(26.dp),
        modifier = modifier
            .height(166.dp)
            .pressScale(press, 0.96f)
            .clip(RoundedCornerShape(26.dp))
            .clickable(interactionSource = press, indication = null, onClick = onClick),
    ) {
        Column(Modifier.fillMaxSize().padding(14.dp)) {
            Box(
                Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
                content = visual,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (badge != null) {
                    Spacer(Modifier.width(6.dp))
                    StatusPill(text = badge, active = active)
                }
            }
        }
    }
}

@Composable
private fun StatusPill(text: String, active: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier
            .clip(CircleShape)
            .background(if (active) scheme.primaryContainer else scheme.surfaceContainerHighest)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun DeliveryVisual(active: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val ringColor = if (active) scheme.tertiary else scheme.outlineVariant
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(96.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(ringColor.copy(alpha = 0.24f), radius = size.minDimension * 0.48f, center = c, style = Stroke(1.5.dp.toPx()))
            drawCircle(ringColor.copy(alpha = 0.42f), radius = size.minDimension * 0.34f, center = c, style = Stroke(1.8.dp.toPx()))
        }
        Row(
            Modifier
                .clip(CircleShape)
                .background(if (active) scheme.tertiaryContainer else scheme.surfaceContainerHighest)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                Icons.Rounded.DeliveryDining,
                null,
                tint = if (active) scheme.onTertiaryContainer else scheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Text(
                "Swiggy",
                style = MaterialTheme.typography.labelMedium,
                color = if (active) scheme.onTertiaryContainer else scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ScreeningVisual(active: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Row(
        horizontalArrangement = Arrangement.spacedBy((-10).dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Muted stranger token
        Box(contentAlignment = Alignment.BottomEnd) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(scheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Text("?", style = MaterialTheme.typography.titleLargeEmphasized, color = scheme.onSurfaceVariant)
            }
            Box(
                Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(scheme.surfaceContainerHigh)
                    .border(2.dp, scheme.surfaceContainerHigh, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.NotificationsOff, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(12.dp))
            }
        }
        // Known contact token
        Box(contentAlignment = Alignment.BottomEnd) {
            Box(
                Modifier
                    .size(54.dp)
                    .clip(MaterialShapes.Cookie9Sided.toShape())
                    .background(if (active) scheme.primaryContainer else scheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Person,
                    null,
                    tint = if (active) scheme.onPrimaryContainer else scheme.onSecondaryContainer,
                    modifier = Modifier.size(24.dp),
                )
            }
            Box(
                Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(scheme.primary)
                    .border(2.dp, scheme.surfaceContainerHigh, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Check, null, tint = scheme.onPrimary, modifier = Modifier.size(12.dp))
            }
        }
    }
}

@Composable
private fun SmartInboxBentoCard(
    otpAutoCopy: Boolean,
    otpDeleteAfterMinutes: Int,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val press = remember { MutableInteractionSource() }
    Surface(
        color = scheme.surfaceContainerHigh,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(press, 0.97f)
            .clip(RoundedCornerShape(28.dp))
            .clickable(interactionSource = press, indication = null, onClick = onClick),
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            // Miniature live-themed inbox preview
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(scheme.surfaceContainer)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MiniTabChip("Important", selected = true)
                    MiniTabChip("Personal", selected = false)
                    MiniTabChip("Promos", selected = false)
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(scheme.primaryContainer.copy(alpha = 0.72f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("HDFC", style = MaterialTheme.typography.labelSmall, color = scheme.onPrimaryContainer.copy(alpha = 0.75f))
                        Text(
                            "482 910",
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            fontFamily = FontFamily.Monospace,
                            color = scheme.onPrimaryContainer,
                        )
                    }
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .background(scheme.surface.copy(alpha = 0.85f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, null, tint = scheme.primary, modifier = Modifier.size(13.dp))
                        Text(if (otpAutoCopy) "Auto" else "Copy", style = MaterialTheme.typography.labelSmall, color = scheme.onSurface)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Smart inbox", style = MaterialTheme.typography.titleMediumEmphasized, color = scheme.onSurface, modifier = Modifier.weight(1f))
                StatusPill(
                    text = if (otpDeleteAfterMinutes > 0) "Clear ${otpWindowLabel(otpDeleteAfterMinutes)}" else "Keep codes",
                    active = otpDeleteAfterMinutes > 0,
                )
            }
        }
    }
}

@Composable
private fun MiniTabChip(label: String, selected: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier
            .clip(CircleShape)
            .background(if (selected) scheme.secondaryContainer else scheme.surfaceContainerHigh)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CapsNotesVisual() {
    val scheme = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Avatar(
            name = "Asha",
            photo = null,
            seed = "hub-bday",
            size = 54.dp,
            birthday = true,
            modifier = Modifier.offset(x = (-14).dp, y = (-2).dp),
        )
        Surface(
            color = scheme.tertiaryContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .offset(x = 24.dp, y = 20.dp)
                .graphicsLayer { rotationZ = -4f },
        ) {
            Text(
                "Call @ 6",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onTertiaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun SendLaterVisual() {
    val scheme = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Column(
            Modifier
                .clip(RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp))
                .background(scheme.primaryContainer)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(Modifier.width(66.dp).height(6.dp).clip(CircleShape).background(scheme.onPrimaryContainer.copy(alpha = 0.72f)))
            Box(Modifier.width(42.dp).height(6.dp).clip(CircleShape).background(scheme.onPrimaryContainer.copy(alpha = 0.42f)))
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(scheme.secondaryContainer)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(Icons.Rounded.Schedule, null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(12.dp))
                Text("9:00 AM", style = MaterialTheme.typography.labelSmall, color = scheme.onSecondaryContainer)
            }
            Box(
                Modifier.size(24.dp).clip(CircleShape).background(scheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Rounded.ScheduleSend, null, tint = scheme.onPrimary, modifier = Modifier.size(13.dp))
            }
        }
    }
}

@Composable
private fun SharedBlockVisual() {
    val scheme = MaterialTheme.colorScheme
    Box(contentAlignment = Alignment.Center) {
        Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(scheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Call, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(scheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Sms, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
        }
        Box(
            Modifier
                .size(44.dp)
                .clip(MaterialShapes.Gem.toShape())
                .background(scheme.errorContainer)
                .border(2.dp, scheme.surfaceContainerHigh, MaterialShapes.Gem.toShape()),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Block, null, tint = scheme.onErrorContainer, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun NanoVisual(active: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier
            .size(64.dp)
            .clip(MaterialShapes.Cookie9Sided.toShape())
            .background(if (active) scheme.primaryContainer else scheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.AutoAwesome,
            null,
            tint = if (active) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
            modifier = Modifier.size(28.dp),
        )
    }
}

@Composable
private fun LookBentoCard(
    darkMode: DarkMode,
    palette: ChitthiPalette,
    font: AppFont,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val press = remember { MutableInteractionSource() }
    val modeLabel = when (darkMode) {
        DarkMode.SYSTEM -> "Auto"
        DarkMode.LIGHT -> "Light"
        DarkMode.DARK -> "Dark"
    }
    val pillText = if (palette == ChitthiPalette.Chitthi) {
        "$modeLabel · ${font.label}"
    } else {
        "$modeLabel · ${palette.displayName} · ${font.label}"
    }
    Surface(
        color = scheme.surfaceContainerHigh,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(press, 0.97f)
            .clip(RoundedCornerShape(24.dp))
            .clickable(interactionSource = press, indication = null, onClick = onClick),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                listOf(scheme.primary, scheme.secondary, scheme.tertiary, scheme.primaryContainer).forEach { color ->
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(2.dp, scheme.surfaceContainerHigh, CircleShape),
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Text("Theme & look", style = MaterialTheme.typography.titleMediumEmphasized, color = scheme.onSurface, modifier = Modifier.weight(1f))
            StatusPill(text = pillText, active = false)
        }
    }
}

@Composable
private fun TringPlusBentoCard(
    installed: Boolean,
    ready: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val press = remember { MutableInteractionSource() }
    val badgeText = when {
        installed && ready -> "Ready"
        installed -> "Open"
        else -> "Get add-on"
    }
    Surface(
        color = scheme.surfaceContainerHigh,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(press, 0.97f)
            .clip(RoundedCornerShape(24.dp))
            .clickable(interactionSource = press, indication = null, onClick = onClick),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(MaterialShapes.Cookie9Sided.toShape())
                    .background(if (installed && ready) scheme.primaryContainer else scheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Subtitles,
                    null,
                    tint = if (installed && ready) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Tring++", style = MaterialTheme.typography.titleMediumEmphasized, color = scheme.onSurface)
                Text(
                    "Tap & Talk · Voicemail · Recording",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            StatusPill(text = badgeText, active = installed && ready)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun ScreeningConfigSheet(
    state: HubFeaturesState,
    onSetSilenceUnknown: (Boolean) -> Unit,
    onSetLetDeliveries: (Boolean) -> Unit,
    onSetRepeatCallers: (Boolean) -> Unit,
    onAskScreening: () -> Unit,
    onAllowNotifications: () -> Unit,
    onOpenGhanti: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text("Screening & deliveries", style = MaterialTheme.typography.headlineSmallEmphasized, modifier = Modifier.padding(horizontal = 4.dp))
            Spacer(Modifier.height(14.dp))
            SettingsGroup {
                if (!state.sides.screening) {
                    SettingsActionRow(
                        icon = Icons.Rounded.Shield,
                        title = "Caller ID & spam",
                        subtitle = "Required to filter calls",
                        trailingText = "Enable",
                        position = CardPosition.TOP,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        badgeColor = MaterialTheme.colorScheme.tertiary,
                        badgeIconColor = MaterialTheme.colorScheme.onTertiary,
                        onClick = onAskScreening,
                    )
                }
                SettingsSwitchRow(
                    icon = Icons.Rounded.NotificationsOff,
                    title = "Silence strangers",
                    checked = state.silenceUnknown,
                    position = if (!state.sides.screening) CardPosition.MIDDLE else CardPosition.TOP,
                    onChange = onSetSilenceUnknown,
                )
                if (state.readsNotifications) {
                    SettingsSwitchRow(
                        icon = Icons.Rounded.DeliveryDining,
                        title = "Delivery calls",
                        checked = state.letDeliveries,
                        position = CardPosition.MIDDLE,
                        onChange = onSetLetDeliveries,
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
                    checked = state.repeatCallers,
                    position = CardPosition.BOTTOM,
                    onChange = onSetRepeatCallers,
                )
            }
            Spacer(Modifier.height(14.dp))
            FilledTonalButton(onClick = onOpenGhanti, modifier = Modifier.fillMaxWidth()) {
                Text("Open Ghanti")
            }
        }
    }
}

@Composable
private fun SmartInboxConfigSheet(
    state: HubFeaturesState,
    onSetOtpAutoCopy: (Boolean) -> Unit,
    onPickOtpDelete: (Int) -> Unit,
    onSetMergePersonal: (Boolean) -> Unit,
    onOpenChitthi: () -> Unit,
    onDismiss: () -> Unit,
) {
    var otpExpanded by remember { mutableStateOf(false) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text("Smart inbox & OTPs", style = MaterialTheme.typography.headlineSmallEmphasized, modifier = Modifier.padding(horizontal = 4.dp))
            Spacer(Modifier.height(14.dp))
            SettingsGroup {
                SettingsSwitchRow(
                    icon = Icons.Rounded.ContentCopy,
                    title = "Auto-copy codes",
                    checked = state.otpAutoCopy,
                    position = CardPosition.TOP,
                    onChange = onSetOtpAutoCopy,
                )
                SettingsChoiceRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = "Delete old codes",
                    subtitle = if (!state.sides.sms) "Needs default SMS app" else null,
                    selected = state.otpDeleteAfterMinutes,
                    options = hubOtpDeleteChoices.map { it.first },
                    valueLabel = { mins -> otpWindowLabel(mins) },
                    expanded = otpExpanded,
                    enabled = state.sides.sms,
                    position = CardPosition.MIDDLE,
                    onToggleExpand = { otpExpanded = !otpExpanded },
                    onSelect = { minutes ->
                        otpExpanded = false
                        onPickOtpDelete(minutes)
                    },
                )
                SettingsSwitchRow(
                    icon = Icons.Rounded.Inbox,
                    title = "Personal in Important",
                    checked = state.mergePersonal,
                    position = CardPosition.BOTTOM,
                    onChange = onSetMergePersonal,
                )
            }
            Spacer(Modifier.height(14.dp))
            FilledTonalButton(onClick = onOpenChitthi, modifier = Modifier.fillMaxWidth()) {
                Text("Open Chitthi")
            }
        }
    }
}

@Composable
private fun NanoConfigSheet(
    state: HubFeaturesState,
    onSetUseNano: (Boolean) -> Unit,
    onOpenChitthi: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text("Gemini Nano", style = MaterialTheme.typography.headlineSmallEmphasized, modifier = Modifier.padding(horizontal = 4.dp))
            Spacer(Modifier.height(12.dp))
            if (state.nanoStatus == NanoStatus.Ready || state.nanoStatus == NanoStatus.Downloading) {
                SettingsSwitchRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "On-device Gemini Nano",
                    subtitle = if (state.nanoStatus == NanoStatus.Downloading) "Downloading model…" else null,
                    checked = state.useNano,
                    position = CardPosition.SINGLE,
                    onChange = onSetUseNano,
                )
            } else {
                Text(
                    "Using fast on-device rules on this phone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            FilledTonalButton(onClick = onOpenChitthi, modifier = Modifier.fillMaxWidth()) {
                Text("Open Chitthi")
            }
        }
    }
}

@Composable
private fun LookConfigSheet(
    darkMode: DarkMode,
    palette: ChitthiPalette,
    amoled: Boolean,
    font: AppFont,
    blurEnabled: Boolean,
    onSelectDarkMode: (DarkMode) -> Unit,
    onSelectPalette: (ChitthiPalette) -> Unit,
    onSetAmoled: (Boolean) -> Unit,
    onSelectFont: (AppFont) -> Unit,
    onSetBlur: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val effectiveDark = darkMode.isDark()
    val showPureBlack = darkMode != DarkMode.LIGHT
    var fontExpanded by remember { mutableStateOf(false) }
    val palettes = remember(context, effectiveDark) {
        ChitthiPalette.entries
            .filter { it != ChitthiPalette.Wallpaper || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S }
            .map { p ->
                val label = if (p == ChitthiPalette.Chitthi) "Tring" else p.displayName
                PaletteOption(p, label, p.colorScheme(context, effectiveDark))
            }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text("Theme & look", style = MaterialTheme.typography.headlineSmallEmphasized, modifier = Modifier.padding(horizontal = 4.dp))
            Spacer(Modifier.height(12.dp))
            SettingsGroup {
                SettingsCard(position = CardPosition.TOP) {
                    ThemeModeStrip(
                        selected = darkMode,
                        onSelect = onSelectDarkMode,
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
                    )
                    PaletteSwatchStrip(
                        options = palettes,
                        selected = palette,
                        onSelect = onSelectPalette,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
                if (showPureBlack) {
                    SettingsSwitchRow(
                        icon = Icons.Rounded.DarkMode,
                        title = "Pure black",
                        checked = amoled,
                        position = CardPosition.MIDDLE,
                        onChange = onSetAmoled,
                    )
                }
                SettingsChoiceRow(
                    icon = Icons.Rounded.TextFields,
                    title = "Font",
                    options = AppFont.entries,
                    selected = font,
                    valueLabel = { it.label },
                    optionLabel = { it.label },
                    expanded = fontExpanded,
                    position = CardPosition.MIDDLE,
                    onToggleExpand = { fontExpanded = !fontExpanded },
                    onSelect = { chosen ->
                        onSelectFont(chosen)
                        fontExpanded = false
                    },
                )
                SettingsSwitchRow(
                    icon = Icons.Rounded.BlurOn,
                    title = "Edge blur",
                    checked = blurEnabled,
                    position = CardPosition.BOTTOM,
                    onChange = onSetBlur,
                )
            }
        }
    }
}

@Composable
private fun SimpleFeatureSheet(
    title: String,
    subtitle: String,
    cta: String,
    onCta: () -> Unit,
    onDismiss: () -> Unit,
    visual: @Composable BoxScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.height(92.dp).fillMaxWidth(), contentAlignment = Alignment.Center, content = visual)
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.headlineSmallEmphasized)
            Spacer(Modifier.height(6.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(18.dp))
            FilledTonalButton(onClick = onCta, modifier = Modifier.fillMaxWidth()) { Text(cta) }
        }
    }
}

@Composable
internal fun HubManagePage(
    sides: Sides,
    blockedRulesCount: Int,
    blurEnabled: Boolean,
    onAskPhoneApp: () -> Unit,
    onAskSmsApp: () -> Unit,
    onAskScreening: () -> Unit,
    onShowIcon: (Side, Boolean) -> Unit,
    onDefaultApps: () -> Unit,
    onUninstall: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onBack: () -> Unit,
) {
    var showBlocked by remember { mutableStateOf(false) }
    var askUninstall by remember { mutableStateOf(false) }

    NestedDepthPushHost(
        visible = showBlocked,
        onDismissRequest = { showBlocked = false },
        blurEnabled = blurEnabled,
        parentContent = { parentModifier ->
            Column(
                modifier = parentModifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                SecondaryPageTopBar(
                    title = "Apps & defaults",
                    onNavigateUp = onBack,
                )
                SheetColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp)) {
                    SettingsSectionLabel("Default apps")
                    SettingsGroup {
                        SettingsActionRow(
                            icon = Icons.Rounded.Call,
                            title = "Ghanti · Phone",
                            trailingText = if (sides.phone) "Active" else "Set",
                            position = cardPosition(0, 4),
                            onClick = if (sides.phone) onDefaultApps else onAskPhoneApp,
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.Sms,
                            title = "Chitthi · SMS",
                            trailingText = if (sides.sms) "Active" else "Set",
                            position = cardPosition(1, 4),
                            onClick = if (sides.sms) onDefaultApps else onAskSmsApp,
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.Shield,
                            title = "Caller ID & spam",
                            trailingText = if (sides.screening) "Active" else "Enable",
                            position = cardPosition(2, 4),
                            onClick = if (sides.screening) onDefaultApps else onAskScreening,
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.SettingsApplications,
                            title = "Android default apps",
                            position = cardPosition(3, 4),
                            onClick = onDefaultApps,
                        )
                    }

                    SettingsSectionLabel("Home-screen icons")
                    SettingsGroup {
                        Side.entries.forEachIndexed { index, side ->
                            IconVisibilityCard(
                                side = side,
                                sides = sides,
                                position = cardPosition(index, Side.entries.size),
                                onShow = { on ->
                                    val other = if (side == Side.Chitthi) Side.Ghanti else Side.Chitthi
                                    if (!on && !sides.shown(other)) askUninstall = true else onShowIcon(side, on)
                                },
                                onDefaultApps = onDefaultApps,
                            )
                        }
                    }

                    SettingsSectionLabel("More")
                    SettingsGroup {
                        SettingsActionRow(
                            icon = Icons.Rounded.Block,
                            title = "Shared blocking",
                            trailingText = if (blockedRulesCount > 0) "$blockedRulesCount" else null,
                            position = CardPosition.TOP,
                            onClick = { showBlocked = true },
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.Palette,
                            title = "Replay welcome",
                            position = CardPosition.BOTTOM,
                            onClick = onReplayOnboarding,
                        )
                    }

                    SuiteFooter("Tring ${BuildConfig.VERSION_NAME}")
                }
            }
        },
        childContent = {
            BlockedScreen(onBack = { showBlocked = false })
        },
    )

    if (askUninstall) {
        AlertDialog(
            onDismissRequest = { askUninstall = false },
            title = { Text("Hide both icons?") },
            text = { Text("With both hidden there's no launcher icon left. Uninstall Tring instead?") },
            confirmButton = { TextButton(onClick = { askUninstall = false; onUninstall() }) { Text("Uninstall") } },
            dismissButton = { TextButton(onClick = { askUninstall = false }) { Text("Keep") } },
        )
    }
}

@Composable
private fun IconVisibilityCard(
    side: Side,
    sides: Sides,
    position: CardPosition,
    onShow: (Boolean) -> Unit,
    onDefaultApps: () -> Unit,
) {
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    val shown = sides.shown(side)
    val keeps = sides.keeps(side)
    var refused by remember(keeps) { mutableStateOf(false) }

    SettingsCard(position = position) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec()),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(side.name, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                    Text(
                        if (shown) "Shown" else "Hidden",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = shown,
                    onCheckedChange = { on ->
                        if (!on && keeps != null) {
                            haptics.play(Haptic.Tap)
                            refused = true
                        } else {
                            haptics.play(if (on) Haptic.ToggleOn else Haptic.ToggleOff)
                            onShow(on)
                        }
                    },
                )
            }
            if (refused && keeps != null) {
                Text(keeps, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                TextButton(onClick = { haptics.play(Haptic.Tap); onDefaultApps() }, contentPadding = PaddingValues(0.dp)) {
                    Text("Default apps")
                }
            }
        }
    }
}
