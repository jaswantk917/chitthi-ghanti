package io.github.jaswantk917.ghanti.ui.home

import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.material3.LoadingIndicator
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.jaswantk917.ghanti.data.FullPhotos
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.semantics.heading
import kotlinx.coroutines.flow.first
import kotlin.coroutines.coroutineContext
import androidx.compose.ui.MotionDurationScale
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.DisposableEffect
import androidx.compose.material3.SheetValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import io.github.jaswantk917.ghanti.ui.util.motionDelay
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.animation.core.animate
import io.github.jaswantk917.ghanti.ui.util.landing
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButton
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.CompositingStrategy
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.unit.Density
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.foundation.shape.GenericShape
import android.widget.Toast
import io.github.jaswantk917.ghanti.data.CallRecording
import io.github.jaswantk917.ghanti.ui.components.Avatar
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.lazy.rememberLazyListState
import io.github.jaswantk917.ghanti.ui.components.PhotoCap
import androidx.compose.runtime.rememberCoroutineScope
import coil.compose.AsyncImage
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.clickable
import android.content.Context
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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import io.github.jaswantk917.ghanti.data.IgnoreRule
import io.github.jaswantk917.ghanti.data.IgnoreRules
import io.github.jaswantk917.ghanti.ui.components.springPick
import java.time.DayOfWeek
import java.time.format.TextStyle
import io.github.jaswantk917.ghanti.ui.util.clockTime
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.CallMissed
import androidx.compose.material.icons.rounded.CallReceived
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyColumn
import android.content.ContentUris
import android.net.Uri
import android.provider.ContactsContract
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.WifiCalling3
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import io.github.jaswantk917.ghanti.ui.components.stateMorph
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import io.github.jaswantk917.ghanti.data.RecordChoice
import io.github.jaswantk917.ghanti.data.RecordRule
import io.github.jaswantk917.ghanti.ui.components.SpringSegments
import io.github.jaswantk917.ghanti.ui.incall.PhotoTheme
import io.github.jaswantk917.ghanti.ui.util.Haptic
import io.github.jaswantk917.ghanti.ui.util.LocalBlur
import io.github.jaswantk917.ghanti.ui.util.dayLabel
import io.github.jaswantk917.ghanti.ui.util.edgeBlur
import io.github.jaswantk917.ghanti.ui.util.pressScale
import io.github.jaswantk917.ghanti.ui.util.rememberHaptics
import io.github.jaswantk917.sheet.CardPosition
import io.github.jaswantk917.sheet.SettingsActionRow
import io.github.jaswantk917.sheet.SettingsCard
import io.github.jaswantk917.sheet.SettingsChoiceRow
import io.github.jaswantk917.sheet.SettingsGroup
import io.github.jaswantk917.sheet.SettingsSectionLabel
import io.github.jaswantk917.sheet.SettingsSwitchRow
import io.github.jaswantk917.sheet.cardPosition
import io.github.jaswantk917.sheet.cardShape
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
    /** null: their calls follow the setting again */
    fun setRecordRule(numbers: List<String>, rule: RecordRule?)
    /** null: their calls ring as usual again */
    fun setIgnoreRule(numbers: List<String>, rule: IgnoreRule?) {}
    fun hideFace(number: String, hidden: Boolean)
    /** what they show with no photo: a Picks key, or null for their initial */
    fun setPicture(contactId: Long, key: String?) {}
    /** star or unstar this contact in Android Contacts */
    fun setStarred(contactId: Long, starred: Boolean) {}
    /** remove a single call log entry from history */
    fun deleteCall(callId: Long) {}
}

/** their photo (null without one) and WhatsApp rows, read together so the card opens once, in its final colours */
private class CardLook(val photo: CallArt?, val whatsApp: WhatsApp.Reach?, val texts: List<CardText> = emptyList(), val framed: CallArt? = null)

/** a photo you framed for them, read as a picture the way their own photo would be */
private suspend fun framedArt(context: Context, key: String?): CallArt? = Picks.photoUri(context, key)?.let { uri ->
    when (val read = CallPhotos.load(context, uri)) {
        is PhotoState.Ready -> if (read.photo.sharp) CallArt.Photo(read.photo.image, read.photo.seed) else CallArt.Small(read.photo.image, read.photo.seed)
        else -> null
    }
}

/**
 * A person, before their Contacts page: their picture blooming from a circle into the top of the
 * card, in their own colours, with how to reach them and what Tring does for them. Contacts is
 * one tap further, at the bottom.
 *
 * [record]: everyone's record rules and the setting, or null without Tring++ (then there's nothing to choose).
 */
@Composable
fun ContactCard(
    contact: Contact,
    usual: String?,
    recents: List<RecentRow>,
    callOnWhatsApp: Set<String>,
    record: RecordChoice?,
    hiddenFaces: Set<String>,
    actions: ContactCardActions,
    onDismiss: () -> Unit,
    picture: String? = null,
    /** WhatsApp calls Tring started, for their history */
    elsewhere: List<CallEntry> = emptyList(),
    /** your last few texts with them */
    texts: (Context, List<String>) -> List<CardText> = CardTexts::load,
    /** per-person call ignore rules, keyed by last 10 digits */
    ignoreRules: Map<String, IgnoreRule> = emptyMap(),
) {
    key(contact.id) {
        ContactCardBody(
            contact, usual, recents, callOnWhatsApp, record, hiddenFaces, actions, onDismiss,
            picture, elsewhere, texts, ignoreRules,
        )
    }
}

@Composable
private fun ContactCardBody(
    contact: Contact,
    usual: String?,
    recents: List<RecentRow>,
    callOnWhatsApp: Set<String>,
    record: RecordChoice?,
    hiddenFaces: Set<String>,
    actions: ContactCardActions,
    onDismiss: () -> Unit,
    picture: String?,
    elsewhere: List<CallEntry>,
    texts: (Context, List<String>) -> List<CardText>,
    ignoreRules: Map<String, IgnoreRule>,
) {
    val context = LocalContext.current
    // the face you tapped to open this, if you did: its picture grows into the card's top
    val origin = remember(contact.id) { CardOrigin.take() }
    // picked here, shown at once: the top and the card's colours change as you tap
    var pick by rememberSaveable(contact.id) { mutableStateOf(picture) }
    val look by produceState<CardLook?>(null, contact.id) {
        value = withContext(Dispatchers.IO) {
            coroutineScope {
                val full = Uri.withAppendedPath(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contact.id), ContactsContract.Contacts.Photo.DISPLAY_PHOTO)
                val artJob = async {
                    when (val read = CallPhotos.load(context, full)) {
                        is PhotoState.Ready -> if (read.photo.sharp) CallArt.Photo(read.photo.image, read.photo.seed) else CallArt.Small(read.photo.image, read.photo.seed)
                        else -> when (val small = contact.photo?.let { CallPhotos.load(context, it) }) {
                            is PhotoState.Ready -> CallArt.Small(small.photo.image, small.photo.seed)
                            else -> null
                        }
                    }
                }
                val waJob = async { WhatsApp.forContact(context, contact.id, contact.usualNumber(usual)?.number) }
                val textsJob = async { texts(context, contact.numbers.map { it.number }) }
                val framedJob = async { framedArt(context, picture) }
                CardLook(artJob.await(), waJob.await(), textsJob.await(), framedJob.await())
            }
        }
    }
    // If loading takes longer than a brief beat (decoding a big photo or querying texts), show an
    // M3 Expressive loading pill instead of leaving the screen looking frozen.
    val ready = look
    if (ready == null) {
        CardLoadingOverlay(onDismiss = onDismiss)
        return
    }
    var syncedPhoto by remember(contact.id) { mutableStateOf<CallArt.Photo?>(null) }
    var fetchingFullPhoto by remember(contact.id) { mutableStateOf(false) }
    val effectivePhoto = syncedPhoto ?: ready.photo
    // their own sharp photo always wins; a photo you framed beats a small one of theirs; drawn picks only stand in for none
    val ownSharp = effectivePhoto is CallArt.Photo
    // When a contact currently only has a small thumbnail, ask Play services for their high-res photo
    // right away and upgrade the hero seamlessly if it arrives while the card is open.
    LaunchedEffect(contact.id, ready.photo is CallArt.Small) {
        if (ready.photo !is CallArt.Small) return@LaunchedEffect
        val asked = withContext(Dispatchers.IO) { FullPhotos.askForContact(context, contact.id) }
        if (!asked) return@LaunchedEffect
        fetchingFullPhoto = true
        val full = Uri.withAppendedPath(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contact.id), ContactsContract.Contacts.Photo.DISPLAY_PHOTO)
        val ticks = Channel<Unit>(Channel.CONFLATED)
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { ticks.trySend(Unit) }
        }
        val resolver = context.contentResolver
        runCatching { resolver.registerContentObserver(ContactsContract.Contacts.CONTENT_URI, true, observer) }
        try {
            val deadline = System.currentTimeMillis() + 6_000L
            while (System.currentTimeMillis() < deadline) {
                val read = CallPhotos.reload(context, full)
                if (read is PhotoState.Ready && read.photo.sharp) {
                    syncedPhoto = CallArt.Photo(read.photo.image, read.photo.seed)
                    break
                }
                withTimeoutOrNull(900L) { ticks.receive() }
            }
        } finally {
            runCatching { resolver.unregisterContentObserver(observer) }
            fetchingFullPhoto = false
        }
    }
    var framed by remember(contact.id) { mutableStateOf(ready.framed) }
    LaunchedEffect(pick, ownSharp) {
        framed = if (Picks.isPhoto(pick)) withContext(Dispatchers.IO) { framedArt(context, pick) } else null
        // a contact that's since got a sharp photo of their own doesn't need the framed one
        if (ownSharp && Picks.isPhoto(pick)) { pick = null; actions.setPicture(contact.id, null) }
    }
    val art = when {
        ownSharp -> effectivePhoto
        framed != null && Picks.isPhoto(pick) -> framed
        effectivePhoto != null -> effectivePhoto
        else -> Picks.art(pick, contact.name)
    } ?: CallArt.Letter(contact.name.firstOrNull { it.isLetter() }?.uppercase(), ArtColors.forName(contact.name))
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val trip = remember(contact.id) { origin?.let { CardTrip(it.key, it.rect, it::liveRect) } }
    val motion = MaterialTheme.motionScheme
    val going = rememberCoroutineScope()
    var sheetUp by remember(contact.id) { mutableStateOf(true) }
    var flownOut by remember(contact.id) { mutableStateOf(false) }
    var dismissing by remember(contact.id) { mutableStateOf(false) }
    if (trip != null) {
        trip.offset = { runCatching { sheet.requireOffset() }.getOrDefault(Float.NaN) }
        trip.near = with(LocalDensity.current) { 14.dp.toPx() }
        trip.inset = WindowInsets.safeDrawing.getTop(LocalDensity.current).toFloat()
        LaunchedEffect(trip) {
            trip.flyIn(motion.slowSpatialSpec())
        }
        // where the card rests when it's up: where it comes to a stop, open, with no finger on it. It springs up past
        // there as it opens, so not the highest it's been. Down from where it rests, the picture heads for the face
        LaunchedEffect(trip) {
            snapshotFlow { Triple(trip.offset(), trip.held, sheet.currentValue == SheetValue.Expanded && sheet.targetValue == SheetValue.Expanded) }
                .collectLatest { (now, held, up) ->
                    if (now.isNaN() || held || !up) return@collectLatest
                    // still for a moment: a spring passing the top of its swing is still for less than a frame
                    delay(150)
                    trip.rested(now)
                }
        }
        // let go of, where its picture is each frame of the sheet's own slide, for how fast it's going if it goes
        LaunchedEffect(trip) {
            snapshotFlow { !trip.letGoAt.isNaN() && !trip.held && trip.leg != CardTrip.Leg.Home }.collectLatest { on ->
                trip.unsample()
                if (on) while (true) withFrameNanos { trip.sample(it) }
            }
        }
        // the card's going for good (Back, a tap on the dim, let go on its way down): the picture flies home into the
        // face, and the face shows again once it's there. Caught on its way down, the card takes it back
        LaunchedEffect(trip) {
            snapshotFlow { sheet.targetValue }.first { it == SheetValue.Expanded }
            // let go of part way down, it's going once it goes on down: the sheet says it's closing only once it's past
            // half way, by when the card's well on its way
            snapshotFlow {
                val closing = sheet.targetValue == SheetValue.Hidden
                val dismiss = closing || (!trip.held && trip.falling())
                // once committed to Hidden or the sheet is already closing, a stray brush must not freeze the flight
                dismiss to (trip.held && !closing && sheetUp)
            }.collectLatest { (dismiss, held) ->
                if (held) return@collectLatest
                if (dismiss) {
                    // let go of on its way down, it sets off as fast as the sheet was moving (capped so an extreme flick
                    // never shoots the photo off the bottom of the screen); left already captures this frame's position
                    val raw = if (trip.letGoAt.isNaN()) Offset.Zero else trip.speed(coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f)
                    val speed = raw.getDistance()
                    val thrown = if (speed > 9_000f) raw * (9_000f / speed) else raw
                    trip.flyHome(motion.defaultSpatialSpec(), thrown, Offset.Zero)
                    trip.finishHome(sheetGone = { !sheetUp })
                } else if (trip.leg == CardTrip.Leg.Home) {
                    CardOrigin.leave(trip.key)
                    trip.flyBack(motion.defaultSpatialSpec())
                }
            }
        }
        DisposableEffect(trip) { onDispose { CardOrigin.back(trip.key) } }
    }
    // the card's gone once its picture is home. The sheet's off the screen before then, and its window would still
    // take every touch, so the list behind couldn't scroll: it goes at once, and the picture flies on in a window of
    // its own over the list. Only mounted if the photo is still mid-flight, and never re-hiding the face
    PhotoTheme(art.seed) {
        if (sheetUp) ModalBottomSheet(
            onDismissRequest = {
                if (dismissing) return@ModalBottomSheet
                dismissing = true
                if (trip == null || trip.isFinished()) {
                    onDismiss()
                } else going.launch {
                    try {
                        if (trip.leg != CardTrip.Leg.Home) {
                            if (trip.card() == null) return@launch
                            flownOut = true
                            repeat(2) { withFrameNanos { } }
                            sheetUp = false
                            withTimeoutOrNull(1_200) {
                                trip.flyHome(motion.defaultSpatialSpec())
                                trip.finishHome()
                            }
                        } else if (!trip.isHome()) {
                            flownOut = true
                            repeat(2) { withFrameNanos { } }
                            sheetUp = false
                            withTimeoutOrNull(1_200) { snapshotFlow { trip.isFinished() }.first { it } }
                        }
                    } finally {
                        CardOrigin.back(trip.key)
                        onDismiss()
                    }
                }
            },
            sheetState = sheet,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            dragHandle = null,
        ) {
            Card(
                contact, usual, ready, art, recents, elsewhere, callOnWhatsApp, record, hiddenFaces, ignoreRules, actions,
                // someone with a sharp photo of their own needs no other
                pick = if (ownSharp) NO_PICKING else pick,
                onPick = { key -> pick = key; actions.setPicture(contact.id, key) },
                trip = trip,
                fetchingFullPhoto = fetchingFullPhoto && !ownSharp,
            )
            trip?.let { TripPicture(it, art, leaveOrigin = true) }
        }
        if (flownOut) trip?.let { TripPicture(it, art, leaveOrigin = false) }
    }
}

/** Synchronous ContactCard surface for Compose Previews and Play Store screenshots (no ModalBottomSheet or IO loading beat). */
@Composable
internal fun ContactCardPreview(
    contact: Contact,
    usual: String?,
    recents: List<RecentRow>,
    actions: ContactCardActions,
    picture: String? = null,
    ignoreRules: Map<String, IgnoreRule> = emptyMap(),
    initialScrollIndex: Int = 0,
    initialScrollOffset: Int = 0,
    initialOpenChoice: String? = null,
    topPadding: androidx.compose.ui.unit.Dp = 0.dp,
) {
    val art = remember(picture, contact.name) {
        Picks.art(picture, contact.name)
            ?: CallArt.Letter(contact.name.firstOrNull { it.isLetter() }?.uppercase(), ArtColors.forName(contact.name))
    }
    PhotoTheme(art.seed) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).padding(top = topPadding)) {
            Card(
                contact = contact,
                usual = usual,
                look = CardLook(photo = null, whatsApp = null),
                art = art,
                recents = recents,
                elsewhere = emptyList(),
                callOnWhatsApp = emptySet(),
                record = null,
                hiddenFaces = emptySet(),
                ignoreRules = ignoreRules,
                actions = actions,
                pick = picture,
                onPick = {},
                initialScrollIndex = initialScrollIndex,
                initialScrollOffset = initialScrollOffset,
                initialOpenChoice = initialOpenChoice,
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
    record: RecordChoice?,
    hiddenFaces: Set<String>,
    ignoreRules: Map<String, IgnoreRule>,
    actions: ContactCardActions,
    pick: String?,
    onPick: (String?) -> Unit,
    trip: CardTrip? = null,
    fetchingFullPhoto: Boolean = false,
    initialScrollIndex: Int = 0,
    initialScrollOffset: Int = 0,
    initialOpenChoice: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val haptics = rememberHaptics()
    val inspecting = androidx.compose.ui.platform.LocalInspectionMode.current
    val keys = remember(contact) { contact.numbers.map { DeliveryRules.last10(it.number) } }
    val numbers = contact.numbers.map { it.number }
    val number = contact.usualNumber(usual)?.number ?: contact.numbers.firstOrNull()?.number
    // the picture blooms first; the words and buttons follow it in
    // flown in from the face you tapped, it's open from the start: unseen while that picture's out on its own, and
    // there the moment it steps aside, landed or not (scroll the card before it's come to rest, and it's this one)
    val bloom = remember { Animatable(if (trip != null || inspecting) 1f else 0f) }
    val words = remember { Animatable(if (inspecting) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (inspecting) return@LaunchedEffect
        if (trip == null) launch { bloom.animateTo(1f, motion.slowSpatialSpec()) }
        launch {
            // flown in from a face, the words wait for the picture to all but get there: under it on its way up, the
            // name's foot shows below it, a thin line
            // (and sent away before it's there, they never come)
            if (trip == null) motionDelay(120) else snapshotFlow { trip.leg == CardTrip.Leg.Landed || (trip.leg == CardTrip.Leg.Out && trip.p.value >= 0.9f) }.first { it }
            words.animateTo(1f, motion.slowSpatialSpec())
        }
    }
    val today = LocalDate.now()
    val talk = remember(recents, elsewhere, keys) { CardLines.lastTalk((recents.flatMap { it.group.entries } + elsewhere).filter { DeliveryRules.last10(it.number) in keys }, System.currentTimeMillis()) }
    val best = remember(recents, keys) { CardLines.bestTime(recents.flatMap { it.group.entries }.filter { DeliveryRules.last10(it.number) in keys }) }
    // every call with them, newest first, with the note you wrote on it
    val history = remember(recents, keys) {
        recents.filter { DeliveryRules.last10(it.group.number) in keys }
            .flatMap { row -> row.group.entries.map { it to row.memos[it.id]?.note?.takeIf(String::isNotBlank) } }
            .plus(elsewhere.filter { DeliveryRules.last10(it.number) in keys }.map { it to null })
            .sortedByDescending { it.first.date }
    }
    // the calls Tring++ recorded, by call id: they play right here, as under Recents; one at a time, stopped when the card goes
    val recordings = remember(recents, keys) {
        recents.filter { DeliveryRules.last10(it.group.number) in keys }.fold(emptyMap<Long, CallRecording>()) { all, row -> all + row.recordings }
    }
    val playback = rememberRecentsPlayback()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp
    val list = rememberLazyListState(initialScrollIndex, initialScrollOffset)
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    // how far the big picture and name have gone up into the bar: 0 open, 1 in the bar. Follows the finger both ways,
    // no timer; read only where it's drawn, so scrolling redraws the moving parts without recomposing the card
    val collapse: () -> Float = remember(list, density) {
        { if (list.firstVisibleItemIndex > 0) 1f else with(density) { (list.firstVisibleItemScrollOffset / (BLOOM_HEIGHT - HEADER).toPx()).coerceIn(0f, 1f) } }
    }
    val inBar by remember { derivedStateOf { collapse() > 0f } }
    val docked by remember { derivedStateOf { collapse() >= 0.98f } }
    // let go part way and it settles: open, or all the way into the bar. Part of the fling your finger ends with, so
    // nothing cuts it short, and only after a finger: a scroll that brings a row into view for a screen reader (or
    // anything else that scrolls it for you) is left where it put the row. A finger landing mid-settle stops it
    val settle = motion.defaultSpatialSpec<Float>().landing()
    val decay = ScrollableDefaults.flingBehavior()
    val fling = remember(decay, list, density, settle) {
        object : FlingBehavior {
            override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
                val left = with(decay) { performFling(initialVelocity) }
                val c = collapse()
                if (c <= 0f || c >= 1f) return left
                val range = with(density) { (BLOOM_HEIGHT - HEADER).toPx() }
                // up into the bar only if there's list enough below to get it all the way there
                val up = c >= 0.5f && CardSettle.room(list.layoutInfo) >= (1f - c) * range
                var gone = 0f
                animate(0f, if (up) (1f - c) * range else -c * range, animationSpec = settle) { to, _ -> gone += scrollBy(to - gone) }
                return left
            }
        }
    }
    // where the big Call pill is and where the bar ends, on screen: the bar's own small buttons come in only as the
    // big ones tuck under it, so there's never two of each
    var callTop by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    var callHeight by remember { mutableFloatStateOf(1f) }
    var barBottom by remember { mutableFloatStateOf(0f) }
    val tucked: () -> Float = { if (!inBar) 0f else ((barBottom - callTop) / callHeight).coerceIn(0f, 1f) }
    val showActions by remember { derivedStateOf { tucked() > 0.02f } }
    val nameStyle = MaterialTheme.typography.displaySmallEmphasized
    val small = MaterialTheme.typography.titleLarge.fontSize.value / nameStyle.fontSize.value
    BoxWithConstraints(
        // a finger on the card, holding it still mid-drag, isn't the card resting; watched, never taken
        if (trip == null) Modifier else Modifier.pointerInput(trip) {
            // and where it lets the card go, to tell if the card goes on down from there
            awaitPointerEventScope {
                while (true) {
                    val down = awaitPointerEvent(PointerEventPass.Initial).changes.any { it.pressed }
                    if (down && !trip.held) trip.letGoAt = Float.NaN
                    if (!down && trip.held) {
                        val now = trip.offset()
                        trip.letGoAt = if (!trip.rest.isNaN() && !now.isNaN() && now > trip.rest + 8f) now else Float.NaN
                    }
                    trip.held = down
                }
            }
        }.onGloballyPositioned { trip.laidOut(it) },
    ) {
    // the name is laid out narrow enough that, shrunk into the bar, it ends before the bar's buttons
    val nameWidth = minOf(maxWidth - 48.dp, (maxWidth - BAR_NAME_X - BAR_ACTIONS) / small)
    val blur = LocalBlur.current
    LazyColumn(
        Modifier.fillMaxWidth().edgeBlur(
            top = { (HEADER + 14.dp) * ((collapse() - 0.7f) / 0.3f).coerceIn(0f, 1f) },
            bottom = bottom,
        ),
        state = list,
        contentPadding = PaddingValues(bottom = bottom),
        flingBehavior = fling,
    ) {
        // room for the picture, drawn over the list so it can shrink up into the bar
        item(key = "bloom") { Spacer(Modifier.fillMaxWidth().height(BLOOM_HEIGHT)) }
        item(key = "card") { Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).graphicsLayer {
                alpha = words.value.coerceIn(0f, 1f)
                translationY = (1f - words.value) * 24.dp.toPx()
            },
        ) {
            // the name's room: the name itself is drawn over the list, so it can move up into the bar. A screen
            // reader reads it here, in its place among the rest
            Text(
                contact.name, style = nameStyle, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(nameWidth).alpha(0f).semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            val ignoreRule = IgnoreRules.ruleFor(ignoreRules, numbers)
            val activeIgnore = ignoreRule?.takeIf { it.isActive(System.currentTimeMillis()) }
            if (contact.birthday != null || activeIgnore != null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    contact.birthday?.let { birthday ->
                        Row(
                            Modifier
                                .clip(CircleShape)
                                .background(scheme.tertiaryContainer)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (Birthdays.isToday(birthday, today)) {
                                BirthdayCake(size = 20.dp)
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(CardLines.birthday(birthday, today), style = MaterialTheme.typography.labelLarge, color = scheme.onTertiaryContainer)
                        }
                    }
                    activeIgnore?.let { active ->
                        Row(
                            Modifier
                                .clip(CircleShape)
                                .background(scheme.secondaryContainer)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.NotificationsOff, null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(IgnoreRules.activeBadge(active), style = MaterialTheme.typography.labelLarge, color = scheme.onSecondaryContainer)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            if (talk != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.History, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(talk, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                }
            }
            if (best != null) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Schedule, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(best, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(18.dp))

            val isAmoled = scheme.surface == Color.Black
            val cardRim = if (isAmoled) scheme.outlineVariant.copy(alpha = 0.35f) else Color.Transparent
            if (number != null) {
                val voice = look.whatsApp?.voice
                val chat = look.whatsApp?.chat
                // Row 1: Primary Call & Text — always locked here so muscle memory never shifts and the pinned bar swaps 1:1
                Row(
                    Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { val r = it.boundsInRoot(); callTop = r.top; callHeight = r.height.coerceAtLeast(1f) },
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PrimaryActionPill(
                        icon = Icons.Rounded.Call,
                        label = "Call",
                        containerColor = scheme.primary,
                        contentColor = scheme.onPrimary,
                        index = 0,
                        weight = 1.25f,
                        onClick = { haptics.play(Haptic.Send); actions.phoneCall(number) },
                    )
                    PrimaryActionPill(
                        icon = Icons.Rounded.Sms,
                        label = "Text",
                        containerColor = scheme.primaryContainer,
                        contentColor = scheme.onPrimaryContainer,
                        index = 1,
                        weight = 1f,
                        onClick = { haptics.play(Haptic.Tap); actions.message(number) },
                    )
                }
                // Row 2: Cohesive WhatsApp capsule — only when WhatsApp voice or chat exists, with connected Call / Chat pills
                if (voice != null || chat != null) {
                    Spacer(Modifier.height(10.dp))
                    WhatsAppActionBar(
                        voice = voice,
                        chat = chat,
                        amoled = isAmoled,
                        onVoice = { voice?.let { haptics.play(Haptic.Send); actions.whatsApp(it) } },
                        onChat = { chat?.let { haptics.play(Haptic.Tap); actions.whatsApp(it) } },
                    )
                }
            }

            // numbers: suite segmented cards (24 dp outer / 4 dp inner / 2 dp gap); tap calls, copy button or long press copies
            if (contact.numbers.size > 1) {
                val hasUsual = usual != null && contact.usualNumber(usual) != null
                Spacer(Modifier.height(16.dp))
                SettingsGroup {
                    contact.numbers.forEachIndexed { idx, n ->
                        val interaction = remember { MutableInteractionSource() }
                        val shape = cardShape(cardPosition(idx, contact.numbers.size))
                        Row(
                            Modifier.fillMaxWidth()
                                .clip(shape)
                                .background(scheme.surfaceContainerHigh)
                                .then(if (isAmoled) Modifier.border(1.dp, cardRim, shape) else Modifier)
                                .combinedClickable(
                                    interactionSource = interaction,
                                    indication = LocalIndication.current,
                                    hapticFeedbackEnabled = false,
                                    onClick = { haptics.play(Haptic.Send); actions.phoneCall(n.number) },
                                    onLongClick = { haptics.play(Haptic.Copy); actions.copy(n.number) },
                                )
                                .pressScale(interaction, 0.98f)
                                .padding(start = 18.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(n.number, style = MaterialTheme.typography.titleMedium)
                                    if (hasUsual && n.number == number) {
                                        Spacer(Modifier.width(8.dp))
                                        Row(
                                            Modifier
                                                .clip(CircleShape)
                                                .background(scheme.primaryContainer)
                                                .padding(horizontal = 7.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Icons.Rounded.FiberManualRecord, null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(6.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Usual", style = MaterialTheme.typography.labelSmall, color = scheme.onPrimaryContainer)
                                        }
                                    }
                                }
                                Text(n.label, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { haptics.play(Haptic.Tap); actions.message(n.number) }) {
                                Icon(Icons.Rounded.Sms, "Text ${n.number}", tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { haptics.play(Haptic.Copy); actions.copy(n.number) }) {
                                Icon(Icons.Rounded.ContentCopy, "Copy number", tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            } else if (number != null) {
                val single = contact.numbers.firstOrNull()
                val interaction = remember { MutableInteractionSource() }
                val shape = cardShape(CardPosition.SINGLE)
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.fillMaxWidth()
                        .clip(shape)
                        .background(scheme.surfaceContainerHigh)
                        .then(if (isAmoled) Modifier.border(1.dp, cardRim, shape) else Modifier)
                        .combinedClickable(
                            interactionSource = interaction,
                            indication = LocalIndication.current,
                            hapticFeedbackEnabled = false,
                            onClick = { haptics.play(Haptic.Send); actions.phoneCall(number) },
                            onLongClick = { haptics.play(Haptic.Copy); actions.copy(number) },
                        )
                        .pressScale(interaction, 0.98f)
                        .padding(start = 18.dp, end = 8.dp, top = 11.dp, bottom = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(number, style = MaterialTheme.typography.titleMedium)
                        if (single != null && single.label.isNotBlank()) {
                            Text(single.label, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = { haptics.play(Haptic.Copy); actions.copy(number) }) {
                        Icon(Icons.Rounded.ContentCopy, "Copy number", tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // what Tring does for this person — suite-standard segmented cards with collapsible choice pills
            var openChoice by remember(contact.id) { mutableStateOf<String?>(initialOpenChoice) }
            SettingsSectionLabel("Tring for ${contact.name.substringBefore(' ')}")
            val settingRows = buildList<@Composable (CardPosition) -> Unit> {
                if (numbers.isNotEmpty()) {
                    add { pos ->
                        ContactIgnoreChoiceCard(
                            rule = ignoreRule,
                            position = pos,
                            expanded = openChoice == "ignore",
                            onToggleExpand = { openChoice = if (openChoice == "ignore") null else "ignore" },
                            onRule = { actions.setIgnoreRule(numbers, it) },
                        )
                    }
                }
                if (look.whatsApp?.voice != null) {
                    val on = keys.any { it in callOnWhatsApp }
                    add { pos ->
                        SettingsSwitchRow(
                            icon = Icons.Rounded.WifiCalling3,
                            title = "Call on WhatsApp",
                            subtitle = "Taps start a WhatsApp call",
                            checked = on,
                            position = pos,
                            onChange = { next -> actions.setCallOnWhatsApp(numbers, next) },
                        )
                    }
                }
                if (record != null) {
                    val rule = numbers.firstNotNullOfOrNull { record.rules[DeliveryRules.last10(it)] }
                    val picked = when (rule) {
                        null -> 0
                        RecordRule.Always -> 1
                        RecordRule.Never -> 2
                    }
                    val records = record.mode.wants(numbers.firstOrNull().orEmpty(), isContact = true, record.rules)
                    val recordSubtitle = when (rule) {
                        null -> if (records) "Your setting records them" else "Your setting doesn't record them"
                        RecordRule.Always -> "Every call records by itself"
                        RecordRule.Never -> "Never records by itself"
                    }
                    add { pos ->
                        SettingsChoiceRow(
                            icon = Icons.Rounded.FiberManualRecord,
                            title = "Record their calls",
                            subtitle = recordSubtitle,
                            selected = picked,
                            options = listOf(0, 1, 2),
                            valueLabel = {
                                when (it) {
                                    1 -> "Always"
                                    2 -> "Never"
                                    else -> "Follow"
                                }
                            },
                            expanded = openChoice == "record",
                            position = pos,
                            badgeActive = records,
                            pillContainerColor = if (rule == RecordRule.Always) scheme.errorContainer else null,
                            pillContentColor = if (rule == RecordRule.Always) scheme.onErrorContainer else null,
                            onToggleExpand = { openChoice = if (openChoice == "record") null else "record" },
                            onSelect = { i ->
                                actions.setRecordRule(
                                    numbers,
                                    when (i) {
                                        1 -> RecordRule.Always
                                        2 -> RecordRule.Never
                                        else -> null
                                    },
                                )
                            },
                        )
                    }
                }
                val suggested = keys.none { it in hiddenFaces }
                add { pos ->
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Face,
                        title = "Suggest above Recents",
                        checked = suggested,
                        position = pos,
                        onChange = { next -> numbers.forEach { actions.hideFace(it, !next) } },
                    )
                }
            }
            SettingsGroup {
                settingRows.forEachIndexed { idx, row ->
                    row(cardPosition(idx, settingRows.size))
                }
            }
            if (pick != NO_PICKING) {
                SettingsSectionLabel("Picture")
                SettingsCard(position = CardPosition.SINGLE) {
                    Picker(contact, pick, onPick, own = look.photo)
                }
            }
            Spacer(Modifier.height(14.dp))
            SettingsActionRow(
                icon = Icons.Rounded.OpenInNew,
                title = "Open in Contacts",
                position = CardPosition.SINGLE,
                badgeColor = scheme.primaryContainer,
                badgeIconColor = scheme.onPrimaryContainer,
                onClick = { actions.openInContacts(contact.id) },
            )
        }
        }
        if (look.texts.isNotEmpty()) {
            item(key = "texts") {
                SettingsSectionLabel("Texts", modifier = Modifier.padding(horizontal = 24.dp))
            }
            itemsIndexed(look.texts, key = { _, it -> "text-${it.at}-${it.body.hashCode()}" }) { i, text ->
                TextRow(text, shape = groupShape(i, look.texts.lastIndex)) { actions.message(text.number) }
            }
        }
        if (history.isNotEmpty()) {
            item(key = "history") {
                SettingsSectionLabel("History", modifier = Modifier.padding(horizontal = 24.dp))
            }
            itemsIndexed(history, key = { _, it -> it.first.id }) { i, (entry, note) ->
                HistoryRow(
                    entry = entry,
                    note = note,
                    shape = groupShape(i, history.lastIndex),
                    onDelete = if (!entry.whatsApp && entry.id > 0L) ({ actions.deleteCall(entry.id) }) else null,
                ) { recordings[entry.id]?.let { RecordingPlayer(it, playback) } }
            }
        }
    }
    // the bar's see-through wash comes in under the picture and name as they arrive (blurring rows behind it
    // when Use blur is on, like Ghanti and Chitthi), with a soft fade tail below the 64 dp bar so scrolled rows
    // never clash behind the name or buttons; a tap on the bar goes back to the top
    if (inBar) {
        Box(
            Modifier.fillMaxWidth().height(HEADER + 14.dp)
                .graphicsLayer {
                    alpha = ((collapse() - 0.7f) / 0.3f).coerceIn(0f, 1f)
                }
                .background(
                    if (blur) Brush.verticalGradient(0f to scheme.surface.copy(alpha = 0.88f), 0.78f to scheme.surface.copy(alpha = 0.72f), 1f to scheme.surface.copy(alpha = 0f))
                    else Brush.verticalGradient(0f to scheme.surface, 0.82f to scheme.surface.copy(alpha = 0.96f), 1f to scheme.surface.copy(alpha = 0f)),
                ),
        )
        Box(
            Modifier.fillMaxWidth().height(HEADER)
                .onGloballyPositioned { barBottom = it.boundsInRoot().bottom }
                .clickable(enabled = docked, interactionSource = null, indication = null) {
                    haptics.play(Haptic.Segment)
                    scope.launch { list.animateScrollToItem(0) }
                }
                .testTag("pinned"),
        )
    }
    // the big picture itself shrinks into the bar's round picture: the square in its middle closes in to a
    // circle and flies to the bar's start. It gets small a little ahead of the list, so the two never cross
    trip?.open = { collapse() < 0.01f }
    // flown in while the card's scrolled, the picture lands on this one as it's drawn, part way into the bar
    trip?.drawn = { box -> if (art is CallArt.Small) density.drawnMedallionInBar(collapse(), box) else density.drawnInBar(collapse(), box) }
    if (art is CallArt.Small) {
        val page = scheme.surface
        // soft blurred backdrop stays fixed-size inside the card so .blur() never recomputes during flight or scroll
        Box(
            Modifier.fillMaxWidth().height(BLOOM_HEIGHT)
                .graphicsLayer {
                    val show = when {
                        trip == null -> bloom.value
                        trip.leg == CardTrip.Leg.Out -> trip.p.value
                        trip.leg == CardTrip.Leg.Home -> trip.home.value
                        else -> 1f
                    }
                    alpha = (show * (1f - collapse() / 0.55f)).coerceIn(0f, 1f)
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                    clip = true
                    compositingStrategy = CompositingStrategy.Offscreen
                },
        ) {
            Box(Modifier.fillMaxSize().background(scheme.primaryContainer))
            Image(
                art.image, null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().blur(56.dp).graphicsLayer { alpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.72f else 0.22f },
            )
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 0.82f to page.copy(alpha = 0.72f), 1f to page)))
        }
        // crisp circular medallion: matches the list face and the pinned bar avatar 1:1 with zero shape or blur jump
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(BLOOM_HEIGHT).onGloballyPositioned {
                if (trip != null) trip.photo = it
            },
        ) {
            val w = with(density) { maxWidth.toPx() }
            val h = with(density) { maxHeight.toPx() }
            val openSide = minOf(w * 0.52f, h * 0.62f)
            val openSideDp = with(density) { openSide.toDp() }
            Box(
                Modifier.size(openSideDp).graphicsLayer {
                    if (trip != null && trip.flying()) alpha = 0f
                    val d = density.drawnMedallionInBar(collapse(), Rect(0f, 0f, w, h))
                    val scale = (d.box.width / openSide) * (if (trip == null) bloom.value.coerceIn(0f, 1.05f) else 1f)
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = scale
                    scaleY = scale
                    translationX = d.box.center.x - (openSide * scale) / 2f
                    translationY = d.box.center.y - (openSide * scale) / 2f
                    shape = CircleShape
                    clip = true
                },
            ) {
                Image(art.image, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                if (Birthdays.isToday(contact.birthday, today) && (trip != null || bloom.value >= 0.98f)) PhotoCap(art.image)
            }
            AnimatedVisibility(
                fetchingFullPhoto && collapse() < 0.25f,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp),
                enter = fadeIn(motion.fastEffectsSpec()) + scaleIn(motion.fastSpatialSpec(), initialScale = 0.9f),
                exit = fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 0.9f),
            ) {
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(scheme.surfaceContainerHigh.copy(alpha = 0.9f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LoadingIndicator(Modifier.size(16.dp), color = scheme.primary)
                    Spacer(Modifier.width(7.dp))
                    Text("Loading full photo…", style = MaterialTheme.typography.labelMedium, color = scheme.onSurface)
                }
            }
        }
    } else {
        Box(
            Modifier.fillMaxWidth().height(BLOOM_HEIGHT).onGloballyPositioned {
                if (trip != null) trip.photo = it
            }.graphicsLayer {
                // out on its own, on its way in from the face you opened it from or back into it
                if (trip != null && trip.flying()) alpha = 0f
                val w = size.width
                val h = size.height
                val g = inBar(collapse(), w, h)
                shape = GenericShape { _, _ -> addRoundRect(RoundRect(g.insetX, g.insetY, w - g.insetX, h - g.insetY, CornerRadius(g.radius))) }
                clip = true
                scaleX = g.scale
                scaleY = g.scale
                transformOrigin = TransformOrigin.Center
                translationX = g.dx
                translationY = g.dy
            },
        ) { Bloom(art, bloom.value, birthday = Birthdays.isToday(contact.birthday, today), fade = { 1f - collapse() }) }
    }
    // subtle floating drag pill over the hero photo; fades out as soon as the card begins collapsing or dismissing
    Box(
        Modifier
            .align(Alignment.TopCenter)
            .padding(top = 10.dp)
            .graphicsLayer {
                alpha = if (trip != null && trip.leg == CardTrip.Leg.Home) 0f else ((1f - collapse() / 0.25f) * words.value).coerceIn(0f, 1f)
            }
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.22f))
            .padding(horizontal = 4.dp, vertical = 3.dp),
    ) {
        Box(Modifier.size(width = 36.dp, height = 4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.85f)))
    }
    // hero TopEnd controls: morphing Favourite star + quick Edit in Contacts; fade out cleanly as the card collapses
    val heroControlsVisible by remember { derivedStateOf { collapse() < 0.3f } }
    if (heroControlsVisible) {
        var starred by remember(contact.id, contact.starred) { mutableStateOf(contact.starred) }
        val starShape = stateMorph(MaterialShapes.Circle, MaterialShapes.Cookie9Sided, starred)
        val starBg by animateColorAsState(
            if (starred) scheme.primary else scheme.surfaceContainerHigh.copy(alpha = 0.88f),
            motion.fastEffectsSpec(),
            label = "hero-star-bg",
        )
        val starTint by animateColorAsState(
            if (starred) scheme.onPrimary else scheme.onSurface,
            motion.fastEffectsSpec(),
            label = "hero-star-tint",
        )
        val starInteraction = remember { MutableInteractionSource() }
        val editInteraction = remember { MutableInteractionSource() }
        Row(
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = 14.dp, end = 14.dp)
                .graphicsLayer {
                    val a = if (trip != null && trip.leg == CardTrip.Leg.Home) 0f else ((1f - collapse() / 0.25f) * words.value).coerceIn(0f, 1f)
                    alpha = a
                    scaleX = 0.88f + 0.12f * a
                    scaleY = 0.88f + 0.12f * a
                },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(42.dp)
                    .pressScale(starInteraction, 0.9f)
                    .clip(starShape)
                    .background(starBg)
                    .then(if (!starred) Modifier.border(1.dp, scheme.outlineVariant.copy(alpha = 0.4f), starShape) else Modifier)
                    .clickable(
                        interactionSource = starInteraction,
                        indication = LocalIndication.current,
                        role = Role.Checkbox,
                    ) {
                        val next = !starred
                        starred = next
                        haptics.play(if (next) Haptic.ToggleOn else Haptic.ToggleOff)
                        actions.setStarred(contact.id, next)
                    }
                    .semantics {
                        contentDescription = if (starred) "Remove from favourites" else "Add to favourites"
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (starred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    null,
                    tint = starTint,
                    modifier = Modifier.size(21.dp),
                )
            }
            Box(
                Modifier
                    .size(42.dp)
                    .pressScale(editInteraction, 0.9f)
                    .clip(CircleShape)
                    .background(scheme.surfaceContainerHigh.copy(alpha = 0.88f))
                    .border(1.dp, scheme.outlineVariant.copy(alpha = 0.4f), CircleShape)
                    .clickable(
                        interactionSource = editInteraction,
                        indication = LocalIndication.current,
                        role = Role.Button,
                    ) {
                        haptics.play(Haptic.Tap)
                        actions.openInContacts(contact.id)
                    }
                    .semantics { contentDescription = "Edit in Contacts" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Edit,
                    null,
                    tint = scheme.onSurface,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
    // the big name itself shrinks and slides into the bar beside the picture
    Text(
        contact.name, style = nameStyle, maxLines = 2, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(nameWidth).clearAndSetSemantics { testTag = "card-name" }.graphicsLayer {
            val c = collapse()
            val scale = androidx.compose.ui.util.lerp(1f, small, c)
            transformOrigin = TransformOrigin(0f, 0f)
            scaleX = scale
            scaleY = scale
            alpha = words.value.coerceIn(0f, 1f)
            translationX = androidx.compose.ui.util.lerp(24.dp.toPx(), BAR_NAME_X.toPx(), c)
            translationY = androidx.compose.ui.util.lerp(BLOOM_HEIGHT.toPx(), (HEADER.toPx() - size.height * small) / 2f, c) +
                (1f - words.value) * 24.dp.toPx()
        },
    )
    // once the big Call and Text have gone under the bar, the bar keeps them a thumb away: they grow in as the big
    // ones tuck under, and go back as they come out
    if (showActions && number != null) {
        Row(
            Modifier.align(Alignment.TopEnd).height(HEADER).padding(end = 12.dp).testTag("bar-actions").graphicsLayer {
                val t = tucked()
                alpha = t
                scaleX = 0.6f + 0.4f * t
                scaleY = 0.6f + 0.4f * t
                // they rise into the bar from below, where the big ones went
                translationY = (1f - t) * 16.dp.toPx()
            },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalIconButton(
                onClick = { haptics.play(Haptic.Tap); actions.message(number) },
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                ),
            ) { Icon(Icons.Rounded.Sms, "Text", modifier = Modifier.size(20.dp)) }
            FilledIconButton(
                onClick = { haptics.play(Haptic.Send); actions.phoneCall(number) },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = scheme.primary,
                    contentColor = scheme.onPrimary,
                ),
            ) { Icon(Icons.Rounded.Call, "Call", modifier = Modifier.size(20.dp)) }
        }
    }
    }
}

/**
 * The big picture part way into the bar, [c] 0 open to 1 in the bar, for its box [w] by [h]: the square in its middle
 * closes in to a circle ([insetX], [insetY] in from the box's sides, corners [radius], in the box's own pixels), and the
 * whole shrinks by [scale] and moves by [dx], [dy] about the box's middle, to the bar's start.
 */
internal class InBar(val scale: Float, val dx: Float, val dy: Float, val insetX: Float, val insetY: Float, val radius: Float)

internal fun Density.inBar(c: Float, w: Float, h: Float): InBar {
    val e = 1f - (1f - c) * (1f - c)
    val side = minOf(w, h)
    return InBar(
        scale = androidx.compose.ui.util.lerp(1f, BAR_AVATAR.toPx() / side, e),
        dx = androidx.compose.ui.util.lerp(0f, (BAR_PAD + BAR_AVATAR / 2).toPx() - w / 2f, e),
        dy = androidx.compose.ui.util.lerp(0f, HEADER.toPx() / 2f - h / 2f, e),
        insetX = androidx.compose.ui.util.lerp(0f, (w - side) / 2f, e),
        insetY = androidx.compose.ui.util.lerp(0f, (h - side) / 2f, e),
        radius = androidx.compose.ui.util.lerp(28.dp.toPx(), side / 2f, e),
    )
}

/** the big picture as it's drawn on the screen, part way into the bar, its box laid out at [box]; its foot's fade goes as it does */
internal fun Density.drawnInBar(c: Float, box: Rect): Drawn {
    val g = inBar(c, box.width, box.height)
    val mid = box.center + Offset(g.dx, g.dy)
    val w = box.width * g.scale / 2f
    val h = box.height * g.scale / 2f
    return Drawn(Rect(mid.x - w, mid.y - h, mid.x + w, mid.y + h), g.insetX * g.scale, g.insetY * g.scale, g.radius * g.scale, shade = 1f - c)
}

/** a low-res photo's circular medallion, from centered in the hero ([c] = 0) straight into the pinned bar's circle ([c] = 1) */
internal fun Density.drawnMedallionInBar(c: Float, box: Rect): Drawn {
    val e = 1f - (1f - c) * (1f - c)
    val openSide = minOf(box.width * 0.52f, box.height * 0.62f)
    val barSide = BAR_AVATAR.toPx()
    val side = androidx.compose.ui.util.lerp(openSide, barSide, e)
    val cx = androidx.compose.ui.util.lerp(box.center.x, box.left + (BAR_PAD + BAR_AVATAR / 2).toPx(), e)
    val cy = androidx.compose.ui.util.lerp(box.top + box.height * 0.46f, box.top + HEADER.toPx() / 2f, e)
    val half = side / 2f
    return Drawn(Rect(cx - half, cy - half, cx + half, cy + half), radius = half, shade = 0f, round = true)
}

/** the bar the picture and name go up into, and where they sit in it */
private val HEADER = 64.dp
private val BAR_PAD = 20.dp
private val BAR_AVATAR = 40.dp
private val BAR_NAME_X = BAR_PAD + BAR_AVATAR + 14.dp
/** the bar's two buttons and their gaps */
private val BAR_ACTIONS = 104.dp

/** one of your texts with them, in a grouped card row; a tap opens the chat */
@Composable
private fun TextRow(text: CardText, shape: RoundedCornerShape, onOpen: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberHaptics()
    val interaction = remember { MutableInteractionSource() }
    val isAmoled = scheme.surface == Color.Black
    Row(
        Modifier.fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 1.dp)
            .clip(shape)
            .background(scheme.surfaceContainerHigh)
            .then(if (isAmoled) Modifier.border(1.dp, scheme.outlineVariant.copy(alpha = 0.35f), shape) else Modifier)
            .combinedClickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                hapticFeedbackEnabled = false,
                onClick = { haptics.play(Haptic.Tap); onOpen() },
            )
            .pressScale(interaction, 0.98f)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(36.dp).clip(CircleShape).background(scheme.primaryContainer.copy(alpha = 0.7f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Sms, null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(
            if (text.mine) "You: ${text.body}" else text.body,
            style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(10.dp))
        Text(dayLabel(text.at), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
    }
}

private data class HistoryBadge(val icon: ImageVector, val bg: Color, val tint: Color, val what: String)

/** one call with them: which way it went, when, how long, and its note; tap reveals single-entry delete when backed by call log */
@Composable
private fun HistoryRow(
    entry: CallEntry,
    note: String?,
    shape: RoundedCornerShape,
    onDelete: (() -> Unit)? = null,
    recording: @Composable () -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val haptics = rememberHaptics()
    val isAmoled = scheme.surface == Color.Black
    var open by remember(entry.id) { mutableStateOf(false) }
    val badge = if (entry.whatsApp) {
        HistoryBadge(Icons.Rounded.WifiCalling3, scheme.primaryContainer.copy(alpha = 0.7f), scheme.onPrimaryContainer, "WhatsApp call")
    } else when (entry.kind) {
        Kind.Outgoing -> HistoryBadge(Icons.Rounded.CallMade, scheme.primaryContainer.copy(alpha = 0.7f), scheme.onPrimaryContainer, if (entry.durationSec > 0) CardLines.length(entry.durationSec) else "No answer")
        Kind.Incoming -> HistoryBadge(Icons.Rounded.CallReceived, scheme.tertiaryContainer.copy(alpha = 0.85f), scheme.onTertiaryContainer, CardLines.length(entry.durationSec))
        Kind.Missed -> HistoryBadge(Icons.Rounded.CallMissed, scheme.errorContainer, scheme.onErrorContainer, "Missed")
        Kind.Declined -> HistoryBadge(Icons.Rounded.CallEnd, scheme.surfaceContainerHighest, scheme.onSurfaceVariant, "Declined")
        Kind.Blocked -> HistoryBadge(Icons.Rounded.Block, scheme.surfaceContainerHighest, scheme.onSurfaceVariant, "Blocked")
    }
    Column(
        Modifier.fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 1.dp)
            .clip(shape)
            .background(scheme.surfaceContainerHigh)
            .then(if (isAmoled) Modifier.border(1.dp, scheme.outlineVariant.copy(alpha = 0.35f), shape) else Modifier)
            .then(
                if (onDelete != null) {
                    Modifier.clickable {
                        haptics.play(Haptic.Tap)
                        open = !open
                    }
                } else Modifier,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(badge.bg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(badge.icon, null, tint = badge.tint, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${dayLabel(entry.date)}, ${clockTime(entry.date)}", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Text(badge.what, style = MaterialTheme.typography.labelLarge, color = if (entry.kind == Kind.Missed) scheme.error else scheme.onSurfaceVariant)
                }
                recording()
                if (note != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(note, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (onDelete != null) {
            AnimatedVisibility(
                open,
                enter = expandVertically(motion.fastSpatialSpec()) + fadeIn(motion.fastEffectsSpec()),
                exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 10.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .background(scheme.errorContainer.copy(alpha = 0.85f))
                            .clickable(role = Role.Button) {
                                haptics.play(Haptic.Delete)
                                open = false
                                onDelete()
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, null, tint = scheme.onErrorContainer, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Remove entry", style = MaterialTheme.typography.labelMedium, color = scheme.onErrorContainer)
                    }
                }
            }
        }
    }
}

private fun groupShape(index: Int, lastIndex: Int): RoundedCornerShape {
    val top = if (index == 0) 24.dp else 4.dp
    val bottom = if (index == lastIndex) 24.dp else 4.dp
    return RoundedCornerShape(top, top, bottom, bottom)
}

/** stands for "this card can't pick a picture": they have a photo of their own */
private const val NO_PICKING = "-"

/**
 * Their initial (or their own small photo), a photo from yours, then the drawn portraits and the symbols, in a row
 * sitting cleanly inside the Picture card. Someone with a small photo of their own gets only that and a photo from
 * yours: a drawing over a real face would be odd.
 */
@Composable
private fun Picker(contact: Contact, pick: String?, onPick: (String?) -> Unit, own: CallArt?) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberHaptics()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val choose = { key: String? -> if (key != pick) { haptics.play(Haptic.Segment); onPick(key) } }
    var framing by remember { mutableStateOf<Uri?>(null) }
    // the phone's own photo picker: on Pixels it searches your Google Photos, people by name too; no permission asked
    val photos = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> framing = uri }
    framing?.let { source ->
        FrameSheet(
            source,
            onDone = { square ->
                framing = null
                scope.launch {
                    // a full phone can't keep it: nothing changes, and it says so
                    val key = withContext(Dispatchers.IO) { runCatching { Picks.savePhoto(context, contact.id, square) }.getOrNull() }
                    if (key != null) onPick(key) else Toast.makeText(context, "Couldn't keep that photo", Toast.LENGTH_SHORT).show()
                }
            },
            onCancel = { framing = null },
        )
    }
    LazyRow(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "initial") {
            if (own is CallArt.Small) {
                Option("Their photo", pick == null, { choose(null) }) {
                    Image(own.image, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
            } else {
                Option("Their initial", pick == null, { choose(null) }) {
                    Box(Modifier.fillMaxSize().background(scheme.primaryContainer), contentAlignment = Alignment.Center) {
                        Text(contact.name.firstOrNull { it.isLetter() }?.uppercase() ?: "?", style = MaterialTheme.typography.titleLarge, color = scheme.onPrimaryContainer)
                    }
                }
            }
        }
        item(key = "photo") {
            val framedPick = Picks.isPhoto(pick)
            // picked, it shows the photo you framed; a tap again frames another
            Option("From your photos", framedPick, {
                haptics.play(Haptic.Tap)
                photos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) {
                val file = remember(pick) { if (framedPick) Picks.photoUri(context, pick) else null }
                if (file != null) {
                    AsyncImage(model = file, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Box(Modifier.fillMaxSize().background(scheme.tertiaryContainer), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.AddPhotoAlternate, null, tint = scheme.onTertiaryContainer, modifier = Modifier.size(26.dp))
                    }
                }
            }
        }
        if (own !is CallArt.Small) items(Picks.keys, key = { it }) { key ->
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
private fun Bloom(art: CallArt, p: Float, birthday: Boolean = false, fade: () -> Float = { 1f }) {
    val page = MaterialTheme.colorScheme.surface
    BoxWithConstraints(Modifier.fillMaxWidth().height(BLOOM_HEIGHT)) {
        val f = p.coerceIn(0f, 1.05f)
        val width = lerp(START, maxWidth, f)
        val height = lerp(START, BLOOM_HEIGHT, f)
        val corner = lerp(START / 2, 28.dp, f.coerceIn(0f, 1f))
        Box(
            Modifier.align(Alignment.Center).size(width, height)
                .graphicsLayer {
                    alpha = (p * 3f).coerceIn(0f, 1f)
                    shape = RoundedCornerShape(corner)
                    clip = true
                    // the picture and its fade made one first, then cut: cut one at a time, an edge pixel half in
                    // shows more of the picture than the fade lets through inside, a bright line along its foot
                    compositingStrategy = CompositingStrategy.Offscreen
                },
        ) {
            Crossfade(art, animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(), label = "picture") { shown ->
                if (shown is CallArt.Photo) {
                    Image(shown.image, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    // on their birthday, a party cap on their head, once the picture has opened out
                    if (birthday && p >= 0.98f) PhotoCap(shown.image)
                } else {
                    MadeTop(shown, scale = 1f, colour = 1f, moving = false)
                }
            }
            // gone by the time it's a small round picture in the bar
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = fade() }.background(Brush.verticalGradient(0.45f to Color.Transparent, 0.82f to page.copy(alpha = 0.72f * f.coerceIn(0f, 1f)), 1f to page.copy(alpha = f.coerceIn(0f, 1f)))))
        }
    }
}

private val BLOOM_HEIGHT = 280.dp
private val START = 96.dp

/** M3 Expressive primary action pill (Call / Text): full pill at rest morphing to 16 dp corners on press, with real ripple. */
@Composable
private fun RowScope.PrimaryActionPill(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    index: Int,
    weight: Float = 1f,
    onClick: () -> Unit,
) {
    val inspecting = androidx.compose.ui.platform.LocalInspectionMode.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val motion = MaterialTheme.motionScheme
    val enter = remember { Animatable(if (inspecting) 1f else 0.92f) }
    LaunchedEffect(Unit) {
        if (inspecting) return@LaunchedEffect
        motionDelay(140L + index * 45L)
        enter.animateTo(1f, motion.fastSpatialSpec())
    }
    val corner by animateDpAsState(if (pressed) 16.dp else 28.dp, motion.fastSpatialSpec(), label = "pill-corner")
    Button(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(corner),
        colors = ButtonDefaults.buttonColors(containerColor = containerColor, contentColor = contentColor),
        contentPadding = PaddingValues(horizontal = 16.dp),
        modifier = Modifier
            .weight(weight)
            .height(56.dp)
            .graphicsLayer { scaleX = enter.value; scaleY = enter.value }
            .pressScale(interaction, 0.97f),
    ) {
        Icon(icon, null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Cohesive WhatsApp action capsule sitting beneath Call & Text whenever WhatsApp voice or chat is
 * available: displays "WhatsApp" once on the left and connected Call / Chat pill(s) on the right.
 */
@Composable
private fun WhatsAppActionBar(
    voice: WhatsApp.Row?,
    chat: WhatsApp.Row?,
    amoled: Boolean,
    onVoice: () -> Unit,
    onChat: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val inspecting = androidx.compose.ui.platform.LocalInspectionMode.current
    val motion = MaterialTheme.motionScheme
    val enter = remember { Animatable(if (inspecting) 1f else 0.94f) }
    LaunchedEffect(Unit) {
        if (inspecting) return@LaunchedEffect
        motionDelay(220L)
        enter.animateTo(1f, motion.fastSpatialSpec())
    }
    val barShape = RoundedCornerShape(26.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .graphicsLayer { scaleX = enter.value; scaleY = enter.value }
            .clip(barShape)
            .background(scheme.surfaceContainerHigh)
            .then(if (amoled) Modifier.border(1.dp, scheme.outlineVariant.copy(alpha = 0.35f), barShape) else Modifier)
            .padding(start = 10.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(scheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (voice != null && chat == null) Icons.Rounded.WifiCalling3 else Icons.Rounded.Chat,
                null,
                tint = scheme.onSecondaryContainer,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            "WhatsApp",
            style = MaterialTheme.typography.titleSmall,
            color = scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            val both = voice != null && chat != null
            if (voice != null) {
                WhatsAppPillButton(
                    icon = Icons.Rounded.WifiCalling3,
                    label = "Call",
                    description = "WhatsApp call",
                    startOuter = true,
                    endOuter = !both,
                    onClick = onVoice,
                )
            }
            if (chat != null) {
                WhatsAppPillButton(
                    icon = Icons.Rounded.Chat,
                    label = "Chat",
                    description = "WhatsApp chat",
                    startOuter = !both,
                    endOuter = true,
                    onClick = onChat,
                )
            }
        }
    }
}

@Composable
private fun WhatsAppPillButton(
    icon: ImageVector,
    label: String,
    description: String,
    startOuter: Boolean,
    endOuter: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val startCorner by animateDpAsState(if (pressed) 12.dp else if (startOuter) 20.dp else 8.dp, motion.fastSpatialSpec(), label = "wa-start")
    val endCorner by animateDpAsState(if (pressed) 12.dp else if (endOuter) 20.dp else 8.dp, motion.fastSpatialSpec(), label = "wa-end")
    val shape = RoundedCornerShape(topStart = startCorner, bottomStart = startCorner, topEnd = endCorner, bottomEnd = endCorner)
    Row(
        Modifier
            .height(40.dp)
            .pressScale(interaction, 0.95f)
            .clip(shape)
            .background(scheme.secondaryContainer)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = scheme.onSecondaryContainer, maxLines = 1)
    }
}

@Composable
private fun TimeChip(label: String, description: String, modifier: Modifier = Modifier, sub: String? = null, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier
            .pressScale(interaction, 0.95f)
            .clip(RoundedCornerShape(14.dp))
            .background(scheme.surfaceContainer)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Rounded.Schedule, null, tint = scheme.primary, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Column(horizontalAlignment = Alignment.Start) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = scheme.onSurface, maxLines = 1)
            if (sub != null) Text(sub, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

/** rows joined into one rounded block: round at its ends, nearly square where they meet */
/**
 * Record their calls: as the setting says, always, or never. The line under it says what that means for them, so
 * "as the setting says" isn't a guess.
 */
@Composable
internal fun RecordChoiceRow(record: RecordChoice, numbers: List<String>, onRule: (RecordRule?) -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberHaptics()
    val rule = numbers.firstNotNullOfOrNull { record.rules[DeliveryRules.last10(it)] }
    val picked = when (rule) {
        null -> 0
        RecordRule.Always -> 1
        RecordRule.Never -> 2
    }
    val number = numbers.firstOrNull().orEmpty()
    val records = record.mode.wants(number, isContact = true, record.rules)
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.FiberManualRecord, null, tint = if (records) scheme.error else scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text("Record their calls", style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.height(10.dp))
        SpringSegments(
            labels = listOf("Follow", "Always", "Never"),
            selected = picked,
            onSelect = { i ->
                if (i != picked) {
                    haptics.play(Haptic.Segment)
                    onRule(
                        when (i) {
                            1 -> RecordRule.Always
                            2 -> RecordRule.Never
                            else -> null
                        },
                    )
                }
            },
        )
        Spacer(Modifier.height(6.dp))
        Text(
            when (rule) {
                null -> if (records) "Your setting records them" else "Your setting doesn't record them"
                RecordRule.Always -> "Every call records by itself"
                RecordRule.Never -> "Never records by itself"
            },
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            maxLines = 2,
        )
    }
}

/**
 * Suite-standard collapsible ignore-calls card for the Contact Card sheet: shows current state
 * in a tinted value pill (`Off` / `Always` / `Schedule` / `Quiet now`), expanding inline to reveal
 * the 3-way choice strip and, when scheduled, one-tap presets, weekday pills, and time pickers.
 */
@Composable
private fun ContactIgnoreChoiceCard(
    rule: IgnoreRule?,
    position: CardPosition,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onRule: (IgnoreRule?) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val haptics = rememberHaptics()
    val picked = when (rule) {
        null -> 0
        IgnoreRule.Always -> 1
        is IgnoreRule.Schedule -> 2
    }
    var lastSchedule by remember { mutableStateOf(rule as? IgnoreRule.Schedule ?: IgnoreRules.presets.first().schedule) }
    if (rule is IgnoreRule.Schedule) lastSchedule = rule
    val activeNow = rule?.isActive(System.currentTimeMillis()) == true
    var pickingTime by remember { mutableStateOf<Boolean?>(null) }

    SettingsChoiceRow(
        icon = Icons.Rounded.NotificationsOff,
        title = "Ignore their calls",
        subtitle = IgnoreRules.summary(rule),
        selected = picked,
        options = listOf(0, 1, 2),
        valueLabel = {
            when {
                activeNow -> "Quiet now"
                it == 1 -> "Always"
                it == 2 -> "Schedule"
                else -> "Off"
            }
        },
        optionLabel = {
            when (it) {
                1 -> "Always"
                2 -> "Schedule"
                else -> "Off"
            }
        },
        expanded = expanded,
        position = position,
        badgeActive = rule != null,
        pillContainerColor = if (activeNow) scheme.tertiaryContainer else null,
        pillContentColor = if (activeNow) scheme.onTertiaryContainer else null,
        onToggleExpand = onToggleExpand,
        onSelect = { i ->
            onRule(
                when (i) {
                    1 -> IgnoreRule.Always
                    2 -> lastSchedule
                    else -> null
                },
            )
        },
        extraContent = {
            AnimatedVisibility(
                rule is IgnoreRule.Schedule,
                enter = expandVertically(motion.defaultSpatialSpec(), expandFrom = Alignment.Top) + fadeIn(motion.defaultEffectsSpec()),
                exit = shrinkVertically(motion.defaultSpatialSpec(), shrinkTowards = Alignment.Top) + fadeOut(motion.fastEffectsSpec()),
            ) {
                val sched = (rule as? IgnoreRule.Schedule) ?: lastSchedule
                Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        IgnoreRules.presets.forEach { preset ->
                            val on = sched == preset.schedule
                            val interaction = remember { MutableInteractionSource() }
                            Row(
                                Modifier
                                    .springPick(on)
                                    .pressScale(interaction, 0.94f)
                                    .clip(CircleShape)
                                    .background(if (on) scheme.primaryContainer else scheme.surfaceContainer)
                                    .clickable(interactionSource = interaction, indication = null) {
                                        haptics.play(Haptic.Segment)
                                        onRule(preset.schedule)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (on) {
                                    Icon(Icons.Rounded.Check, null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(5.dp))
                                }
                                Text(
                                    preset.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (on) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DayOfWeek.entries.forEach { day ->
                            val on = day in sched.days
                            val interaction = remember { MutableInteractionSource() }
                            val letter = day.getDisplayName(TextStyle.NARROW, Locale.ENGLISH)
                            val full = day.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .springPick(on)
                                    .pressScale(interaction, 0.9f)
                                    .clip(CircleShape)
                                    .background(if (on) scheme.primary else scheme.surfaceContainer)
                                    .selectable(selected = on, interactionSource = interaction, indication = null, role = Role.Checkbox) {
                                        if (on && sched.days.size == 1) {
                                            haptics.play(Haptic.Error)
                                        } else {
                                            haptics.play(Haptic.Segment)
                                            val nextDays = if (on) sched.days - day else sched.days + day
                                            onRule(sched.copy(days = nextDays))
                                        }
                                    }
                                    .semantics { contentDescription = full },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    letter,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (on) scheme.onPrimary else scheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val allDayInteraction = remember { MutableInteractionSource() }
                        Row(
                            Modifier
                                .springPick(sched.allDay)
                                .pressScale(allDayInteraction, 0.94f)
                                .clip(CircleShape)
                                .background(if (sched.allDay) scheme.primaryContainer else scheme.surfaceContainer)
                                .clickable(interactionSource = allDayInteraction, indication = null) {
                                    haptics.play(Haptic.Segment)
                                    onRule(sched.copy(allDay = !sched.allDay))
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "All day",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (sched.allDay) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        if (!sched.allDay) {
                            TimeChip(
                                label = IgnoreRules.formatMin(sched.startMin),
                                description = "Start time ${IgnoreRules.formatMin(sched.startMin)}",
                                modifier = Modifier.weight(1f),
                            ) {
                                haptics.play(Haptic.Tap)
                                pickingTime = true
                            }
                            Text("–", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                            val overnight = sched.startMin > sched.endMin
                            TimeChip(
                                label = IgnoreRules.formatMin(sched.endMin),
                                sub = if (overnight) "next day" else null,
                                description = "End time ${IgnoreRules.formatMin(sched.endMin)}",
                                modifier = Modifier.weight(1f),
                            ) {
                                haptics.play(Haptic.Tap)
                                pickingTime = false
                            }
                        }
                    }
                }
            }
        },
    )

    pickingTime?.let { isStart ->
        val sched = (rule as? IgnoreRule.Schedule) ?: lastSchedule
        val initial = if (isStart) sched.startMin else sched.endMin
        val state = rememberTimePickerState(initialHour = initial / 60, initialMinute = initial % 60, is24Hour = false)
        AlertDialog(
            onDismissRequest = { pickingTime = null },
            title = { Text(if (isStart) "Start ignoring" else "Stop ignoring") },
            text = { TimePicker(state) },
            confirmButton = {
                Button(onClick = {
                    haptics.play(Haptic.Segment)
                    val pickedMin = state.hour * 60 + state.minute
                    val next = if (isStart) sched.copy(startMin = pickedMin, allDay = false) else sched.copy(endMin = pickedMin, allDay = false)
                    onRule(next)
                    pickingTime = null
                }) { Text("Set") }
            },
            dismissButton = {
                TextButton(onClick = { pickingTime = null }) { Text("Cancel") }
            },
        )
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

    /**
     * When they pick up, from your calls to them that they answered: "Usually picks up in the evening". Only with 5 or
     * more answered and one part of the day holding at least half of them; their calls to you don't count.
     */
    fun bestTime(calls: List<CallEntry>, zone: ZoneId = ZoneId.systemDefault()): String? {
        val answered = calls.filter { it.kind == Kind.Outgoing && it.durationSec > 0 && !it.whatsApp }
        if (answered.size < 5) return null
        val parts = answered.groupingBy { call ->
            when (Instant.ofEpochMilli(call.date).atZone(zone).hour) {
                in 5..11 -> "in the morning"
                in 12..16 -> "in the afternoon"
                in 17..20 -> "in the evening"
                else -> "at night"
            }
        }.eachCount()
        val (part, count) = parts.maxBy { it.value }
        return if (count * 2 >= answered.size) "Usually picks up $part" else null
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

internal object CardSettle {
    /** how much further the list can scroll down from here, in pixels */
    fun room(info: LazyListLayoutInfo): Float {
        val last = info.visibleItemsInfo.lastOrNull() ?: return 0f
        if (last.index < info.totalItemsCount - 1) return Float.MAX_VALUE
        return (last.offset + last.size + info.afterContentPadding - info.viewportEndOffset).toFloat().coerceAtLeast(0f)
    }
}

/**
 * Quiet M3 Expressive loading pill shown after a brief 100 ms grace delay while opening a contact card
 * (decoding a full-res display photo or loading contacts/texts), so slower fetches never feel stuck.
 */
@Composable
internal fun CardLoadingOverlay(onDismiss: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(100)
        visible = true
    }
    if (!visible) return
    val scheme = MaterialTheme.colorScheme
    val pillBg = if (io.github.jaswantk917.sheet.LocalDarkTheme.current) scheme.surfaceContainerHigh else scheme.surfaceContainerLowest
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(pillBg)
                    .border(1.dp, scheme.outlineVariant.copy(alpha = 0.55f), CircleShape)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LoadingIndicator(Modifier.size(28.dp), color = scheme.primary)
                Spacer(Modifier.width(12.dp))
                Text("Loading photo…", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
            }
        }
    }
}

