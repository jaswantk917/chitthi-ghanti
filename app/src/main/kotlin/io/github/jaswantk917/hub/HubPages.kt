package io.github.jaswantk917.hub

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ScheduleSend
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoCameraFront
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.jaswantk917.block.BlockedScreen
import io.github.jaswantk917.chitthi.BuildConfig
import io.github.jaswantk917.chitthi.ai.NanoStatus
import io.github.jaswantk917.chitthi.ui.util.Haptic
import io.github.jaswantk917.chitthi.ui.util.rememberHaptics
import io.github.jaswantk917.ghanti.data.CallStyle
import io.github.jaswantk917.sheet.CardPosition
import io.github.jaswantk917.sheet.NestedDepthPushHost
import io.github.jaswantk917.sheet.SecondaryPageTopBar
import io.github.jaswantk917.sheet.SettingsActionRow
import io.github.jaswantk917.sheet.SettingsCard
import io.github.jaswantk917.sheet.SettingsGroup
import io.github.jaswantk917.sheet.SettingsSectionLabel
import io.github.jaswantk917.sheet.SheetColumn
import io.github.jaswantk917.sheet.SuiteFooter
import io.github.jaswantk917.sheet.cardPosition

internal data class HubFeaturesState(
    val sides: Sides,
    val readsNotifications: Boolean,
    val callStyle: CallStyle,
    val silenceUnknown: Boolean,
    val otpDeleteAfterMinutes: Int,
    val nanoStatus: NanoStatus,
    val hasRecorder: Boolean,
    val blockedRulesCount: Int,
    val blurEnabled: Boolean,
)

@Composable
internal fun HubFeaturesPage(
    state: HubFeaturesState,
    onToggleCallStyle: () -> Unit,
    onToggleSilenceUnknown: () -> Unit,
    onAskScreening: () -> Unit,
    onAllowNotifications: () -> Unit,
    onCycleOtpDelete: () -> Unit,
    onOpenSide: (Side) -> Unit,
    onReplayOnboarding: () -> Unit,
    onBack: () -> Unit,
) {
    var showBlocked by remember { mutableStateOf(false) }

    NestedDepthPushHost(
        visible = showBlocked,
        onDismissRequest = { showBlocked = false },
        blurEnabled = state.blurEnabled,
        parentContent = { parentModifier ->
            Column(
                modifier = parentModifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                SecondaryPageTopBar(
                    title = "Features",
                    subtitle = "Tap any feature to configure",
                    onNavigateUp = onBack,
                )
                SheetColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp)) {
                    SettingsSectionLabel("Ghanti · Calls")
                    SettingsGroup {
                        SettingsActionRow(
                            icon = Icons.Rounded.PhotoCameraFront,
                            title = "Call screen style",
                            subtitle = "Full-bleed contact photos or calm classic layout",
                            trailingText = if (state.callStyle == CallStyle.Photo) "Photo" else "Classic",
                            position = cardPosition(0, 5),
                            onClick = onToggleCallStyle,
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.NotificationsOff,
                            title = "Silence unknown callers",
                            subtitle = if (state.sides.screening) "Strangers ring silently; contacts ring normally" else "Requires Caller ID & spam role",
                            trailingText = when {
                                !state.sides.screening -> "Enable"
                                state.silenceUnknown -> "On"
                                else -> "Off"
                            },
                            position = cardPosition(1, 5),
                            onClick = if (state.sides.screening) onToggleSilenceUnknown else onAskScreening,
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.DeliveryDining,
                            title = "Delivery & ride ring-through",
                            subtitle = "Swiggy, Zomato, Uber & Zepto ring even when silenced",
                            trailingText = if (state.readsNotifications) "Active" else "Enable",
                            position = cardPosition(2, 5),
                            onClick = onAllowNotifications,
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.EditNote,
                            title = "Call notes & birthday hats",
                            subtitle = "Attach private call memos & festive contact caps",
                            trailingText = "Ghanti",
                            position = cardPosition(3, 5),
                            onClick = { onOpenSide(Side.Ghanti) },
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.FiberManualRecord,
                            title = "Call recording & assist",
                            subtitle = if (state.hasRecorder) "Tring Recorder connected for per-contact rules" else "Optional Tring Recorder add-on + IVR assist",
                            trailingText = if (state.hasRecorder) "Ready" else "Ghanti",
                            position = cardPosition(4, 5),
                            onClick = { onOpenSide(Side.Ghanti) },
                        )
                    }

                    SettingsSectionLabel("Chitthi · Messages")
                    SettingsGroup {
                        SettingsActionRow(
                            icon = Icons.Rounded.Inbox,
                            title = "Auto-sorted inbox",
                            subtitle = "Codes & banks up top, people separate, promos tucked away",
                            trailingText = if (state.sides.sms) "Active" else "Chitthi",
                            position = cardPosition(0, 4),
                            onClick = { onOpenSide(Side.Chitthi) },
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.DeleteSweep,
                            title = "Auto-delete old OTPs",
                            subtitle = "Tap to cycle automatic expiry for verification codes",
                            trailingText = otpWindowLabel(state.otpDeleteAfterMinutes),
                            position = cardPosition(1, 4),
                            onClick = onCycleOtpDelete,
                        )
                        SettingsActionRow(
                            icon = Icons.AutoMirrored.Rounded.ScheduleSend,
                            title = "Send later",
                            subtitle = "Long-press Send in any thread to schedule a message",
                            trailingText = "Chitthi",
                            position = cardPosition(2, 4),
                            onClick = { onOpenSide(Side.Chitthi) },
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "On-device Gemini Nano",
                            subtitle = "Smart sorting & reply chips without leaving your phone",
                            trailingText = when (state.nanoStatus) {
                                NanoStatus.Ready -> "Ready"
                                NanoStatus.Downloading -> "Downloading"
                                NanoStatus.Checking -> "Checking"
                                NanoStatus.Unavailable -> "Rule-based"
                            },
                            position = cardPosition(3, 4),
                            onClick = { onOpenSide(Side.Chitthi) },
                        )
                    }

                    SettingsSectionLabel("Together")
                    SettingsGroup {
                        SettingsActionRow(
                            icon = Icons.Rounded.Block,
                            title = "Shared blocking",
                            subtitle = "Rules & numbers block both calls and SMS",
                            trailingText = if (state.blockedRulesCount > 0) "${state.blockedRulesCount} rules" else "Manage",
                            position = CardPosition.TOP,
                            onClick = { showBlocked = true },
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.Palette,
                            title = "Look & welcome setup",
                            subtitle = "Replay theme, call screen & permissions walkthrough",
                            trailingText = "Replay",
                            position = CardPosition.BOTTOM,
                            onClick = onReplayOnboarding,
                        )
                    }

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
                            title = "Ghanti · Phone app",
                            subtitle = if (sides.phone) "Handling your calls" else "Tap to set as default dialer",
                            trailingText = if (sides.phone) "Active" else "Set",
                            position = cardPosition(0, 4),
                            onClick = if (sides.phone) onDefaultApps else onAskPhoneApp,
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.Sms,
                            title = "Chitthi · SMS app",
                            subtitle = if (sides.sms) "Handling your messages" else "Tap to set as default SMS app",
                            trailingText = if (sides.sms) "Active" else "Set",
                            position = cardPosition(1, 4),
                            onClick = if (sides.sms) onDefaultApps else onAskSmsApp,
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.Shield,
                            title = "Caller ID & screening",
                            subtitle = if (sides.screening) "Screening incoming calls" else "Tap to enable spam & stranger screening",
                            trailingText = if (sides.screening) "Active" else "Enable",
                            position = cardPosition(2, 4),
                            onClick = if (sides.screening) onDefaultApps else onAskScreening,
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.SettingsApplications,
                            title = "Android default apps",
                            subtitle = "Switch phone, SMS, or caller ID in system settings",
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
                            subtitle = "Calls and SMS blocked on this device",
                            trailingText = if (blockedRulesCount > 0) "$blockedRulesCount rules" else null,
                            position = CardPosition.TOP,
                            onClick = { showBlocked = true },
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.Palette,
                            title = "Replay welcome setup",
                            subtitle = "Revisit theme, call screen & permissions",
                            position = CardPosition.BOTTOM,
                            onClick = onReplayOnboarding,
                        )
                    }

                    SuiteFooter("Tring ${BuildConfig.VERSION_NAME} · On-device · Open source")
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
                        if (shown) "Shown on home screen" else "Hidden from home screen",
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
