package io.github.jaswantk917.ghanti.ui.home

import io.github.jaswantk917.ghanti.ui.incall.Portrait
import io.github.jaswantk917.ghanti.ui.incall.Picks
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.layout.layout
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.border
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.Crossfade
import io.github.jaswantk917.ghanti.ui.util.clockTime
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.CallMissed
import androidx.compose.material.icons.rounded.CallReceived
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import android.content.ContentUris
import android.net.Uri
import android.provider.ContactsContract
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.WifiCalling3
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import io.github.jaswantk917.ghanti.data.Birthdays
import io.github.jaswantk917.ghanti.data.CallEntry
import io.github.jaswantk917.ghanti.data.Contact
import io.github.jaswantk917.ghanti.data.Kind
import io.github.jaswantk917.ghanti.data.RecentRow
import io.github.jaswantk917.ghanti.data.WhatsApp
import io.github.jaswantk917.ghanti.signals.DeliveryRules
import io.github.jaswantk917.ghanti.ui.incall.ArtColors
import io.github.jaswantk917.ghanti.ui.incall.CallArt
import io.github.jaswantk917.ghanti.ui.incall.CallPhotos
import io.github.jaswantk917.ghanti.ui.incall.MadeTop
import io.github.jaswantk917.ghanti.ui.incall.PhotoState
import io.github.jaswantk917.ghanti.ui.incall.PhotoTheme
import io.github.jaswantk917.ghanti.ui.util.Haptic
import io.github.jaswantk917.ghanti.ui.util.dayLabel
import io.github.jaswantk917.ghanti.ui.util.pressScale
import io.github.jaswantk917.ghanti.ui.util.rememberHaptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.MonthDay
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** what the card can do; each call button does just what it says, whatever "Call on WhatsApp" is set to */
interface ContactCardActions {
    fun phoneCall(number: String)
    fun message(number: String)
    fun copy(number: String)
    fun whatsApp(row: WhatsApp.Row)
    fun openInContacts(id: Long)
    fun setCallOnWhatsApp(numbers: List<String>, on: Boolean)
    fun setRecord(numbers: List<String>, on: Boolean)
    fun hideFace(number: String, hidden: Boolean)
    /** what they show with no photo: a Picks key, or null for their initial */
    fun setPicture(contactId: Long, key: String?) {}
}

/** their photo (null without one) and WhatsApp rows, read together so the card opens once, in its final colours */
private class CardLook(val photo: CallArt?, val whatsApp: WhatsApp.Reach?)

/**
 * A person, before their Contacts page: their picture blooming from a circle into the top of the
 * card, in their own colours, with how to reach them and what Tring does for them. Contacts is
 * one tap further, at the bottom.
 *
 * [recording]: the numbers that record by themselves, or null when Tring isn't recording chosen people.
 */
@Composable
fun ContactCard(
    contact: Contact,
    usual: String?,
    recents: List<RecentRow>,
    callOnWhatsApp: Set<String>,
    recording: Set<String>?,
    hiddenFaces: Set<String>,
    actions: ContactCardActions,
    onDismiss: () -> Unit,
    picture: String? = null,
    /** WhatsApp calls Tring started, for their history */
    elsewhere: List<CallEntry> = emptyList(),
) {
    val context = LocalContext.current
    // picked here, shown at once: the top and the card's colours change as you tap
    var pick by rememberSaveable(contact.id) { mutableStateOf(picture) }
    val look by produceState<CardLook?>(null, contact.id) {
        value = withContext(Dispatchers.IO) {
            val full = Uri.withAppendedPath(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contact.id), ContactsContract.Contacts.Photo.DISPLAY_PHOTO)
            val art = when (val read = CallPhotos.load(context, full)) {
                is PhotoState.Ready -> if (read.photo.sharp) CallArt.Photo(read.photo.image, read.photo.seed) else CallArt.Small(read.photo.image, read.photo.seed)
                else -> when (val small = contact.photo?.let { CallPhotos.load(context, it) }) {
                    is PhotoState.Ready -> CallArt.Small(small.photo.image, small.photo.seed)
                    else -> null
                }
            }
            CardLook(art, WhatsApp.forContact(context, contact.id, contact.usualNumber(usual)?.number))
        }
    }
    // a few milliseconds of reading: the tap's tick already answered it, and the card opens once, in its own colours
    val ready = look ?: return
    val art = ready.photo ?: Picks.art(pick, contact.name)
        ?: CallArt.Letter(contact.name.firstOrNull { it.isLetter() }?.uppercase(), ArtColors.forName(contact.name))
    PhotoTheme(art.seed) {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = null,
        ) {
            Card(
                contact, usual, ready, art, recents, elsewhere, callOnWhatsApp, recording, hiddenFaces, actions,
                // only someone with no photo of their own gets a picture picked for them
                pick = if (ready.photo == null) pick else NO_PICKING,
                onPick = { key -> pick = key; actions.setPicture(contact.id, key) },
            )
        }
    }
}

@Composable
private fun Card(
    contact: Contact,
    usual: String?,
    look: CardLook,
    art: CallArt,
    recents: List<RecentRow>,
    elsewhere: List<CallEntry>,
    callOnWhatsApp: Set<String>,
    recording: Set<String>?,
    hiddenFaces: Set<String>,
    actions: ContactCardActions,
    pick: String?,
    onPick: (String?) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val haptics = rememberHaptics()
    val keys = remember(contact) { contact.numbers.map { DeliveryRules.last10(it.number) } }
    val numbers = contact.numbers.map { it.number }
    val number = contact.usualNumber(usual)?.number ?: contact.numbers.firstOrNull()?.number
    // the picture blooms first; the words and buttons follow it in
    val bloom = remember { Animatable(0f) }
    val words = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { bloom.animateTo(1f, motion.slowSpatialSpec()) }
        launch { kotlinx.coroutines.delay(120); words.animateTo(1f, motion.slowSpatialSpec()) }
    }
    val today = LocalDate.now()
    val talk = remember(recents, elsewhere, keys) { CardLines.lastTalk((recents.flatMap { it.group.entries } + elsewhere).filter { DeliveryRules.last10(it.number) in keys }, System.currentTimeMillis()) }
    // every call with them, newest first, with the note you wrote on it
    val history = remember(recents, keys) {
        recents.filter { DeliveryRules.last10(it.group.number) in keys }
            .flatMap { row -> row.group.entries.map { it to row.memos[it.id]?.note?.takeIf(String::isNotBlank) } }
            .plus(elsewhere.filter { DeliveryRules.last10(it.number) in keys }.map { it to null })
            .sortedByDescending { it.first.date }
    }
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp
    LazyColumn(Modifier.fillMaxWidth(), contentPadding = PaddingValues(bottom = bottom)) {
        item(key = "bloom") { Bloom(art, bloom.value) }
        item(key = "card") { Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).graphicsLayer {
                alpha = words.value.coerceIn(0f, 1f)
                translationY = (1f - words.value) * 24.dp.toPx()
            },
        ) {
            Text(contact.name, style = MaterialTheme.typography.displaySmallEmphasized, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            contact.birthday?.let { birthday ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (Birthdays.isToday(birthday, today)) {
                        BirthdayCake(size = 22.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(CardLines.birthday(birthday, today), style = MaterialTheme.typography.titleSmall, color = scheme.tertiary)
                }
                Spacer(Modifier.height(2.dp))
            }
            if (talk != null) Text(talk, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            Spacer(Modifier.height(20.dp))

            if (number != null) {
                val voice = look.whatsApp?.voice
                val chat = look.whatsApp?.chat
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Way(Icons.Rounded.Call, "Call", strong = true, tall = true, index = 0) { haptics.play(Haptic.Send); actions.phoneCall(number) }
                    if (voice != null) Way(Icons.Rounded.WifiCalling3, "WhatsApp call", strong = false, tall = true, index = 1) { haptics.play(Haptic.Send); actions.whatsApp(voice) }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Way(Icons.Rounded.Sms, "Text", strong = false, tall = false, index = 2) { haptics.play(Haptic.Tap); actions.message(number) }
                    if (chat != null) Way(Icons.Rounded.Chat, "WhatsApp chat", strong = false, tall = false, index = 3) { haptics.play(Haptic.Tap); actions.whatsApp(chat) }
                }
            }

            // more than one number: each is a row; a tap calls that one, a long press copies it
            if (contact.numbers.size > 1) {
                Spacer(Modifier.height(20.dp))
                Group(contact.numbers.map { n -> { shape: RoundedCornerShape ->
                    val interaction = remember { MutableInteractionSource() }
                    Row(
                        Modifier.fillMaxWidth().clip(shape).background(scheme.surfaceContainerHigh)
                            .combinedClickable(
                                interactionSource = interaction, indication = null,
                                onClick = { haptics.play(Haptic.Send); actions.phoneCall(n.number) },
                                onLongClick = { haptics.play(Haptic.Copy); actions.copy(n.number) },
                            )
                            .pressScale(interaction, 0.98f)
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(n.number, style = MaterialTheme.typography.titleMedium)
                            Text(n.label, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                        }
                        // the one a quick tap on them calls
                        if (n.number == number) Icon(Icons.Rounded.FiberManualRecord, "Usual number", tint = scheme.primary, modifier = Modifier.size(10.dp))
                    }
                } })
            } else if (number != null) {
                Spacer(Modifier.height(14.dp))
                Text(
                    number,
                    style = MaterialTheme.typography.bodyLarge,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                        .combinedClickable(onClick = {}, onLongClick = { haptics.play(Haptic.Copy); actions.copy(number) })
                        .padding(vertical = 4.dp),
                )
            }

            // what Tring does for this person
            Spacer(Modifier.height(22.dp))
            Text("Tring for ${contact.name.substringBefore(' ')}", style = MaterialTheme.typography.titleSmall, color = scheme.primary)
            Spacer(Modifier.height(10.dp))
            val toggles = buildList<@Composable (RoundedCornerShape) -> Unit> {
                if (look.whatsApp?.voice != null) {
                    val on = keys.any { it in callOnWhatsApp }
                    add { shape -> Toggle(shape, Icons.Rounded.WifiCalling3, "Call on WhatsApp", "A tap on their face or call starts a WhatsApp call", on) { actions.setCallOnWhatsApp(numbers, !on) } }
                }
                if (recording != null) {
                    val on = keys.any { it in recording }
                    add { shape -> Toggle(shape, Icons.Rounded.FiberManualRecord, "Record their calls", null, on) { actions.setRecord(numbers, !on) } }
                }
                val suggested = keys.none { it in hiddenFaces }
                add { shape -> Toggle(shape, Icons.Rounded.Face, "Suggest above Recents", null, suggested) { numbers.forEach { actions.hideFace(it, suggested) } } }
            }
            Group(toggles)
            if (pick != NO_PICKING) {
                Spacer(Modifier.height(22.dp))
                Text("Picture", style = MaterialTheme.typography.titleSmall, color = scheme.primary)
                Spacer(Modifier.height(10.dp))
                Picker(contact, pick, onPick)
            }
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = { haptics.play(Haptic.Tap); actions.openInContacts(contact.id) }) {
                Icon(Icons.Rounded.OpenInNew, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Open in Contacts")
            }
        }
        }
        if (history.isNotEmpty()) {
            item(key = "history") {
                Text(
                    "History", style = MaterialTheme.typography.titleSmall, color = scheme.primary,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 6.dp),
                )
            }
            items(history, key = { it.first.id }) { (entry, note) -> HistoryRow(entry, note) }
        }
    }
}

/** one call with them: which way it went, when, how long, and its note */
@Composable
private fun HistoryRow(entry: CallEntry, note: String?) {
    val scheme = MaterialTheme.colorScheme
    val (icon, tint, what) = if (entry.whatsApp) Triple(Icons.Rounded.WifiCalling3, scheme.primary, "WhatsApp call") else when (entry.kind) {
        Kind.Outgoing -> Triple(Icons.Rounded.CallMade, scheme.primary, if (entry.durationSec > 0) CardLines.length(entry.durationSec) else "No answer")
        Kind.Incoming -> Triple(Icons.Rounded.CallReceived, scheme.primary, CardLines.length(entry.durationSec))
        Kind.Missed -> Triple(Icons.Rounded.CallMissed, scheme.error, "Missed")
        Kind.Declined -> Triple(Icons.Rounded.CallEnd, scheme.onSurfaceVariant, "Declined")
        Kind.Blocked -> Triple(Icons.Rounded.Block, scheme.onSurfaceVariant, "Blocked")
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp), verticalAlignment = Alignment.Top) {
        Icon(icon, null, tint = tint, modifier = Modifier.padding(top = 2.dp).size(18.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${dayLabel(entry.date)}, ${clockTime(entry.date)}", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text(what, style = MaterialTheme.typography.labelLarge, color = if (entry.kind == Kind.Missed) scheme.error else scheme.onSurfaceVariant)
            }
            if (note != null) Text(note, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** stands for "this card can't pick a picture": they have a photo of their own */
private const val NO_PICKING = "-"

/** their initial, the drawn portraits and the symbols, in a row running to the card's edges */
@Composable
private fun Picker(contact: Contact, pick: String?, onPick: (String?) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberHaptics()
    val choose = { key: String? -> if (key != pick) { haptics.play(Haptic.Segment); onPick(key) } }
    LazyRow(
        // out to the card's edges, past its side margins
        Modifier.layout { measurable, constraints ->
            val side = 24.dp.roundToPx()
            val placeable = measurable.measure(constraints.copy(maxWidth = constraints.maxWidth + side * 2))
            layout(constraints.maxWidth, placeable.height) { placeable.place(-side, 0) }
        },
        contentPadding = PaddingValues(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "initial") {
            Option("Their initial", pick == null, { choose(null) }) {
                Box(Modifier.fillMaxSize().background(scheme.primaryContainer), contentAlignment = Alignment.Center) {
                    Text(contact.name.firstOrNull { it.isLetter() }?.uppercase() ?: "?", style = MaterialTheme.typography.titleLarge, color = scheme.onPrimaryContainer)
                }
            }
        }
        items(Picks.keys, key = { it }) { key ->
            Option(if (key.startsWith("portrait:")) "Drawn portrait" else key.substringAfter(':').replaceFirstChar(Char::uppercase), pick == key, { choose(key) }) {
                when (val art = Picks.art(key, contact.name)) {
                    is CallArt.Portrait -> Portrait(art.index, Modifier.fillMaxSize())
                    is CallArt.Symbol -> Box(Modifier.fillMaxSize().background(scheme.secondaryContainer), contentAlignment = Alignment.Center) {
                        Icon(art.icon, null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(26.dp))
                    }
                    else -> Unit
                }
            }
        }
    }
}

/** one choice: picked, it grows a little and gets a ring */
@Composable
private fun Option(label: String, picked: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val ring by animateDpAsState(if (picked) 3.dp else 0.dp, motion.fastSpatialSpec(), label = "ring")
    val size by animateFloatAsState(if (picked) 1f else 0.9f, motion.fastSpatialSpec(), label = "size")
    Box(
        Modifier.size(64.dp)
            .graphicsLayer { scaleX = size; scaleY = size }
            .border(ring, scheme.primary, CircleShape)
            .padding(5.dp)
            .clip(CircleShape)
            .selectable(selected = picked, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = label },
    ) { content() }
}

/** the picture, from a circle in the middle to the full width of the card's top, fading into the card at its foot */
@Composable
private fun Bloom(art: CallArt, p: Float) {
    val page = MaterialTheme.colorScheme.surface
    BoxWithConstraints(Modifier.fillMaxWidth().height(BLOOM_HEIGHT)) {
        val f = p.coerceIn(0f, 1.05f)
        val width = lerp(START, maxWidth, f)
        val height = lerp(START, BLOOM_HEIGHT, f)
        val corner = lerp(START / 2, 32.dp, f.coerceIn(0f, 1f))
        Box(
            Modifier.align(Alignment.Center).size(width, height)
                .graphicsLayer { alpha = (p * 3f).coerceIn(0f, 1f) }
                .clip(RoundedCornerShape(bottomStart = corner, bottomEnd = corner, topStart = corner, topEnd = corner)),
        ) {
            Crossfade(art, animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(), label = "picture") { shown ->
                if (shown is CallArt.Photo) {
                    Image(shown.image, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    MadeTop(shown, scale = 1f, colour = 1f, moving = false)
                }
            }
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to page.copy(alpha = 0.9f * f.coerceIn(0f, 1f)))))
        }
    }
}

private val BLOOM_HEIGHT = 280.dp
private val START = 96.dp

/** a way to reach them; the two in a row share it, and each comes in a beat after the one before */
@Composable
private fun RowScope.Way(icon: ImageVector, label: String, strong: Boolean, tall: Boolean, index: Int, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val enter = remember { Animatable(0.85f) }
    val motion = MaterialTheme.motionScheme
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(160L + index * 50L)
        enter.animateTo(1f, motion.fastSpatialSpec())
    }
    Row(
        Modifier.weight(1f).heightIn(min = if (tall) 64.dp else 52.dp)
            .graphicsLayer { scaleX = enter.value; scaleY = enter.value }
            .pressScale(interaction, 0.94f)
            .clip(RoundedCornerShape(if (tall) 22.dp else 18.dp))
            .background(if (strong) scheme.primary else scheme.secondaryContainer)
            .combinedClickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        val tint = if (strong) scheme.onPrimary else scheme.onSecondaryContainer
        Icon(icon, null, tint = tint, modifier = Modifier.size(if (tall) 24.dp else 20.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, style = if (tall) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge, color = tint, maxLines = 1)
    }
}

/** rows joined into one rounded block: round at its ends, nearly square where they meet */
@Composable
private fun Group(rows: List<@Composable (RoundedCornerShape) -> Unit>) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        rows.forEachIndexed { i, row ->
            val top: Dp = if (i == 0) 20.dp else 4.dp
            val bottom: Dp = if (i == rows.lastIndex) 20.dp else 4.dp
            row(RoundedCornerShape(top, top, bottom, bottom))
        }
    }
}

@Composable
private fun Toggle(shape: RoundedCornerShape, icon: ImageVector, title: String, detail: String?, on: Boolean, onFlip: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberHaptics()
    val flip = { haptics.play(if (on) Haptic.ToggleOff else Haptic.ToggleOn); onFlip() }
    Row(
        Modifier.fillMaxWidth().clip(shape).background(scheme.surfaceContainerHigh)
            .combinedClickable(onClick = flip)
            .padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = scheme.primary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = on, onCheckedChange = { flip() })
    }
}

/** the card's lines, worded the way you'd say them */
object CardLines {
    private val dayMonth = DateTimeFormatter.ofPattern("d MMMM", Locale.ENGLISH)

    /** "Birthday today", "Birthday tomorrow", "Birthday · 12 March" */
    fun birthday(birthday: MonthDay, today: LocalDate): String = when {
        Birthdays.isToday(birthday, today) -> "Birthday today"
        Birthdays.isToday(birthday, today.plusDays(1)) -> "Birthday tomorrow"
        else -> "Birthday · ${birthday.atYear(2000).format(dayMonth)}"
    }

    /** the last time you two spoke, or tried to: "Talked yesterday · 12 min", "Missed their call today", "You called on Mon, 3 Nov" */
    fun lastTalk(entries: List<CallEntry>, now: Long, zone: ZoneId = ZoneId.systemDefault()): String? {
        val last = entries.maxByOrNull { it.date } ?: return null
        val day = Instant.ofEpochMilli(last.date).atZone(zone).toLocalDate()
        val days = ChronoUnit.DAYS.between(day, Instant.ofEpochMilli(now).atZone(zone).toLocalDate())
        val `when` = when (days) {
            0L -> "today"
            1L -> "yesterday"
            else -> "on ${dayLabel(last.date)}"
        }
        return when {
            last.whatsApp -> "Called on WhatsApp ${`when`}"
            last.durationSec > 0 -> "Talked ${`when`} · ${length(last.durationSec)}"
            last.kind == Kind.Missed -> "Missed their call ${`when`}"
            last.kind == Kind.Outgoing -> "You called ${`when`}, no answer"
            else -> "They called ${`when`}"
        }
    }

    fun length(seconds: Long) = when {
        seconds <= 0 -> "Not answered"
        seconds < 60 -> "under a minute"
        seconds < 3_600 -> "${seconds / 60} min"
        else -> "${seconds / 3_600} h ${(seconds % 3_600) / 60} min"
    }
}
