package io.github.jaswantk917.chitthi.ui.thread

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import io.github.jaswantk917.ghanti.data.ActiveSim
import io.github.jaswantk917.ghanti.data.Sims
import io.github.jaswantk917.ghanti.ui.util.motionDelay
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterNotNull
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.Stable
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import io.github.jaswantk917.chitthi.model.MmsPart
import io.github.jaswantk917.chitthi.model.Scheduled
import io.github.jaswantk917.chitthi.send.SmsSender
import io.github.jaswantk917.chitthi.ui.util.onLongPress
import io.github.jaswantk917.chitthi.ui.util.laterLabel
import io.github.jaswantk917.chitthi.ui.components.pressMorph
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import io.github.jaswantk917.ghanti.ui.util.landing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.ScheduleSend
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import io.github.jaswantk917.chitthi.data.SmsStore
import io.github.jaswantk917.chitthi.model.Box as MessageBox
import io.github.jaswantk917.chitthi.model.Message
import io.github.jaswantk917.chitthi.model.SenderInfo
import io.github.jaswantk917.chitthi.model.Tag
import io.github.jaswantk917.chitthi.model.Verdict
import io.github.jaswantk917.chitthi.notify.Clipboard
import io.github.jaswantk917.chitthi.ui.components.Avatar
import io.github.jaswantk917.chitthi.ui.components.TagRow
import io.github.jaswantk917.chitthi.ui.util.Haptic
import io.github.jaswantk917.chitthi.ui.util.clockTime
import io.github.jaswantk917.chitthi.ui.util.dayLabel
import io.github.jaswantk917.chitthi.ui.util.edgeBlur
import io.github.jaswantk917.chitthi.ui.util.pressScale
import io.github.jaswantk917.chitthi.ui.util.rememberHaptics
import io.github.jaswantk917.chitthi.ui.util.sameDay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

interface ThreadActions {
    fun back()
    fun send(text: String)
    fun send(text: String, subId: Int?) = send(text)
    fun retry(message: Message)
    /** false when not allowed (not the default SMS app) */
    suspend fun delete(message: Message): Boolean
    fun call()
    /** whether this person is on WhatsApp, so the thread can offer to carry on there */
    suspend fun hasWhatsApp(): Boolean = false
    fun whatsApp() {}
    fun more()
    fun contact()
    suspend fun smartReplies(chat: List<Pair<Boolean, String>>): List<String>
    fun schedule(text: String, at: Long)
    fun schedule(text: String, at: Long, subId: Int?) = schedule(text, at)
    fun sendNow(item: Scheduled)
    fun reschedule(item: Scheduled, at: Long)
    fun cancel(item: Scheduled)
}

private sealed interface Item {
    val key: String
    data class Day(val label: String, override val key: String) : Item
    data class Bubble(val message: Message, val verdict: Verdict, val joinsAbove: Boolean, val joinsBelow: Boolean) : Item {
        override val key: String get() = message.key
    }
    data class Pending(val item: Scheduled) : Item {
        override val key: String get() = "scheduled-${item.id}"
    }
}

private const val GROUP_GAP_MS = 3 * 60_000L

private fun rows(messages: List<Message>, verdict: (Message) -> Verdict): List<Item> {
    val out = ArrayList<Item>(messages.size + 8)
    messages.forEachIndexed { i, m ->
        val prev = messages.getOrNull(i - 1)
        val next = messages.getOrNull(i + 1)
        if (prev == null || !sameDay(prev.date, m.date)) out += Item.Day(dayLabel(m.date), "day-${m.key}")
        fun joins(other: Message?) = other != null && other.incoming == m.incoming &&
            kotlin.math.abs(other.date - m.date) < GROUP_GAP_MS && sameDay(other.date, m.date)
        out += Item.Bubble(m, verdict(m), joins(prev), joins(next))
    }
    return out.asReversed()
}

@Composable
fun ThreadScreen(
    sender: SenderInfo,
    messages: List<Message>,
    scheduled: List<Scheduled>,
    verdict: (Message) -> Verdict,
    initialText: String,
    actions: ThreadActions,
    targetMessageKey: String? = null,
    showSendLaterHint: Boolean = false,
    onSendLaterUsed: () -> Unit = {},
) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val list = rememberLazyListState()
    val density = LocalDensity.current
    var topHeight by remember { mutableStateOf(72.dp) }
    var bottomHeight by remember { mutableStateOf(88.dp) }
    val initialKeys = remember(sender.key) { messages.map { it.key }.toHashSet() }
    val rows = remember(messages) { rows(messages, verdict) }
    // newest-first like the rest of this reversed list, so the soonest sits just under the last message
    val pending = remember(scheduled) { scheduled.sortedByDescending { it.at }.map { Item.Pending(it) } }
    var draft by rememberSaveable(sender.key) { mutableStateOf(initialText) }
    var sendLater by remember { mutableStateOf(false) }
    var openPending by remember { mutableStateOf<Scheduled?>(null) }
    var retime by remember { mutableStateOf<Scheduled?>(null) }
    var viewerPart by remember { mutableStateOf<MmsPart?>(null) }
    var highlightKey by remember(sender.key, targetMessageKey) { mutableStateOf<String?>(null) }
    val sims by produceState(emptyList<ActiveSim>()) {
        value = withContext(Dispatchers.IO) { Sims.active(context) }
    }
    var selectedSubId by rememberSaveable(sender.key) { mutableStateOf<Int?>(null) }
    LaunchedEffect(sender.key, sims) {
        if (sims.size > 1 && selectedSubId == null) {
            val last = sender.replyAddresses.firstOrNull()?.let { addr ->
                withContext(Dispatchers.IO) { SmsStore.lastSim(context, addr) }
            }
            selectedSubId = sims.firstOrNull { it.subscriptionId == last }?.subscriptionId ?: sims.first().subscriptionId
        }
    }
    val flight = remember { Flight() }
    flight.newestMine = messages.lastOrNull { !it.incoming }?.key

    LaunchedEffect(targetMessageKey, rows.size) {
        val target = targetMessageKey ?: return@LaunchedEffect
        val index = (pending + rows).indexOfFirst { it.key == target }
        if (index >= 0) {
            list.animateScrollToItem(index)
            highlightKey = target
            delay(1_600L)
            highlightKey = null
        }
    }

    val newest = messages.lastOrNull()
    LaunchedEffect(newest?.key) {
        if (newest != null && newest.key !in initialKeys) {
            if (newest.incoming) haptics.play(Haptic.Arrive)
            list.animateScrollToItem(0)
        }
    }
    var pendingCount by remember { mutableIntStateOf(scheduled.size) }
    LaunchedEffect(scheduled.size) {
        if (scheduled.size > pendingCount) list.animateScrollToItem(0)
        pendingCount = scheduled.size
    }

    CompositionLocalProvider(LocalFlight provides flight) {
    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        val isCompactLandscape = maxWidth > maxHeight && maxHeight < 520.dp
        val layoutDir = LocalLayoutDirection.current
        val horizontalSafe = WindowInsets.displayCutout
            .union(WindowInsets.navigationBars)
            .only(WindowInsetsSides.Horizontal)
            .asPaddingValues()
        val safeStart = horizontalSafe.calculateStartPadding(layoutDir)
        val safeEnd = horizontalSafe.calculateEndPadding(layoutDir)

        LazyColumn(
            state = list,
            reverseLayout = true,
            contentPadding = PaddingValues(
                top = topHeight + 8.dp,
                bottom = bottomHeight + 8.dp,
                start = 12.dp + safeStart,
                end = 12.dp + safeEnd,
            ),
            modifier = Modifier.fillMaxSize().edgeBlur(top = topHeight, bottom = bottomHeight),
        ) {
            items(pending + rows, key = { it.key }) { row ->
                when (row) {
                    is Item.Pending -> PendingBubble(row.item, onClick = { openPending = row.item }, modifier = Modifier.animateItem())
                    is Item.Day -> DayChip(row.label, Modifier.animateItem())
                    is Item.Bubble -> Bubble(
                        row = row,
                        fresh = row.message.key !in initialKeys,
                        highlighted = row.message.key == highlightKey,
                        onOpenImage = { viewerPart = it },
                        onCopied = { what -> scope.launch { snackbar.showSnackbar("Copied $what") } },
                        actions = actions,
                        onDeleteRefused = { scope.launch { snackbar.showSnackbar("Make Chitthi your SMS app to delete") } },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }

        TopBar(
            sender = sender,
            actions = actions,
            compact = isCompactLandscape,
            modifier = Modifier.align(Alignment.TopCenter).onSizeChanged { topHeight = with(density) { it.height.toDp() } },
        )

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .onSizeChanged { bottomHeight = with(density) { it.height.toDp() } },
        ) {
            SnackbarHost(snackbar)
            if (sender.canReply) {
                Composer(
                    sender = sender,
                    messages = messages,
                    text = draft,
                    onText = { draft = it },
                    sims = sims,
                    selectedSubId = selectedSubId,
                    onSelectSim = { selectedSubId = it },
                    onSendLater = { sendLater = true },
                    actions = actions,
                    showSendLaterHint = showSendLaterHint,
                    onSendLaterUsed = onSendLaterUsed,
                )
            } else {
                NoReplies(sender)
            }
        }
        FlyingText(flight)
    }
    }

    if (sendLater) {
        SendLaterSheet(
            title = "Send later",
            onPick = { at ->
                actions.schedule(draft.trim(), at, selectedSubId)
                draft = ""
                sendLater = false
            },
            onDismiss = { sendLater = false },
        )
    }
    retime?.let { item ->
        SendLaterSheet(
            title = "Change time",
            onPick = { at -> actions.reschedule(item, at); retime = null },
            onDismiss = { retime = null },
        )
    }
    openPending?.let { item ->
        PendingSheet(
            item = item,
            onDismiss = { openPending = null },
            onSendNow = { actions.sendNow(item) },
            onChangeTime = { retime = item },
            onEdit = {
                draft = item.body
                actions.cancel(item)
            },
            onDelete = { actions.cancel(item) },
        )
    }
    viewerPart?.let { part ->
        MmsImageViewer(
            part = part,
            onDismiss = { viewerPart = null },
            onFeedback = { msg -> scope.launch { snackbar.showSnackbar(msg) } },
        )
    }
}

@Composable
private fun TopBar(sender: SenderInfo, actions: ThreadActions, compact: Boolean = false, modifier: Modifier = Modifier) {
    val haptics = rememberHaptics()
    val surface = MaterialTheme.colorScheme.surface
    Row(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(0f to surface, 0.75f to surface.copy(alpha = 0.92f), 1f to surface.copy(alpha = 0f)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(
                WindowInsets.displayCutout
                    .union(WindowInsets.navigationBars)
                    .only(WindowInsetsSides.Horizontal),
            )
            .padding(
                start = 8.dp,
                end = 4.dp,
                top = if (compact) 2.dp else 6.dp,
                bottom = if (compact) 6.dp else 14.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val press1 = remember { MutableInteractionSource() }
        FilledTonalIconButton(
            onClick = { haptics.play(Haptic.Tap); actions.back() },
            shape = pressMorph(MaterialShapes.Cookie9Sided, MaterialShapes.Cookie4Sided, press1),
            interactionSource = press1,
        ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
        Spacer(Modifier.width(8.dp))
        // the face and name open the contact, or save the number as one
        val face = remember { MutableInteractionSource() }
        val person = sender.key.startsWith("p:")
        Row(
            Modifier
                .weight(1f)
                .pressScale(face, 0.97f)
                .clip(RoundedCornerShape(24.dp))
                .combinedClickable(interactionSource = face, indication = null, enabled = person, onClick = { haptics.play(Haptic.Tap); actions.contact() }),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(sender, size = 42.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(sender.title, style = MaterialTheme.typography.titleLargeEmphasized, maxLines = 1, overflow = TextOverflow.Ellipsis)
                sender.subtitle?.let {
                    Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
        }
        // a person on WhatsApp: the chat often carries on there, so it's one tap away
        val whatsApp by produceState(false, sender.key) { value = person && actions.hasWhatsApp() }
        AnimatedVisibility(whatsApp, enter = fadeIn() + scaleIn(initialScale = 0.6f)) {
            IconButton(onClick = { haptics.play(Haptic.Tap); actions.whatsApp() }) { Icon(Icons.Rounded.Forum, "Chat on WhatsApp") }
        }
        if (sender.key.startsWith("p:")) {
            IconButton(onClick = { haptics.play(Haptic.Tap); actions.call() }) { Icon(Icons.Rounded.Call, "Call") }
        }
        IconButton(onClick = { haptics.play(Haptic.Tap); actions.more() }) { Icon(Icons.Rounded.MoreVert, "More") }
    }
}

@Composable
private fun DayChip(label: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = 12.dp, vertical = 4.dp),
        )
    }
}

private val urlPattern = Regex("(?i)\\b((?:https?://)?(?:[a-z0-9-]+\\.)+[a-z]{2,}(?:/[^\\s]*)?)")

@Composable
private fun Bubble(
    row: Item.Bubble,
    fresh: Boolean,
    highlighted: Boolean,
    onOpenImage: (MmsPart) -> Unit,
    onCopied: (String) -> Unit,
    actions: ThreadActions,
    onDeleteRefused: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val m = row.message
    val mine = !m.incoming
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    val big = 22.dp
    val small = 6.dp
    val shape = if (mine) {
        RoundedCornerShape(big, if (row.joinsAbove) small else big, if (row.joinsBelow) small else big, big)
    } else {
        RoundedCornerShape(if (row.joinsAbove) small else big, big, big, if (row.joinsBelow) small else big)
    }
    val container = when {
        m.box == MessageBox.Failed -> scheme.errorContainer
        mine -> scheme.primary
        else -> scheme.surfaceContainerHigh
    }
    val content = when {
        m.box == MessageBox.Failed -> scheme.onErrorContainer
        mine -> scheme.onPrimary
        else -> scheme.onSurface
    }
    val highlightAlpha by animateFloatAsState(
        targetValue = if (highlighted) 1f else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "jumpHighlight",
    )
    val flight = LocalFlight.current
    // the text you just sent: its words are flying here from the box, so the bubble waits for them unseen
    val flown = fresh && flight.carries(m)
    val entrance = remember(m.key) { Animatable(if (fresh && !flown) 0f else 1f) }
    LaunchedEffect(m.key) { entrance.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)) }
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier
            .fillMaxWidth()
            .padding(top = if (row.joinsAbove) 2.dp else 8.dp)
            .graphicsLayer {
                val p = entrance.value
                alpha = if (flown) 0f else p.coerceIn(0f, 1f)
                scaleX = 0.7f + 0.3f * p
                scaleY = 0.7f + 0.3f * p
                transformOrigin = TransformOrigin(if (mine) 1f else 0f, 1f)
            },
        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
    ) {
        Box {
            Column(
                Modifier
                    .widthIn(max = 300.dp)
                    .pressScale(interaction, 0.97f)
                    .onGloballyPositioned { if (flown) flight.target = it.boundsInRoot() }
                    .clip(shape)
                    .background(container)
                    .then(
                        if (highlightAlpha > 0.01f) {
                            Modifier
                                .border(2.5.dp, scheme.tertiary.copy(alpha = highlightAlpha), shape)
                                .drawWithContent {
                                    drawContent()
                                    drawRect(scheme.tertiary.copy(alpha = 0.16f * highlightAlpha))
                                }
                        } else Modifier
                    )
                    .combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        hapticFeedbackEnabled = false,
                        onClick = { if (m.box == MessageBox.Failed) actions.retry(m) },
                        onLongClick = { haptics.play(Haptic.Hold); menu = true },
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                if (m.isMms && m.hasImage) MmsImages(m, onOpenImage = onOpenImage)
                if (m.body.isNotBlank()) {
                    Text(
                        annotated(m.body, row.verdict.otp, content, scheme.tertiaryContainer, scheme.onTertiaryContainer) { code ->
                            Clipboard.copyOtp(context, code)
                            haptics.play(Haptic.Copy)
                            onCopied(code)
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = content,
                    )
                }
                val money = row.verdict.tags.filter { it is Tag.Debit || it is Tag.Credit || it is Tag.Bill || it is Tag.Delivery || it is Tag.Travel }
                if (!mine && money.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    TagRow(money)
                }
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, shape = RoundedCornerShape(20.dp)) {
                DropdownMenuItem(
                    text = { Text("Copy text") },
                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                    onClick = {
                        menu = false
                        context.getSystemService(android.content.ClipboardManager::class.java)
                            .setPrimaryClip(android.content.ClipData.newPlainText("Message", m.body))
                        haptics.play(Haptic.Copy)
                        onCopied("message")
                    },
                )
                DropdownMenuItem(
                    text = { Text("Delete") },
                    leadingIcon = { Icon(Icons.Rounded.Delete, null) },
                    onClick = {
                        menu = false
                        scope.launch {
                            if (actions.delete(m)) haptics.play(Haptic.Delete) else { haptics.play(Haptic.Error); onDeleteRefused() }
                        }
                    },
                )
            }
        }
        if (!row.joinsBelow) {
            val status = when (m.box) {
                MessageBox.Sending -> "Sending…"
                MessageBox.Failed -> "Not sent · tap to retry"
                MessageBox.Sent -> "Sent"
                else -> null
            }
            Text(
                listOfNotNull(clockTime(m.date), status).joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = if (m.box == MessageBox.Failed) scheme.error else scheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun MmsImages(m: Message, onOpenImage: (MmsPart) -> Unit) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val parts by produceState(emptyList<MmsPart>(), m.key) {
        value = withContext(Dispatchers.IO) { SmsStore.mmsParts(context, m.id) }
    }
    parts.filter { it.contentType.startsWith("image/") }.forEach { part ->
        AsyncImage(
            model = part.uri,
            contentDescription = "Picture",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .padding(bottom = 6.dp)
                .widthIn(max = 272.dp)
                .heightIn(max = 320.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable { haptics.play(Haptic.Tap); onOpenImage(part) },
        )
    }
}

@Composable
private fun MmsImageViewer(
    part: MmsPart,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit,
) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    var scale by remember(part.uri) { mutableFloatStateOf(1f) }
    var offset by remember(part.uri) { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            AsyncImage(
                model = part.uri,
                contentDescription = "Full screen picture",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(part.uri) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val next = (scale * zoom).coerceIn(1f, 5f)
                            scale = next
                            if (next <= 1.02f) {
                                offset = Offset.Zero
                            } else {
                                val maxX = size.width * (next - 1f) / 2f
                                val maxY = size.height * (next - 1f) / 2f
                                offset = Offset(
                                    (offset.x + pan.x).coerceIn(-maxX, maxX),
                                    (offset.y + pan.y).coerceIn(-maxY, maxY),
                                )
                            }
                        }
                    }
                    .pointerInput(part.uri) {
                        detectTapGestures(
                            onDoubleTap = {
                                haptics.play(Haptic.Tap)
                                if (scale > 1.5f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.6f
                                }
                            },
                        )
                    }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    },
            )
            Row(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.65f), 1f to Color.Transparent))
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { haptics.play(Haptic.Tap); onDismiss() }) {
                    Icon(Icons.Rounded.Close, "Close", tint = Color.White)
                }
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = {
                        haptics.play(Haptic.Tap)
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { shareMmsImage(context, part) }
                            if (!ok) onFeedback("Couldn't share picture")
                        }
                    },
                ) {
                    Icon(Icons.Rounded.Share, "Share", tint = Color.White)
                }
                IconButton(
                    onClick = {
                        haptics.play(Haptic.Copy)
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { saveMmsImage(context, part) }
                            onFeedback(if (ok) "Saved to gallery" else "Couldn't save picture")
                        }
                    },
                ) {
                    Icon(Icons.Rounded.Download, "Save to gallery", tint = Color.White)
                }
            }
        }
    }
}

private fun imageExtension(mime: String): String = when {
    mime.contains("png", ignoreCase = true) -> "png"
    mime.contains("webp", ignoreCase = true) -> "webp"
    mime.contains("gif", ignoreCase = true) -> "gif"
    else -> "jpg"
}

private fun shareMmsImage(context: Context, part: MmsPart): Boolean = runCatching {
    val dir = File(context.cacheDir, "mms").apply { mkdirs() }
    val out = File(dir, "share_${System.currentTimeMillis()}.${imageExtension(part.contentType)}")
    context.contentResolver.openInputStream(part.uri)?.use { input ->
        out.outputStream().use { output -> input.copyTo(output) }
    } ?: return false
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", out)
    val intent = Intent(Intent.ACTION_SEND)
        .setType(part.contentType)
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    val chooser = Intent.createChooser(intent, "Share picture").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(chooser)
    true
}.getOrDefault(false)

private fun saveMmsImage(context: Context, part: MmsPart): Boolean = runCatching {
    val name = "Chitthi_${System.currentTimeMillis()}.${imageExtension(part.contentType)}"
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, name)
        put(MediaStore.Images.Media.MIME_TYPE, part.contentType)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Chitthi")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
    }
    val dest = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
    val copied = context.contentResolver.openInputStream(part.uri)?.use { input ->
        context.contentResolver.openOutputStream(dest)?.use { output ->
            input.copyTo(output)
            true
        }
    } ?: false
    if (!copied) {
        context.contentResolver.delete(dest, null, null)
        return false
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        context.contentResolver.update(dest, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
    }
    true
}.getOrDefault(false)

private fun annotated(
    body: String,
    otp: String?,
    linkColor: androidx.compose.ui.graphics.Color,
    otpBackground: androidx.compose.ui.graphics.Color,
    otpColor: androidx.compose.ui.graphics.Color,
    onOtp: (String) -> Unit,
): AnnotatedString = buildAnnotatedString {
    data class Span(val range: IntRange, val link: LinkAnnotation)
    val spans = ArrayList<Span>()
    urlPattern.findAll(body).forEach { match ->
        val raw = match.value.trimEnd('.', ',', ')')
        val url = if (raw.startsWith("http", ignoreCase = true)) raw else "https://$raw"
        spans += Span(
            match.range.first until match.range.first + raw.length,
            LinkAnnotation.Url(url, TextLinkStyles(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline))),
        )
    }
    if (otp != null) {
        val at = Regex("(?<!\\d)" + Regex.escape(otp) + "(?!\\d)").find(body)
        if (at != null && spans.none { it.range.first <= at.range.last && at.range.first <= it.range.last }) {
            spans += Span(
                at.range,
                LinkAnnotation.Clickable(
                    "otp",
                    TextLinkStyles(SpanStyle(background = otpBackground, color = otpColor, fontWeight = FontWeight.Black)),
                ) { onOtp(otp) },
            )
        }
    }
    var cursor = 0
    spans.sortedBy { it.range.first }.forEach { span ->
        if (span.range.first < cursor) return@forEach
        append(body.substring(cursor, span.range.first))
        withLink(span.link) { append(body.substring(span.range.first, span.range.last + 1)) }
        cursor = span.range.last + 1
    }
    append(body.substring(cursor))
}

@Composable
private fun Composer(
    sender: SenderInfo,
    messages: List<Message>,
    text: String,
    onText: (String) -> Unit,
    sims: List<ActiveSim>,
    selectedSubId: Int?,
    onSelectSim: (Int) -> Unit,
    onSendLater: () -> Unit,
    actions: ThreadActions,
    showSendLaterHint: Boolean = false,
    onSendLaterUsed: () -> Unit = {},
) {
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    val flight = LocalFlight.current
    var suggestions by remember { mutableStateOf(emptyList<String>()) }
    var simMenuOpen by remember { mutableStateOf(false) }
    val last = messages.lastOrNull()
    LaunchedEffect(last?.key) {
        suggestions = emptyList()
        if (last != null && last.incoming && last.body.isNotBlank()) {
            suggestions = actions.smartReplies(messages.takeLast(8).map { !it.incoming to it.body })
        }
    }
    val segInfo = remember(text) { SmsSender.segmentInfo(text) }
    val showCounter = segInfo.segments > 1 || (segInfo.segments == 1 && segInfo.remaining <= 20)
    val showMetaRow = sims.size > 1 || showCounter
    val activeSim = remember(sims, selectedSubId) {
        sims.firstOrNull { it.subscriptionId == selectedSubId } ?: sims.firstOrNull()
    }
    val surface = scheme.surface
    Column(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(0f to surface.copy(alpha = 0f), 0.35f to surface.copy(alpha = 0.92f), 1f to surface))
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
    ) {
        AnimatedVisibility(
            suggestions.isNotEmpty() && text.isEmpty(),
            enter = expandVertically(spring(dampingRatio = 0.7f)) + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.AutoAwesome, "Suggested by Gemini Nano", tint = scheme.primary, modifier = Modifier.size(18.dp))
                suggestions.forEachIndexed { i, suggestion ->
                    var shown by remember(suggestion) { mutableStateOf(false) }
                    LaunchedEffect(suggestion) { motionDelay(i * 70L); shown = true }
                    val s by animateFloatAsState(if (shown) 1f else 0.6f, spring(dampingRatio = 0.5f), label = "chip")
                    SuggestionChip(
                        onClick = { haptics.play(Haptic.Tap); onText(suggestion) },
                        label = { Text(suggestion) },
                        shape = CircleShape,
                        modifier = Modifier.graphicsLayer { scaleX = s; scaleY = s; alpha = ((s - 0.6f) / 0.4f).coerceIn(0f, 1f) },
                    )
                }
            }
        }
        AnimatedVisibility(
            showMetaRow,
            enter = expandVertically(spring(dampingRatio = 0.8f)) + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 4.dp, end = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (sims.size > 1 && activeSim != null) {
                    Box {
                        Surface(
                            color = scheme.surfaceContainerHigh,
                            shape = CircleShape,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { haptics.play(Haptic.Tap); simMenuOpen = true },
                        ) {
                            Row(
                                Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.SimCard,
                                    null,
                                    tint = scheme.primary,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    "SIM ${activeSim.slot} · ${activeSim.label}",
                                    style = MaterialTheme.typography.labelMediumEmphasized,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = simMenuOpen,
                            onDismissRequest = { simMenuOpen = false },
                            shape = RoundedCornerShape(20.dp),
                        ) {
                            sims.forEach { sim ->
                                val picked = sim.subscriptionId == activeSim.subscriptionId
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                "SIM ${sim.slot} · ${sim.label}",
                                                style = MaterialTheme.typography.labelLargeEmphasized,
                                            )
                                            sim.number?.let { num ->
                                                Text(
                                                    num,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = scheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            if (picked) Icons.Rounded.Check else Icons.Rounded.SimCard,
                                            null,
                                            tint = if (picked) scheme.primary else scheme.onSurfaceVariant,
                                        )
                                    },
                                    onClick = {
                                        haptics.play(Haptic.Segment)
                                        onSelectSim(sim.subscriptionId)
                                        simMenuOpen = false
                                    },
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                if (showCounter) {
                    val label = if (segInfo.segments > 1) {
                        "${segInfo.remaining} left · ${segInfo.segments} SMS"
                    } else {
                        "${segInfo.remaining} left"
                    }
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (segInfo.segments > 1) scheme.tertiary else scheme.onSurfaceVariant,
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.Bottom) {
            TextField(
                value = text,
                onValueChange = onText,
                placeholder = { Text("Message") },
                shape = RoundedCornerShape(28.dp),
                maxLines = 6,
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    focusedContainerColor = scheme.surfaceContainerHigh,
                    unfocusedContainerColor = scheme.surfaceContainerHigh,
                ),
                modifier = Modifier.weight(1f).heightIn(min = 56.dp).onGloballyPositioned { flight.field = it.boundsInRoot() },
            )
            Spacer(Modifier.width(8.dp))
            val canSend = text.isNotBlank()
            val turn by animateFloatAsState(if (canSend) 0f else -40f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium), label = "sendTurn")
            val grow by animateFloatAsState(if (canSend) 1f else 0.86f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium), label = "sendGrow")
            val press2 = remember { MutableInteractionSource() }
            // One-time visual-only kinetic breath revealing long-press to send later (zero text, zero haptics).
            var showingScheduleHint by remember { mutableStateOf(false) }
            var hintedThisSession by remember { mutableStateOf(false) }
            val hintScale = remember { Animatable(1f) }
            LaunchedEffect(canSend, showSendLaterHint) {
                if (!canSend || !showSendLaterHint) {
                    showingScheduleHint = false
                    if (hintScale.value != 1f) hintScale.snapTo(1f)
                    return@LaunchedEffect
                }
                if (hintedThisSession) return@LaunchedEffect
                hintedThisSession = true
                motionDelay(650L)
                showingScheduleHint = true
                hintScale.animateTo(1.10f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow))
                hintScale.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium))
                motionDelay(850L)
                showingScheduleHint = false
            }
            FilledIconButton(
                onClick = {
                    haptics.play(Haptic.Send)
                    flight.launch(text.trim())
                    actions.send(text.trim(), selectedSubId)
                    onText("")
                },
                enabled = canSend,
                shape = pressMorph(MaterialShapes.Cookie9Sided, MaterialShapes.Cookie4Sided, press2),
                interactionSource = press2,
                modifier = Modifier
                    .size(56.dp)
                    .graphicsLayer {
                        val s = grow * hintScale.value
                        scaleX = s
                        scaleY = s
                        rotationZ = turn
                    }
                    // hold to send later, like Messages
                    .onLongPress {
                        if (canSend) {
                            onSendLaterUsed()
                            haptics.play(Haptic.Hold)
                            onSendLater()
                        }
                    },
            ) {
                Crossfade(showingScheduleHint, label = "sendIcon") { schedule ->
                    Icon(
                        if (schedule) Icons.Rounded.ScheduleSend else Icons.AutoMirrored.Rounded.Send,
                        "Send",
                    )
                }
            }
        }
    }
}

@Composable
private fun NoReplies(sender: SenderInfo) {
    Box(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Lock, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(8.dp))
            Text("${sender.title} doesn't take replies", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** a scheduled message: on the sender's side like a sent one, quieter, with when it goes */
@Composable
private fun PendingBubble(item: Scheduled, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberHaptics()
    val interaction = remember { MutableInteractionSource() }
    val entrance = remember(item.id) { Animatable(0f) }
    LaunchedEffect(item.id) { entrance.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)) }
    Column(
        modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .graphicsLayer {
                val p = entrance.value
                alpha = p.coerceIn(0f, 1f)
                scaleX = 0.7f + 0.3f * p
                scaleY = 0.7f + 0.3f * p
                transformOrigin = TransformOrigin(1f, 1f)
            },
        horizontalAlignment = Alignment.End,
    ) {
        Text(
            item.body,
            style = MaterialTheme.typography.bodyLarge,
            color = scheme.onPrimaryContainer,
            modifier = Modifier
                .widthIn(max = 300.dp)
                .pressScale(interaction, 0.97f)
                .clip(RoundedCornerShape(22.dp))
                .background(scheme.primaryContainer)
                .clickable(interactionSource = interaction, indication = null) { haptics.play(Haptic.Tap); onClick() }
                .padding(horizontal = 14.dp, vertical = 10.dp),
        )
        Row(Modifier.padding(top = 4.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Schedule, null, tint = scheme.primary, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("Sends ${laterLabel(item.at)}", style = MaterialTheme.typography.labelMedium, color = scheme.primary)
        }
    }
}

@Composable
private fun PendingSheet(
    item: Scheduled,
    onDismiss: () -> Unit,
    onSendNow: () -> Unit,
    onChangeTime: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    fun close(then: () -> Unit) {
        scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss(); then() }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 20.dp)) {
            Text(
                "Sends ${laterLabel(item.at)}",
                style = MaterialTheme.typography.headlineSmallEmphasized,
                modifier = Modifier.padding(start = 4.dp),
            )
            Text(
                item.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 16.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                SheetRow(Icons.AutoMirrored.Rounded.Send, "Send now", null, 0, 4, onClick = {
                    haptics.play(Haptic.Send)
                    close(onSendNow)
                })
                SheetRow(Icons.Rounded.Schedule, "Change time", null, 1, 4, onClick = {
                    haptics.play(Haptic.Tap)
                    close(onChangeTime)
                })
                SheetRow(Icons.Rounded.Edit, "Edit", "Back into the message box", 2, 4, onClick = {
                    haptics.play(Haptic.Tap)
                    close(onEdit)
                })
                SheetRow(Icons.Rounded.Delete, "Delete", null, 3, 4, tint = MaterialTheme.colorScheme.error, onClick = {
                    haptics.play(Haptic.Delete)
                    close(onDelete)
                })
            }
        }
    }
}

/**
 * A text you've just sent, on its way from the box you typed it in to its bubble: the words lift off where they
 * were, rise and reshape into the bubble, warming to its colour, and the real bubble takes over as they land.
 */
@Stable
internal class Flight {
    var text by mutableStateOf<String?>(null)
        private set
    var id by mutableIntStateOf(0)
        private set
    /** the typing box, on screen */
    var field by mutableStateOf(Rect.Zero)
    var from by mutableStateOf(Rect.Zero)
        private set
    /** the bubble it's landing in, on screen; it moves as the list scrolls, and the words follow */
    var target by mutableStateOf<Rect?>(null)
    /** the newest text you'd sent, kept up to date by the screen */
    var newestMine: String? = null
    private var before: String? = null

    fun launch(words: String) {
        before = newestMine
        from = field
        target = null
        text = words
        id++
    }

    fun land() {
        text = null
        target = null
    }

    /** the bubble for the text in flight: yours, newer than any before it was sent, saying the same */
    fun carries(m: Message) = text != null && !m.incoming && m.key != before && m.key == newestMine && m.body.trim() == text
}

internal val LocalFlight = staticCompositionLocalOf { Flight() }

@Composable
private fun FlyingText(flight: Flight) {
    val text = flight.text ?: return
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val density = LocalDensity.current
    val progress = remember(flight.id) { Animatable(0f) }
    LaunchedEffect(flight.id) {
        // waits for its bubble; if none shows (the send failed straight away), the words just go
        val found = withTimeoutOrNull(3_000) { snapshotFlow { flight.target }.filterNotNull().first() }
        if (found != null) progress.animateTo(1f, motion.slowSpatialSpec<Float>().landing())
        flight.land()
    }
    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(Modifier.fillMaxSize().onPlaced { origin = it.positionInRoot() }) {
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            // its colours change a little behind its move, so it's clearly the same words arriving
            color = lerp(scheme.onSurface, scheme.onPrimary, ((progress.value - 0.15f) / 0.6f).coerceIn(0f, 1f)),
            modifier = Modifier
                .widthIn(max = 300.dp)
                .graphicsLayer {
                    val p = progress.value
                    val from = flight.from
                    val to = flight.target
                    // the words start where they sat in the box (its text starts 2 dp further in than a bubble's)
                    val startX = from.left + with(density) { 2.dp.toPx() }
                    val startY = from.top + (from.height - size.height) / 2f
                    val endX = to?.left ?: startX
                    val endY = to?.top ?: startY
                    translationX = androidx.compose.ui.util.lerp(startX, endX, p) - origin.x
                    translationY = androidx.compose.ui.util.lerp(startY, endY, p) - origin.y
                }
                .drawBehind {
                    val c = ((progress.value - 0.15f) / 0.6f).coerceIn(0f, 1f)
                    drawRoundRect(lerp(scheme.surfaceContainerHigh, scheme.primary, c), cornerRadius = CornerRadius(22.dp.toPx()))
                }
                .padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}

