package io.github.jaswantk917.ghanti.ui.home

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import android.content.ClipboardManager
import io.github.jaswantk917.ghanti.data.LocalPictures
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.jaswantk917.ghanti.data.Contact
import io.github.jaswantk917.ghanti.data.Kind
import io.github.jaswantk917.ghanti.data.RecentRow
import io.github.jaswantk917.ghanti.data.SpecialCode
import io.github.jaswantk917.ghanti.data.T9
import io.github.jaswantk917.ghanti.signals.DeliveryRules
import io.github.jaswantk917.ghanti.ui.components.Avatar
import io.github.jaswantk917.ghanti.ui.components.Dialpad
import io.github.jaswantk917.ghanti.ui.components.pressMorph
import io.github.jaswantk917.ghanti.ui.util.Haptic
import io.github.jaswantk917.ghanti.ui.util.onLongPress
import io.github.jaswantk917.ghanti.ui.util.pressScale
import io.github.jaswantk917.ghanti.ui.util.rememberHaptics

private data class Match(val name: String?, val number: String, val photo: android.net.Uri?, val score: Int, val affinity: Double)

@Composable
fun KeypadSheet(
    initial: String,
    contacts: List<Contact>,
    recents: List<RecentRow>,
    onCall: (String) -> Unit,
    onSpecial: (SpecialCode) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberHaptics()
    val context = LocalContext.current
    var typed by rememberSaveable { mutableStateOf(initial) }
    val digits = typed.filter { it.isDigit() }
    val matches = remember(digits, contacts, recents) {
        if (digits.isEmpty()) emptyList()
        else {
            val now = System.currentTimeMillis()
            val calls = recents.flatMap { it.group.entries }.groupBy { DeliveryRules.last10(it.number) }
            fun affinity(starred: Boolean, number: String) = T9.affinity(starred, calls[DeliveryRules.last10(number)].orEmpty(), now)
            val people = contacts.flatMap { c -> c.numbers.map { Match(c.name, it.number, c.photo, T9.score(digits, c.name, it.number), affinity(c.starred, it.number)) } }
            val strangers = recents.filter { it.name == null }.map { Match(null, it.group.number, null, T9.score(digits, "", it.group.number), affinity(false, it.group.number)) }
            T9.rank(people + strangers, Match::score, Match::affinity)
                .distinctBy { DeliveryRules.last10(it.number) }
                .take(3)
        }
    }
    val lastDialled = remember(recents) { recents.firstOrNull { it.group.latest.kind == Kind.Outgoing }?.group?.number }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val motion = MaterialTheme.motionScheme
            LazyColumn(
                Modifier.fillMaxWidth().heightIn(min = 168.dp).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.Bottom,
                userScrollEnabled = false,
            ) {
                items(matches, key = { DeliveryRules.last10(it.number) }) { m ->
                    // as you type, a match that stays slides to its new place; new ones fade in where they land
                    Suggestion(
                        m,
                        Modifier.animateItem(fadeInSpec = motion.defaultEffectsSpec(), placementSpec = motion.defaultSpatialSpec(), fadeOutSpec = motion.fastEffectsSpec()),
                        onClick = { haptics.play(Haptic.Send); onCall(m.number) },
                    )
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(48.dp))
                // a long number eases down a size instead of snapping smaller on the fourteenth digit
                val long by animateFloatAsState(if (typed.length > 13) 1f else 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "long")
                Text(
                    typed.ifEmpty { " " },
                    style = easeSmaller(MaterialTheme.typography.displaySmall, MaterialTheme.typography.headlineMedium, long),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.StartEllipsis,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        // holding the number pastes whatever number is on the clipboard
                        .combinedClickable(onClick = {}, onLongClick = {
                            val clip = context.getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                            // pauses (,) and waits (;) carry an extension or menu choices after the number
                            val number = clip.filter { it.isDigit() || it in "+*#,;" }
                            if (number.isNotEmpty()) { haptics.play(Haptic.Copy); typed = number }
                        }),
                )
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    androidx.compose.animation.AnimatedVisibility(typed.isNotEmpty(), enter = scaleIn(), exit = scaleOut()) {
                        val interaction = remember { MutableInteractionSource() }
                        Box(
                            Modifier
                                .size(48.dp)
                                .pressScale(interaction, 0.85f)
                                .clip(RoundedCornerShape(24.dp))
                                // holding it clears everything
                                .onLongPress { haptics.play(Haptic.Delete); typed = "" }
                                .clickable(interactionSource = interaction, indication = null) { haptics.play(Haptic.Tap); typed = typed.dropLast(1) },
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.AutoMirrored.Rounded.Backspace, "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Dialpad(onKey = { key ->
                typed += key
                // codes act the moment the last key lands, only from keys pressed here: a number arriving from a link or the clipboard never fires one
                SpecialCode.parse(typed)?.let { code ->
                    haptics.play(Haptic.Arrive)
                    typed = ""
                    onSpecial(code)
                }
            })
            Spacer(Modifier.height(20.dp))
            val interaction = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .size(76.dp)
                    .pressScale(interaction, 0.9f)
                    .clip(pressMorph(MaterialShapes.Circle, MaterialShapes.Cookie9Sided, interaction))
                    .background(Color(0xFF1E8E3E))
                    .clickable(interactionSource = interaction, indication = null) {
                        when {
                            typed.isNotBlank() -> { haptics.play(Haptic.Send); onCall(typed) }
                            // like the iPhone: an empty pad brings back the last number you dialled
                            lastDialled != null -> { haptics.play(Haptic.Segment); typed = lastDialled }
                            else -> haptics.play(Haptic.Error)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Call, "Call", tint = Color.White, modifier = Modifier.size(32.dp)) }
        }
    }
}

@Composable
private fun Suggestion(m: Match, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .pressScale(interaction, 0.97f)
            .clip(RoundedCornerShape(20.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(m.name, m.photo, m.number, size = 40.dp, picture = if (m.name != null) LocalPictures.current.of(number = m.number) else null)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(m.name ?: m.number, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (m.name != null) Text(m.number, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Rounded.Call, null, tint = MaterialTheme.colorScheme.primary)
    }
}

/**
 * [big] eased toward [small] by [f], in size only: a whole-style blend throws when the two measure their spacing in
 * different units (one in em, one in sp), so the rest stays [big]'s until it's all the way to [small].
 */
internal fun easeSmaller(big: TextStyle, small: TextStyle, f: Float): TextStyle {
    if (f <= 0f) return big
    if (f >= 1f) return small
    fun blend(a: TextUnit, b: TextUnit): TextUnit =
        if (a.isSpecified && b.isSpecified && a.type == b.type) androidx.compose.ui.unit.lerp(a, b, f) else a
    return big.copy(fontSize = blend(big.fontSize, small.fontSize), lineHeight = blend(big.lineHeight, small.lineHeight))
}

