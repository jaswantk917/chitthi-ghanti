package io.github.jaswantk917.ghanti.ui.incall

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.jaswantk917.ghanti.incall.CallAssistClient
import io.github.jaswantk917.ghanti.incall.IvrAction
import io.github.jaswantk917.ghanti.ui.util.Haptic
import io.github.jaswantk917.ghanti.ui.util.pressScale
import io.github.jaswantk917.ghanti.ui.util.rememberHaptics

/**
 * Quiet entry chips shown beside "Add a note" on an active call:
 * - "Phone menu" appears for known public helplines (standalone) OR whenever live assist is ready.
 * - "Hold for me" appears only when live assist is ready.
 */
@Composable
internal fun AssistEntryChips(
    onIvr: () -> Unit,
    onHold: () -> Unit,
    showIvr: Boolean = true,
    showHold: Boolean = true,
) {
    val haptics = rememberHaptics()
    if (showIvr) {
        AssistTriggerChip(Icons.Rounded.Dialpad, "Phone menu") { haptics.play(Haptic.Tap); onIvr() }
    }
    if (showHold) {
        AssistTriggerChip(Icons.Rounded.HourglassTop, "Hold for me") { haptics.play(Haptic.Tap); onHold() }
    }
}

@Composable
private fun AssistTriggerChip(icon: ImageVector, label: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier
            .pressScale(interaction, 0.95f)
            .clip(RoundedCornerShape(20.dp))
            .background(scheme.surfaceContainerHigh)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = scheme.primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = scheme.onSurface, maxLines = 1)
    }
}

/**
 * Live active-call assistant card: switches smoothly between the IVR Menu Organizer and Hold for Me.
 */
@Composable
internal fun CallAssistCard(
    assist: CallAssistClient.Ui,
    onSelectOption: (Char) -> Unit,
    onSwitchToHold: () -> Unit,
    onReturnFromHold: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    maxHeight: Dp = Dp.Unspecified,
    onBack: () -> Unit = {},
    onVote: (Boolean) -> Unit = {},
) {
    val motion = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = assist.mode,
        transitionSpec = {
            (fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.defaultSpatialSpec(), initialScale = 0.95f)) togetherWith
                (fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 0.95f))
        },
        modifier = modifier.fillMaxWidth(),
        label = "assist-mode",
    ) { mode ->
        when (mode) {
            CallAssistClient.Mode.Ivr -> IvrMenuCard(assist, onSelectOption, onBack, onVote, onSwitchToHold, onClose, maxHeight)
            CallAssistClient.Mode.Hold -> HoldForMeCard(assist, onReturnFromHold)
            CallAssistClient.Mode.Off -> Spacer(Modifier.height(0.dp))
        }
    }
}

@Composable
private fun IvrMenuCard(
    assist: CallAssistClient.Ui,
    onSelectOption: (Char) -> Unit,
    onBack: () -> Unit,
    onVote: (Boolean) -> Unit,
    onSwitchToHold: () -> Unit,
    onClose: () -> Unit,
    maxHeight: Dp,
) {
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    val dark = io.github.jaswantk917.sheet.LocalDarkTheme.current
    val shape = RoundedCornerShape(26.dp)
    val surface = if (dark) scheme.surfaceContainerHigh else scheme.surfaceContainerLowest
    val allCached = assist.options.isNotEmpty() && assist.options.all { it.cached }
    val sizeMod = if (maxHeight != Dp.Unspecified) Modifier.heightIn(max = maxHeight) else Modifier
    val title = assist.helplineName.ifBlank { "Phone menu" }
    val explicitBackDigit = assist.options.firstOrNull { it.action == IvrAction.Back }?.digit

    Column(
        Modifier
            .fillMaxWidth()
            .then(sizeMod)
            .clip(shape)
            .background(surface)
            .border(1.dp, scheme.outlineVariant.copy(alpha = if (dark) 0.5f else 0.7f), shape)
            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Dialpad, null, tint = scheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (assist.path.isNotEmpty()) {
                Spacer(Modifier.width(6.dp))
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(scheme.surfaceContainerHighest)
                        .clickable(role = Role.Button) { haptics.play(Haptic.Tap); onBack() }
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (explicitBackDigit != null) {
                            "${assist.path.toList().joinToString(" › ")} · $explicitBackDigit"
                        } else {
                            assist.path.toList().joinToString(" › ")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            if (assist.available) {
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(scheme.secondaryContainer)
                        .clickable(role = Role.Button) { haptics.play(Haptic.Tap); onSwitchToHold() }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.HourglassTop, null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Hold for me", style = MaterialTheme.typography.labelMedium, color = scheme.onSecondaryContainer)
                }
            }
            IconButton(onClick = { haptics.play(Haptic.Tap); onClose() }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.Close, "Close menu", tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
        }

        // Highlighted shortcut to reach a live person
        val agentPath = assist.agentPath
        if (!agentPath.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            val directDigit = agentPath.singleOrNull()
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(scheme.tertiaryContainer)
                    .then(
                        if (directDigit != null) {
                            Modifier.clickable(role = Role.Button) { haptics.play(Haptic.Tap); onSelectOption(directDigit) }
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.SupportAgent, null, tint = scheme.onTertiaryContainer, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    "Agent: ${agentPath.toList().joinToString(" › ")}",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onTertiaryContainer,
                    maxLines = 1,
                )
            }
        }

        val statusLine = when {
            assist.awaitingInput -> "Paused while you enter digits"
            allCached && assist.liveConnected -> "Saved menu — listening for updates"
            allCached && !assist.liveConnected -> "Saved menu · ${confidenceLabel(assist.confidence)}"
            else -> null
        }

        if (statusLine != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 6.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    statusLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (allCached && !assist.liveConnected) {
                    Spacer(Modifier.width(8.dp))
                    if (assist.voted != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Check, null, tint = scheme.primary, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Thanks", style = MaterialTheme.typography.labelSmall, color = scheme.primary)
                        }
                    } else {
                        MiniFeedbackPill("Worked") { haptics.play(Haptic.ToggleOn); onVote(true) }
                        Spacer(Modifier.width(6.dp))
                        MiniFeedbackPill("Changed") { haptics.play(Haptic.Tap); onVote(false) }
                    }
                }
            }
        } else {
            Spacer(Modifier.height(8.dp))
        }

        if (assist.options.isNotEmpty()) {
            val scroll = rememberScrollState()
            Box(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                FlowRow(
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(scroll)
                        .padding(end = 4.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    assist.options.forEach { opt ->
                        IvrOptionChip(opt) {
                            haptics.play(Haptic.Tap)
                            onSelectOption(opt.digit)
                        }
                    }
                }
                if (scroll.canScrollForward) {
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(22.dp)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, surface))),
                    )
                }
            }
        } else {
            Text(
                if (assist.liveConnected) {
                    "Listening for menu options…"
                } else {
                    "No saved submenu at this step — tap Back or use Keypad"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )
        }

        if (assist.caption.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                assist.caption,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 4.dp),
            )
        }
    }
}

private fun confidenceLabel(confidence: Float): String = when {
    confidence >= 0.80f -> "High confidence"
    confidence >= 0.55f -> "Community menu"
    else -> "May have changed"
}

@Composable
private fun MiniFeedbackPill(label: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Text(
        label,
        style = MaterialTheme.typography.labelSmall,
        color = scheme.onSurfaceVariant,
        modifier = Modifier
            .clip(CircleShape)
            .background(scheme.surfaceContainerHighest)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
private fun IvrOptionChip(option: CallAssistClient.Option, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val isAgent = option.action == IvrAction.Agent
    val isNav = option.action == IvrAction.Back || option.action == IvrAction.Main || option.action == IvrAction.Repeat
    val bg = when {
        isAgent -> scheme.tertiaryContainer
        isNav -> scheme.surfaceContainerHighest
        option.cached -> scheme.surfaceContainerHigh
        else -> scheme.primaryContainer
    }
    val ink = when {
        isAgent -> scheme.onTertiaryContainer
        isNav -> scheme.onSurfaceVariant
        option.cached -> scheme.onSurface
        else -> scheme.onPrimaryContainer
    }
    val badgeBg = when {
        isAgent -> scheme.tertiary
        isNav -> scheme.outline.copy(alpha = 0.22f)
        option.cached -> scheme.surfaceContainerHighest
        else -> scheme.primary
    }
    val badgeInk = when {
        isAgent -> scheme.onTertiary
        isNav -> scheme.onSurfaceVariant
        option.cached -> scheme.onSurface
        else -> scheme.onPrimary
    }

    Row(
        Modifier
            .heightIn(min = 38.dp)
            .pressScale(interaction, 0.94f)
            .clip(CircleShape)
            .background(bg)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(start = 5.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(26.dp).clip(CircleShape).background(badgeBg),
            contentAlignment = Alignment.Center,
        ) {
            Text(option.digit.toString(), style = MaterialTheme.typography.labelLarge, color = badgeInk)
        }
        Spacer(Modifier.width(7.dp))
        Text(
            option.label,
            style = MaterialTheme.typography.labelLarge,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HoldForMeCard(
    assist: CallAssistClient.Ui,
    onReturn: () -> Unit,
) {
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    val dark = io.github.jaswantk917.sheet.LocalDarkTheme.current
    val ready = assist.holdStage == CallAssistClient.HoldStage.HumanReady
    val shape = RoundedCornerShape(28.dp)
    val surface = if (dark) scheme.surfaceContainerHigh else scheme.surfaceContainerLowest
    val accent = if (ready) (if (dark) Color(0xFF7BE89A) else AnswerGreen) else scheme.primary
    val accentInk = if (ready) (if (dark) Color(0xFF9DF2B0) else Color(0xFF136F2E)) else scheme.primary
    val pulse = rememberInfiniteTransition(label = "hold-pulse").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1_500, easing = LinearEasing)), label = "ring",
    )

    Box(Modifier.fillMaxWidth().clip(shape)) {
        Box(
            Modifier.matchParentSize()
                .background(surface)
                .then(
                    if (ready) {
                        Modifier
                            .background(Brush.verticalGradient(0f to AnswerGreen.copy(alpha = if (dark) 0.18f else 0.10f), 0.6f to Color.Transparent))
                            .spotlit(
                                shape = shape,
                                beam = if (dark) Color(0xFFA8F0B8) else AnswerGreen,
                                restingRim = AnswerGreen.copy(alpha = if (dark) 0.72f else 0.60f),
                            )
                    } else {
                        Modifier.border(1.5.dp, scheme.primary.copy(alpha = if (dark) 0.45f else 0.35f), shape)
                    },
                ),
        )
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(accent.copy(alpha = if (dark) 0.22f else 0.13f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(12.dp).drawBehind {
                            val p = pulse.value
                            drawCircle(accent.copy(alpha = 0.5f * (1f - p)), radius = size.minDimension * (0.28f + 0.34f * p))
                            drawCircle(accent, radius = size.minDimension * 0.28f)
                        },
                    )
                    Spacer(Modifier.width(7.dp))
                    val badgeText = when (assist.holdStage) {
                        CallAssistClient.HoldStage.HumanReady -> "Someone's on the line"
                        CallAssistClient.HoldStage.Music -> "Hold music"
                        CallAssistClient.HoldStage.Prompt -> "Recorded message"
                        CallAssistClient.HoldStage.Listening -> "Holding for you"
                    }
                    Text(badgeText, style = MaterialTheme.typography.labelLarge, color = accentInk, maxLines = 1)
                }
                Spacer(Modifier.weight(1f))
                Icon(
                    when (assist.holdStage) {
                        CallAssistClient.HoldStage.HumanReady -> Icons.Rounded.RecordVoiceOver
                        CallAssistClient.HoldStage.Music -> Icons.Rounded.MusicNote
                        else -> Icons.Rounded.HourglassTop
                    },
                    contentDescription = null,
                    tint = accentInk,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                if (ready) {
                    assist.caption.ifBlank { "A representative picked up — tap to unmute and talk" }
                } else {
                    "Mic muted · We'll alert you when a real person picks up"
                },
                style = if (ready) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                color = if (ready) scheme.onSurface else scheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!ready && assist.caption.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "\"${assist.caption}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(14.dp))
            val interaction = remember { MutableInteractionSource() }
            val bob = if (ready) {
                rememberInfiniteTransition(label = "return-bob").animateFloat(0f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "bob").value
            } else 0f
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .pressScale(interaction, 0.96f)
                    .clip(CircleShape)
                    .background(if (ready) AnswerGreen else scheme.primaryContainer)
                    .clickable(interactionSource = interaction, indication = null, role = Role.Button) {
                        haptics.play(if (ready) Haptic.Success else Haptic.Tap)
                        onReturn()
                    },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.Call,
                    contentDescription = null,
                    tint = if (ready) Color.White else scheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp).graphicsLayer { translationY = -2.dp.toPx() * bob },
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Return to call",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (ready) Color.White else scheme.onPrimaryContainer,
                )
            }
        }
    }
}
