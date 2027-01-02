package io.github.jaswantk917.chitthi.ui.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import io.github.jaswantk917.block.BlockedScreen
import io.github.jaswantk917.chitthi.BuildConfig
import io.github.jaswantk917.chitthi.ai.NanoStatus
import io.github.jaswantk917.chitthi.data.Settings
import io.github.jaswantk917.chitthi.ui.theme.Palette
import io.github.jaswantk917.chitthi.ui.theme.colorScheme
import io.github.jaswantk917.chitthi.ui.util.Haptic
import io.github.jaswantk917.chitthi.ui.util.rememberHaptics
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

private val deleteChoices = listOf(0 to "Never", 15 to "15 min", 60 to "1 hr", 1440 to "1 day")
private const val REPO_URL = "https://github.com/jaswantk917/chitthi-ghanti"

/**
 * Chitthi Settings secondary page following the suite-standard M3 Expressive grammar (Samay v0.2.5,
 * Tring, Tring++): pinned [SecondaryPageTopBar], segmented `24 dp / 4 dp` card stacks, visual-first
 * Look hero card, inline-expanding choice pills, and a ColorOS-smooth Level-2 [NestedDepthPushHost]
 * into [BlockedScreen] with 1:1 Predictive Back.
 */
@Composable
fun SettingsSheet(
    settings: Settings,
    isDefault: Boolean,
    nanoStatus: NanoStatus,
    onChange: ((Settings) -> Settings) -> Unit,
    onMakeDefault: () -> Unit,
    /** how many old codes a choice would delete right now */
    countExpired: suspend (Int) -> Int,
    onOpenBlocked: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    var confirm by remember { mutableStateOf<Pair<Int, Int>?>(null) }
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
                SheetColumn(
                    Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
                ) {
                    LookSection(
                        settings = settings,
                        expanded = expandedKey == "font",
                        onToggleFont = { toggle("font") },
                        onChange = onChange,
                    )
                    MessagesSection(
                        settings = settings,
                        isDefault = isDefault,
                        expandedKey = expandedKey,
                        onToggleExpand = ::toggle,
                        onMakeDefault = onMakeDefault,
                        onChange = onChange,
                        onPickDeleteAfter = { minutes ->
                            if (minutes == 0) {
                                onChange { it.copy(otpDeleteAfterMinutes = 0) }
                                expandedKey = null
                            } else {
                                scope.launch { confirm = minutes to countExpired(minutes) }
                            }
                        },
                    )
                    InboxSection(settings, nanoStatus, onChange)
                    MoreSection(onOpenBlocked = onOpenBlocked ?: { showBlocked = true })
                    SuiteFooter("Tring ${BuildConfig.VERSION_NAME} · On-device · Open source")
                }
            }
        },
        childContent = {
            BlockedScreen(onBack = { showBlocked = false })
        },
    )

    confirm?.let { (minutes, count) ->
        val label = deleteChoices.first { it.first == minutes }.second
        AlertDialog(
            onDismissRequest = { confirm = null },
            icon = { Icon(Icons.Rounded.DeleteSweep, null) },
            title = { Text("Delete codes after $label?") },
            text = {
                Text(
                    if (count == 0) "Nothing to delete yet. From now on, codes from businesses go away once they're $label old."
                    else "$count old code messages go now, and new ones once they're $label old. Messages from people are never touched."
                )
            },
            confirmButton = {
                Button(onClick = {
                    haptics.play(Haptic.Success)
                    onChange { it.copy(otpDeleteAfterMinutes = minutes) }
                    confirm = null
                    expandedKey = null
                }) { Text(if (count == 0) "Turn on" else "Delete $count") }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Cancel") } },
        )
    }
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
private fun MessagesSection(
    settings: Settings,
    isDefault: Boolean,
    expandedKey: String?,
    onToggleExpand: (String) -> Unit,
    onMakeDefault: () -> Unit,
    onChange: ((Settings) -> Settings) -> Unit,
    onPickDeleteAfter: (Int) -> Unit,
) {
    val offset = if (!isDefault) 1 else 0
    val total = offset + 3

    SettingsSectionLabel("Messages")
    SettingsGroup {
        if (!isDefault) {
            SettingsActionRow(
                icon = Icons.Rounded.Sms,
                title = "Default SMS app",
                subtitle = "Reading only",
                trailingText = "Switch",
                position = cardPosition(0, total),
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                badgeColor = MaterialTheme.colorScheme.tertiary,
                badgeIconColor = MaterialTheme.colorScheme.onTertiary,
                onClick = onMakeDefault,
            )
        }

        SettingsSwitchRow(
            icon = Icons.Rounded.ContentCopy,
            title = "Auto-copy codes",
            checked = settings.otpAutoCopy,
            position = cardPosition(offset, total),
            onChange = { on -> onChange { it.copy(otpAutoCopy = on) } },
        )

        SettingsChoiceRow(
            icon = Icons.Rounded.DeleteSweep,
            title = "Delete old codes",
            subtitle = if (!isDefault) "Needs default SMS app" else null,
            selected = settings.otpDeleteAfterMinutes,
            options = deleteChoices.map { it.first },
            valueLabel = { mins -> deleteChoices.firstOrNull { it.first == mins }?.second ?: "Never" },
            expanded = expandedKey == "otpDelete",
            enabled = isDefault,
            position = cardPosition(offset + 1, total),
            onToggleExpand = { onToggleExpand("otpDelete") },
            onSelect = onPickDeleteAfter,
        )

        SettingsSwitchRow(
            icon = Icons.Rounded.NotificationsOff,
            title = "Notify for promos",
            checked = settings.promoNotifications,
            position = cardPosition(offset + 2, total),
            onChange = { on -> onChange { it.copy(promoNotifications = on) } },
        )
    }
}

@Composable
private fun InboxSection(
    settings: Settings,
    nanoStatus: NanoStatus,
    onChange: ((Settings) -> Settings) -> Unit,
) {
    val showPersonalFirst = !settings.mergePersonal
    val showNano = nanoStatus == NanoStatus.Ready || nanoStatus == NanoStatus.Downloading
    val total = 1 + (if (showPersonalFirst) 1 else 0) + (if (showNano) 1 else 0)
    val mergePos = cardPosition(0, total)
    val personalFirstPos = cardPosition(1, total)
    val nanoPos = cardPosition(if (showPersonalFirst) 2 else 1, total)

    SettingsSectionLabel("Inbox")
    SettingsGroup {
        SettingsSwitchRow(
            icon = Icons.Rounded.Inbox,
            title = "Personal in Important",
            checked = settings.mergePersonal,
            position = mergePos,
            onChange = { on -> onChange { it.copy(mergePersonal = on) } },
        )

        if (showPersonalFirst) {
            SettingsSwitchRow(
                icon = Icons.Rounded.SwapHoriz,
                title = "Personal tab first",
                checked = settings.personalFirst,
                position = personalFirstPos,
                onChange = { on -> onChange { it.copy(personalFirst = on) } },
            )
        }

        if (showNano) {
            SettingsSwitchRow(
                icon = Icons.Rounded.AutoAwesome,
                title = "Gemini Nano",
                subtitle = if (nanoStatus == NanoStatus.Downloading) "Downloading model…" else null,
                checked = settings.useNano,
                position = nanoPos,
                onChange = { on -> onChange { it.copy(useNano = on) } },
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
