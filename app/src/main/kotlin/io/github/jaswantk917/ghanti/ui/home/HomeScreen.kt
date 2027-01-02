package io.github.jaswantk917.ghanti.ui.home

import android.telecom.PhoneAccountHandle
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.jaswantk917.ghanti.data.ActiveSim
import io.github.jaswantk917.ghanti.data.Birthdays
import io.github.jaswantk917.ghanti.data.CallEntry
import io.github.jaswantk917.ghanti.data.Contact
import io.github.jaswantk917.ghanti.data.HomeState
import io.github.jaswantk917.ghanti.data.Kind
import io.github.jaswantk917.ghanti.data.LocalPictures
import io.github.jaswantk917.ghanti.data.RecentGroup
import io.github.jaswantk917.ghanti.data.RecentRow
import io.github.jaswantk917.ghanti.data.RecentsFilter
import io.github.jaswantk917.ghanti.data.RecentsFiltering
import io.github.jaswantk917.ghanti.data.RecordChoice
import io.github.jaswantk917.ghanti.data.RecordRule
import io.github.jaswantk917.ghanti.data.Sims
import io.github.jaswantk917.ghanti.data.Suggested
import io.github.jaswantk917.ghanti.data.Suggestions
import io.github.jaswantk917.ghanti.signals.DeliveryRules
import io.github.jaswantk917.ghanti.signals.Signal
import io.github.jaswantk917.ghanti.signals.StrangersRing
import io.github.jaswantk917.ghanti.signals.Strength
import io.github.jaswantk917.ghanti.ui.components.Avatar
import io.github.jaswantk917.ghanti.ui.components.AvatarHint
import io.github.jaswantk917.ghanti.ui.components.LocalBirthdays
import io.github.jaswantk917.ghanti.ui.components.MemoSheet
import io.github.jaswantk917.ghanti.ui.components.pressMorph
import io.github.jaswantk917.ghanti.ui.util.Haptic
import io.github.jaswantk917.ghanti.ui.util.clockTime
import io.github.jaswantk917.ghanti.ui.util.dayLabel
import io.github.jaswantk917.ghanti.ui.util.edgeBlur
import io.github.jaswantk917.ghanti.ui.util.motionDelay
import io.github.jaswantk917.ghanti.ui.util.pressScale
import io.github.jaswantk917.ghanti.ui.util.rememberHaptics
import io.github.jaswantk917.ghanti.ui.util.sameDay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

interface HomeActions : ContactCardActions {
    fun call(number: String)
    override fun message(number: String)
    override fun copy(number: String)
    fun block(number: String)
    fun addContact(number: String)
    fun openContact(id: Long)
    /** null: ask which number again */
    fun setUsual(contactId: Long, number: String?)
    /** auto-record this contact's calls, or stop */
    override fun setRecordRule(numbers: List<String>, rule: RecordRule?)
    fun saveMemo(number: String, at: Long, label: String?, note: String)
    fun delete(row: RecentRow)
    /** removes specific call log ids (used by Undo delete and single-entry removal) */
    fun deleteEntries(ids: List<Long>) {}
    /** opens WhatsApp chat for a number (contact row or wa.me fallback) */
    fun openWhatsAppChat(number: String) {}
    /** dials [number] through a specific SIM handle on dual-SIM devices */
    fun callWithSim(number: String, handle: PhoneAccountHandle) = call(number)
    fun keypad()
    fun settings()
    fun openWhatsAppSettings() = settings()
    fun expecting()
    fun makeDefault()
    fun allowNotifications()
    fun allowFullScreen()
    fun recentsSeen()
    /** stop offering this number above Recents, or offer it again */
    override fun hideFace(number: String, hidden: Boolean) {}
    /** a phone call, whatever "Call on WhatsApp" says: the keypad, the card's own Call button */
    override fun phoneCall(number: String) = call(number)
    override fun openInContacts(id: Long) = openContact(id)
    override fun whatsApp(row: io.github.jaswantk917.ghanti.data.WhatsApp.Row) {}
    override fun setCallOnWhatsApp(numbers: List<String>, on: Boolean) {}
}

/** Strips pending-deleted call log ids from [rows] for instant optimistic removal + Undo. */
internal fun excludeDeletedEntries(rows: List<RecentRow>, deletedIds: Set<Long>): List<RecentRow> {
    if (deletedIds.isEmpty()) return rows
    return rows.mapNotNull { row ->
        val kept = row.group.entries.filter { it.id !in deletedIds }
        when {
            kept.isEmpty() -> null
            kept.size == row.group.entries.size -> row
            else -> row.copy(
                group = RecentGroup(kept),
                memos = row.memos.filterKeys { it !in deletedIds },
                recordings = row.recordings.filterKeys { it !in deletedIds },
            )
        }
    }
}

/** Searches Recents across caller title/name, phone digits, confirmed labels, guesses, and notes. */
internal fun filterRecentsByQuery(rows: List<RecentRow>, query: String): List<RecentRow> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return rows
    val digits = q.filter(Char::isDigit)
    return rows.filter { row ->
        row.title.lowercase().contains(q) ||
            (row.name?.lowercase()?.contains(q) == true) ||
            (row.label?.lowercase()?.contains(q) == true) ||
            (row.before?.lowercase()?.contains(q) == true) ||
            (row.outcome?.guess?.brief?.lowercase()?.contains(q) == true) ||
            row.memos.values.any { it.note.lowercase().contains(q) || it.label?.lowercase()?.contains(q) == true } ||
            (digits.length >= 2 && row.group.number.filter(Char::isDigit).contains(digits))
    }
}

/** Formats call duration cleanly without truncating minutes or overflowing hours ("45s", "1m 55s", "2 min", "1h 25m"). */
internal fun talkTime(sec: Long): String = when {
    sec < 60 -> "${sec}s"
    sec < 3_600 -> {
        val m = sec / 60
        val s = sec % 60
        if (s == 0L) "$m min" else "${m}m ${s}s"
    }
    else -> {
        val h = sec / 3_600
        val m = (sec % 3_600) / 60
        if (m == 0L) "${h}h" else "${h}h ${m}m"
    }
}

/** [screensCalls]: Android asks the "Caller ID & spam app" whether a call rings, a separate role from the phone app */
data class Setup(val isPhoneApp: Boolean, val screensCalls: Boolean, val readsNotifications: Boolean, val silencing: Boolean, val showsOverLock: Boolean = true) {
    val ready get() = isPhoneApp && screensCalls
}

private val tabs = listOf("Recents", "Contacts")

@Composable
/** [record]: everyone's record rules and the setting, or null without Tring++ */
fun HomeScreen(
    state: HomeState,
    setup: Setup,
    expecting: List<Signal>,
    usual: Map<Long, String>,
    actions: HomeActions,
    record: RecordChoice? = null,
    hiddenFaces: Set<String> = emptySet(),
    strangersRingUntil: Long = 0L,
    hideOldDeliveries: Boolean = false,
    whatsAppMode: Boolean = false,
    now: Long = System.currentTimeMillis(),
    initialFiltersOpen: Boolean = false,
    modifier: Modifier = Modifier,
    hideSettings: Boolean = false,
    pagerScrollEnabled: Boolean = true,
    onSettingsBoundsChanged: (Rect) -> Unit = {},
) {
    val today = remember(now) { Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate() }
    val birthdays = remember(state.contacts, today) { state.contacts.filter { Birthdays.isToday(it.birthday, today) }.map { it.id }.toSet() }
    CompositionLocalProvider(LocalBirthdays provides birthdays) {
        HomeBody(
            state = state,
            setup = setup,
            expecting = expecting,
            usual = usual,
            actions = actions,
            record = record,
            hiddenFaces = hiddenFaces,
            strangersRingUntil = strangersRingUntil,
            hideOldDeliveries = hideOldDeliveries,
            whatsAppMode = whatsAppMode,
            now = now,
            initialFiltersOpen = initialFiltersOpen,
            modifier = modifier,
            hideSettings = hideSettings,
            pagerScrollEnabled = pagerScrollEnabled,
            onSettingsBoundsChanged = onSettingsBoundsChanged,
        )
    }
}

@Composable
private fun HomeBody(
    state: HomeState,
    setup: Setup,
    expecting: List<Signal>,
    usual: Map<Long, String>,
    actions: HomeActions,
    record: RecordChoice?,
    hiddenFaces: Set<String>,
    strangersRingUntil: Long,
    hideOldDeliveries: Boolean,
    whatsAppMode: Boolean,
    now: Long,
    initialFiltersOpen: Boolean,
    modifier: Modifier = Modifier,
    hideSettings: Boolean = false,
    pagerScrollEnabled: Boolean = true,
    onSettingsBoundsChanged: (Rect) -> Unit = {},
) {
    val pager = rememberPagerState { tabs.size }
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val haptics = rememberHaptics()
    val density = LocalDensity.current
    var headerHeight by remember { mutableStateOf(96.dp) }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val recentsList = rememberLazyListState()
    val contactsList = rememberLazyListState()
    val lists = listOf(recentsList, contactsList)
    val current = lists[pager.currentPage]
    // the title scrolls away and comes back on any scroll up; any open filter bar stays
    var titleHeight by remember { mutableFloatStateOf(0f) }
    var collapse by remember { mutableFloatStateOf(0f) }
    // contacts search hides the same way, unless something's typed in it
    var query by rememberSaveable { mutableStateOf("") }
    var searchHeight by remember { mutableFloatStateOf(0f) }
    var searchHide by remember { mutableFloatStateOf(0f) }
    // recents filter chip bar & search stay tucked away until opened or active
    var filter by rememberSaveable { mutableStateOf(RecentsFilter.All) }
    var filtersOpen by rememberSaveable { mutableStateOf(initialFiltersOpen) }
    var recentsQuery by rememberSaveable { mutableStateOf("") }
    var recentsSearchOpen by rememberSaveable { mutableStateOf(false) }
    val availableFilters = remember(record != null) { RecentsFilter.available(hasRecorder = record != null) }
    LaunchedEffect(availableFilters) {
        if (filter !in availableFilters) filter = RecentsFilter.All
    }
    var lastFilter by remember { mutableStateOf(filter) }

    // Delayed-commit Undo delete: hides rows optimistically and deletes after snackbar timeout
    var pendingDeleted by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingCommit by remember { mutableStateOf<Pair<List<Long>, Job>?>(null) }
    fun commitEntries(ids: List<Long>) {
        actions.deleteEntries(ids)
    }
    fun flushPendingDelete() {
        val prev = pendingCommit ?: return
        pendingCommit = null
        prev.second.cancel()
        commitEntries(prev.first)
        pendingDeleted = pendingDeleted - prev.first.toSet()
    }
    DisposableEffect(Unit) {
        onDispose {
            pendingCommit?.let { (ids, job) ->
                job.cancel()
                commitEntries(ids)
            }
        }
    }
    fun requestDelete(ids: List<Long>, message: String) {
        if (ids.isEmpty()) return
        flushPendingDelete()
        pendingDeleted = pendingDeleted + ids
        val job = scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(message, actionLabel = "Undo", duration = SnackbarDuration.Short)
            pendingCommit = null
            if (result == SnackbarResult.ActionPerformed) {
                pendingDeleted = pendingDeleted - ids.toSet()
            } else {
                commitEntries(ids)
                pendingDeleted = pendingDeleted - ids.toSet()
            }
        }
        pendingCommit = ids to job
    }
    val activeRecents = remember(state.recents, pendingDeleted) { excludeDeletedEntries(state.recents, pendingDeleted) }
    val filterCounts = remember(activeRecents, availableFilters, hideOldDeliveries, now) {
        availableFilters.filter { it != RecentsFilter.All }.associateWith { f ->
            RecentsFiltering.apply(activeRecents, f, hideOldDeliveries, now).size
        }
    }

    // Preserve bold highlight on newly missed calls for this session even after recentsSeen() clears Calls.NEW
    var unseenMissed by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val freshlyNewMissed = remember(state.recents) {
        state.recents.flatMap { it.group.entries }.filter { it.kind == Kind.Missed && it.isNew }.map { it.id }
    }
    LaunchedEffect(freshlyNewMissed) {
        if (freshlyNewMissed.isNotEmpty()) unseenMissed = unseenMissed + freshlyNewMissed
    }

    // the bottom dock + keypad follow the way you've kept scrolling, not every twitch: catching a
    // fling starts a drag with no slop, so a finger's wobble scrolls back a pixel or two
    var dockOpen by remember { mutableStateOf(true) }
    val dockSlop = with(density) { 48.dp.toPx() }
    val collapser = remember {
        object : NestedScrollConnection {
            private var run = 0f

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                val dy = consumed.y
                if (dy != 0f) {
                    if (dy > 0f != run > 0f) run = 0f
                    run += dy
                    if (run > dockSlop) dockOpen = true else if (run < -dockSlop) dockOpen = false
                }
                return Offset.Zero
            }

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                collapse = (collapse - available.y).coerceIn(0f, titleHeight)
                if (query.isEmpty()) searchHide = (searchHide - available.y).coerceIn(0f, searchHeight)
                return Offset.Zero
            }
        }
    }
    // a collapsed header over a list sitting at its top leaves a gap the title's height:
    // the page off screen scrolls with the header, and one too short to do that opens the header on arrival
    LaunchedEffect(pager) {
        snapshotFlow { pager.currentPage to collapse }.collect { (page, c) ->
            lists.forEachIndexed { i, list ->
                if (i != page && list.firstVisibleItemIndex == 0 && list.firstVisibleItemScrollOffset < c) list.scrollToItem(0, c.toInt())
            }
        }
    }
    val reveal = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    LaunchedEffect(filter) {
        if (filter == lastFilter) return@LaunchedEffect
        lastFilter = filter
        recentsList.scrollToItem(0)
        if (collapse > 0f) animate(collapse, 0f, animationSpec = reveal) { v, _ -> collapse = v }
    }
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { page ->
            dockOpen = true
            val list = lists[page]
            if (list.firstVisibleItemIndex == 0 && list.firstVisibleItemScrollOffset < collapse) {
                animate(collapse, list.firstVisibleItemScrollOffset.toFloat(), animationSpec = reveal) { v, _ -> collapse = v }
            }
            if (page == 1 && searchHide > 0f) animate(searchHide, 0f, animationSpec = reveal) { v, _ -> searchHide = v }
        }
    }
    val imeOpen = WindowInsets.ime.getBottom(density) > 0
    val dockVisible by remember(current, imeOpen) {
        derivedStateOf {
            shouldShowGhantiDock(
                scrollOpen = dockOpen,
                atTop = current.firstVisibleItemIndex == 0,
                imeVisible = imeOpen,
            )
        }
    }

    // the search field keeps focus otherwise, and Android brings its keyboard back over Recents or on return to the app
    val focus = LocalFocusManager.current
    LaunchedEffect(pager) {
        snapshotFlow { pager.currentPage }.distinctUntilChanged().drop(1).collect { page ->
            haptics.play(Haptic.Segment)
            focus.clearFocus()
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { focus.clearFocus() }
    LaunchedEffect(pager.currentPage, state.recents.size) { if (pager.currentPage == 0) actions.recentsSeen() }
    // back on Recents clears search first, then filter/bar; back from Contacts clears search then returns to Recents
    BackHandler(enabled = pagerScrollEnabled && pager.currentPage == 0 && (recentsSearchOpen || recentsQuery.isNotEmpty() || filter != RecentsFilter.All || filtersOpen)) {
        when {
            recentsQuery.isNotEmpty() -> recentsQuery = ""
            recentsSearchOpen -> { recentsSearchOpen = false; focus.clearFocus() }
            else -> { filter = RecentsFilter.All; filtersOpen = false }
        }
    }
    BackHandler(enabled = pagerScrollEnabled && pager.currentPage == 1) {
        if (query.isNotEmpty()) query = "" else scope.launch { pager.animateScrollToPage(0) }
    }

    BoxWithConstraints(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).nestedScroll(collapser)) {
        val isCompactLandscape = maxWidth > maxHeight && maxHeight < 520.dp
        val layoutDir = LocalLayoutDirection.current
        val horizontalSafe = WindowInsets.displayCutout
            .union(WindowInsets.navigationBars)
            .only(WindowInsetsSides.Horizontal)
            .asPaddingValues()
        val safeStart = horizontalSafe.calculateStartPadding(layoutDir)
        val safeEnd = horizontalSafe.calculateEndPadding(layoutDir)
        val activeDockHeight = if (isCompactLandscape) GHANTI_DOCK_HEIGHT_COMPACT else GHANTI_DOCK_HEIGHT
        val activeDockClearance = if (isCompactLandscape) GHANTI_DOCK_CLEARANCE_COMPACT else GHANTI_DOCK_CLEARANCE
        val listBottomPad = navBottom + activeDockHeight + activeDockClearance + 28.dp

        if (!state.loaded) {
            LoadingIndicator(Modifier.align(Alignment.Center))
        } else {
            HorizontalPager(
                state = pager,
                userScrollEnabled = pagerScrollEnabled,
                beyondViewportPageCount = 1,
                // on Contacts the blur reaches down past the search bar too
                modifier = Modifier.fillMaxSize().edgeBlur(
                    top = {
                        val onContacts = (pager.currentPage + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
                        headerHeight + with(density) { ((searchHeight - searchHide) * onContacts - collapse).toDp() }
                    },
                    bottom = navBottom + 24.dp,
                ),
            ) { page ->
                val padding = PaddingValues(start = safeStart, end = safeEnd, top = headerHeight + 4.dp, bottom = listBottomPad)
                if (page == 0) {
                    RecentsPage(
                        recents = activeRecents,
                        contacts = state.contacts,
                        sims = state.sims,
                        usual = usual,
                        hiddenFaces = hiddenFaces,
                        unseenMissed = unseenMissed,
                        setup = setup,
                        list = recentsList,
                        padding = padding,
                        actions = actions,
                        elsewhere = state.whatsAppCalls,
                        filter = filter,
                        searchQuery = recentsQuery,
                        hideOldDeliveries = hideOldDeliveries,
                        now = now,
                        onSelectFilter = { next ->
                            filter = next
                            if (next != RecentsFilter.All) filtersOpen = true
                        },
                        onClearSearch = { recentsQuery = "" },
                        onMarkRowSeen = { row -> unseenMissed = unseenMissed - row.group.entries.map { it.id }.toSet() },
                        onDeleteIds = ::requestDelete,
                    ) { person ->
                        actions.hideFace(person.number, true)
                        scope.launch {
                            snackbar.currentSnackbarData?.dismiss()
                            val result = snackbar.showSnackbar("${person.name ?: person.number} won't be suggested", actionLabel = "Undo", duration = SnackbarDuration.Long)
                            if (result == SnackbarResult.ActionPerformed) actions.hideFace(person.number, false)
                        }
                    }
                } else {
                    val searchDp = with(density) { searchHeight.toDp() }
                    ContactsPage(
                        contacts = state.contacts,
                        query = query,
                        usual = usual,
                        list = contactsList,
                        padding = PaddingValues(start = safeStart, end = safeEnd, top = headerHeight + searchDp - 8.dp, bottom = listBottomPad),
                        actions = actions,
                        record = record,
                        onRemoveFavoriteWithUndo = { contact ->
                            actions.setStarred(contact.id, false)
                            scope.launch {
                                snackbar.currentSnackbarData?.dismiss()
                                val res = snackbar.showSnackbar(
                                    "Removed ${contact.name.substringBefore(' ')} from favourites",
                                    actionLabel = "Undo",
                                    duration = SnackbarDuration.Short,
                                )
                                if (res == SnackbarResult.ActionPerformed) actions.setStarred(contact.id, true)
                            }
                        },
                    )
                }
            }
            // slides in with the Contacts page and tucks under the header as you scroll down
            val backdrop = MaterialTheme.colorScheme.surface
            ContactSearch(
                query, { query = it }, backdrop,
                Modifier
                    .onSizeChanged { searchHeight = it.height.toFloat() }
                    .graphicsLayer {
                        val onContacts = (pager.currentPage + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
                        translationX = (1f - onContacts) * size.width
                        translationY = headerHeight.toPx() - collapse - searchHide
                        // cut at the header's edge so it slides under the collapsed header instead of showing through
                        clip = true
                        shape = GenericShape { box, _ -> addRect(Rect(0f, searchHide, box.width, box.height)) }
                    },
            )
        }

        Header(
            selected = pager.currentPage,
            setup = setup,
            expecting = expecting,
            strangersRingUntil = strangersRingUntil,
            whatsAppMode = whatsAppMode,
            now = now,
            filter = filter,
            filtersOpen = filtersOpen,
            availableFilters = availableFilters,
            filterCounts = filterCounts,
            recentsSearchOpen = recentsSearchOpen,
            recentsQuery = recentsQuery,
            onToggleRecentsSearch = {
                if (recentsSearchOpen || recentsQuery.isNotEmpty()) {
                    recentsQuery = ""
                    recentsSearchOpen = false
                    focus.clearFocus()
                } else {
                    recentsSearchOpen = true
                    if (collapse > 0f) scope.launch { animate(collapse, 0f, animationSpec = reveal) { v, _ -> collapse = v } }
                }
            },
            onRecentsQueryChange = { recentsQuery = it },
            onToggleFilters = {
                if (filter != RecentsFilter.All) {
                    filter = RecentsFilter.All
                    filtersOpen = false
                } else {
                    filtersOpen = !filtersOpen
                }
            },
            onFilterChange = { next ->
                filter = next
            },
            actions = actions,
            collapse = { collapse },
            joinBelow = {
                val onContacts = (pager.currentPage + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
                onContacts * if (searchHeight > 0f) 1f - searchHide / searchHeight else 0f
            },
            onTitleHeight = { titleHeight = it.toFloat() },
            compact = isCompactLandscape,
            hideSettings = hideSettings,
            onSettingsBoundsChanged = onSettingsBoundsChanged,
            modifier = Modifier.onSizeChanged { headerHeight = with(density) { it.height.toDp() } },
        )
        val surface = MaterialTheme.colorScheme.surface
        Box(
            Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars)
                .background(Brush.verticalGradient(listOf(surface.copy(alpha = 0.75f), surface.copy(alpha = 0f)))),
        )

        GhantiDock(
            selectedIndex = pager.currentPage,
            onSelect = { target -> scope.launch { pager.animateScrollToPage(target) } },
            onKeypad = { haptics.play(Haptic.Tap); actions.keypad() },
            visible = dockVisible,
            compact = isCompactLandscape,
            navBottom = navBottom,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = activeDockClearance),
        )
        SnackbarHost(
            snackbar,
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = activeDockHeight + activeDockClearance + 8.dp),
        )
    }
}

@Composable
private fun Header(
    selected: Int,
    setup: Setup,
    expecting: List<Signal>,
    strangersRingUntil: Long,
    whatsAppMode: Boolean,
    now: Long,
    filter: RecentsFilter,
    filtersOpen: Boolean,
    availableFilters: List<RecentsFilter>,
    filterCounts: Map<RecentsFilter, Int>,
    recentsSearchOpen: Boolean,
    recentsQuery: String,
    onToggleRecentsSearch: () -> Unit,
    onRecentsQueryChange: (String) -> Unit,
    onToggleFilters: () -> Unit,
    onFilterChange: (RecentsFilter) -> Unit,
    actions: HomeActions,
    collapse: () -> Float,
    /** 1 while the contacts search sits below: the fade carries on into it instead of clearing */
    joinBelow: () -> Float,
    onTitleHeight: (Int) -> Unit,
    compact: Boolean = false,
    hideSettings: Boolean = false,
    onSettingsBoundsChanged: (Rect) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    val surface = scheme.surface
    val motion = MaterialTheme.motionScheme
    val actionSize = if (compact) 40.dp else 44.dp
    Column(
        modifier
            .fillMaxWidth()
            .graphicsLayer { translationY = -collapse() }
            .drawBehind {
                drawRect(Brush.verticalGradient(0f to surface.copy(alpha = 0.85f), 0.65f to surface.copy(alpha = 0.65f), 1f to surface.copy(alpha = 0.65f * joinBelow())))
            }
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(
                WindowInsets.displayCutout
                    .union(WindowInsets.navigationBars)
                    .only(WindowInsetsSides.Horizontal),
            )
            .padding(bottom = if (compact) 4.dp else 8.dp),
    ) {
        val onStatusClick = {
            haptics.play(Haptic.Tap)
            if (setup.ready) actions.expecting() else actions.makeDefault()
        }
        val onWhatsAppClick = {
            haptics.play(Haptic.Tap)
            actions.openWhatsAppSettings()
        }
        val headerActions: @Composable () -> Unit = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AnimatedVisibility(
                    visible = selected == 0,
                    enter = fadeIn(motion.fastEffectsSpec()) + scaleIn(motion.fastSpatialSpec(), initialScale = 0.85f),
                    exit = fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 0.85f),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val searchActive = recentsSearchOpen || recentsQuery.isNotEmpty()
                        val searchPress = remember { MutableInteractionSource() }
                        FilledTonalIconButton(
                            onClick = {
                                haptics.play(if (searchActive) Haptic.ToggleOff else Haptic.Tap)
                                onToggleRecentsSearch()
                            },
                            shape = pressMorph(MaterialShapes.Circle, MaterialShapes.Cookie6Sided, searchPress),
                            interactionSource = searchPress,
                            colors = if (searchActive) {
                                IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = scheme.primaryContainer,
                                    contentColor = scheme.onPrimaryContainer,
                                )
                            } else {
                                IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = scheme.surfaceContainerHigh,
                                    contentColor = scheme.onSurfaceVariant,
                                )
                            },
                            modifier = Modifier
                                .size(actionSize)
                                .pressScale(searchPress, 0.94f),
                        ) {
                            Icon(
                                if (searchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = if (searchActive) "Close call search" else "Search calls",
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        val filterActive = filtersOpen || filter != RecentsFilter.All
                        val filterPress = remember { MutableInteractionSource() }
                        FilledTonalIconButton(
                            onClick = {
                                haptics.play(if (filter != RecentsFilter.All) Haptic.ToggleOff else Haptic.Tap)
                                onToggleFilters()
                            },
                            shape = pressMorph(MaterialShapes.Circle, MaterialShapes.Cookie6Sided, filterPress),
                            interactionSource = filterPress,
                            colors = if (filterActive) {
                                IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = scheme.primaryContainer,
                                    contentColor = scheme.onPrimaryContainer,
                                )
                            } else {
                                IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = scheme.surfaceContainerHigh,
                                    contentColor = scheme.onSurfaceVariant,
                                )
                            },
                            modifier = Modifier
                                .size(actionSize)
                                .pressScale(filterPress, 0.94f),
                        ) {
                            Icon(
                                if (filter != RecentsFilter.All) Icons.Rounded.Close else Icons.Rounded.FilterList,
                                contentDescription = when {
                                    filter != RecentsFilter.All -> "Clear filter"
                                    filtersOpen -> "Close filters"
                                    else -> "Filter calls"
                                },
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                }
                val press = remember { MutableInteractionSource() }
                FilledTonalIconButton(
                    onClick = { haptics.play(Haptic.Tap); actions.settings() },
                    shape = pressMorph(MaterialShapes.Cookie12Sided, MaterialShapes.Square, press),
                    interactionSource = press,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = scheme.surfaceContainerHigh,
                        contentColor = scheme.onSurfaceVariant,
                    ),
                    modifier = Modifier
                        .size(actionSize)
                        .onGloballyPositioned { coords -> onSettingsBoundsChanged(coords.boundsInRoot()) }
                        .graphicsLayer { alpha = if (hideSettings) 0f else 1f }
                        .pressScale(press, 0.94f),
                ) { Icon(Icons.Outlined.Settings, "Settings", modifier = Modifier.size(if (compact) 19.dp else 21.dp)) }
            }
        }
        Column(
            Modifier
                .onSizeChanged { onTitleHeight(it.height) }
                .graphicsLayer {
                    val p = if (size.height > 0f) collapse() / size.height else 0f
                    alpha = 1f - p
                    scaleX = 1f - 0.08f * p
                    scaleY = 1f - 0.08f * p
                    transformOrigin = TransformOrigin(0f, 1f)
                }
                .fillMaxWidth()
                .padding(
                    start = if (compact) 20.dp else 24.dp,
                    end = 14.dp,
                    top = if (compact) 4.dp else 8.dp,
                    bottom = if (compact) 2.dp else 6.dp,
                ),
        ) {
            if (compact) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        Modifier.weight(1f).padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Ghanti", style = MaterialTheme.typography.headlineMediumEmphasized, maxLines = 1, softWrap = false)
                        Box(Modifier.weight(1f, fill = false)) {
                            StatusLine(setup, expecting, strangersRingUntil, now, onClick = onStatusClick)
                        }
                        AnimatedVisibility(
                            visible = whatsAppMode,
                            enter = fadeIn(motion.fastEffectsSpec()) + scaleIn(motion.fastSpatialSpec(), initialScale = 0.85f),
                            exit = fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 0.85f),
                        ) {
                            WhatsAppModePill(onClick = onWhatsAppClick)
                        }
                    }
                    headerActions()
                }
            } else {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Ghanti",
                        style = MaterialTheme.typography.displaySmallEmphasized,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(1f),
                    )
                    headerActions()
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.weight(1f)) {
                        StatusLine(setup, expecting, strangersRingUntil, now, onClick = onStatusClick)
                    }
                    AnimatedVisibility(
                        visible = whatsAppMode,
                        enter = fadeIn(motion.fastEffectsSpec()) + scaleIn(motion.fastSpatialSpec(), initialScale = 0.85f),
                        exit = fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 0.85f),
                    ) {
                        WhatsAppModePill(onClick = onWhatsAppClick)
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = selected == 0 && (recentsSearchOpen || recentsQuery.isNotEmpty()),
            enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
            exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
        ) {
            TextField(
                value = recentsQuery,
                onValueChange = onRecentsQueryChange,
                placeholder = { Text("Search calls, notes, labels") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    AnimatedVisibility(recentsQuery.isNotEmpty(), enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
                        IconButton(onClick = { onRecentsQueryChange("") }) { Icon(Icons.Rounded.Close, "Clear") }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedContainerColor = scheme.surfaceContainerHigh,
                    unfocusedContainerColor = scheme.surfaceContainerHigh,
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        AnimatedVisibility(
            visible = selected == 0 && (filtersOpen || filter != RecentsFilter.All),
            enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
            exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                availableFilters.forEach { item ->
                    val count = filterCounts[item] ?: 0
                    val chipText = if (item != RecentsFilter.All && count > 0) "${item.label} · $count" else item.label
                    FilterChip(
                        selected = filter == item,
                        onClick = {
                            val next = if (filter == item && item != RecentsFilter.All) RecentsFilter.All else item
                            haptics.play(Haptic.Segment)
                            onFilterChange(next)
                        },
                        label = { Text(chipText, maxLines = 1, softWrap = false) },
                        shape = CircleShape,
                    )
                }
            }
        }
    }
}

/** quiet inline pill shown on the status row when WhatsApp mode is on; tapping jumps to its toggle in Settings */
@Composable
private fun WhatsAppModePill(onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val press = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = scheme.surfaceContainerHigh,
        contentColor = scheme.onSurfaceVariant,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.45f)),
        interactionSource = press,
        modifier = Modifier.pressScale(press, 0.94f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                Icons.Rounded.Forum,
                contentDescription = "WhatsApp mode on",
                tint = scheme.primary,
                modifier = Modifier.size(13.dp),
            )
            Text(
                "WA",
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/** one line that says what Ghanti will do with the next stranger's call; tapping it explains why */
@Composable
private fun StatusLine(
    setup: Setup,
    expecting: List<Signal>,
    strangersRingUntil: Long,
    now: Long,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    fun names(list: List<Signal>) = list.sortedByDescending { it.at }.map { if (it.brand == DeliveryRules.DELIVERY) "A delivery" else it.brand }.distinct().joinToString(", ")
    val live = expecting.filter { it.strength == Strength.Live }
    val (icon, text, tint) = when {
        !setup.isPhoneApp -> Triple(Icons.Rounded.Call, "Tap to make Ghanti your phone app", scheme.primary)
        !setup.screensCalls -> Triple(Icons.Rounded.NotificationsOff, "Tap to let Ghanti silence strangers", scheme.primary)
        strangersRingUntil > now ->
            Triple(Icons.Rounded.NotificationsActive, StrangersRing.status(strangersRingUntil, now), scheme.tertiary)
        live.isNotEmpty() -> Triple(Icons.Rounded.DeliveryDining, "${names(live)} on the way · strangers ring", scheme.tertiary)
        expecting.isNotEmpty() -> Triple(Icons.Rounded.DeliveryDining, "${names(expecting)} due today · strangers ring", scheme.tertiary)
        !setup.silencing -> Triple(Icons.Rounded.NotificationsActive, "Everyone rings", scheme.onSurfaceVariant)
        else -> Triple(Icons.Rounded.NotificationsOff, "Strangers ring silently", scheme.onSurfaceVariant)
    }
    AnimatedContent(text, label = "status") { shown ->
        Row(
            Modifier.clip(CircleShape).combinedClickable(onClick = onClick).padding(vertical = 2.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(shown, style = MaterialTheme.typography.labelLarge, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun RecentsPage(
    recents: List<RecentRow>,
    contacts: List<Contact>,
    sims: List<ActiveSim>,
    usual: Map<Long, String>,
    hiddenFaces: Set<String>,
    unseenMissed: Set<Long>,
    setup: Setup,
    list: androidx.compose.foundation.lazy.LazyListState,
    padding: PaddingValues,
    actions: HomeActions,
    elsewhere: List<CallEntry>,
    filter: RecentsFilter,
    searchQuery: String,
    hideOldDeliveries: Boolean,
    now: Long,
    onSelectFilter: (RecentsFilter) -> Unit,
    onClearSearch: () -> Unit,
    onMarkRowSeen: (RecentRow) -> Unit,
    onDeleteIds: (List<Long>, String) -> Unit,
    onHideFace: (Suggested) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    var memoFor by remember { mutableStateOf<RecentRow?>(null) }
    val playback = rememberRecentsPlayback()
    val haptics = rememberHaptics()
    val density = LocalDensity.current
    val unfilteredVisible = remember(recents, hideOldDeliveries, now) {
        RecentsFiltering.apply(recents, RecentsFilter.All, hideOldDeliveries, now)
    }
    val filtered = remember(recents, unfilteredVisible, filter, hideOldDeliveries, now) {
        if (filter == RecentsFilter.All) unfilteredVisible
        else RecentsFiltering.apply(recents, filter, hideOldDeliveries, now)
    }
    val visible = remember(filtered, searchQuery) {
        filterRecentsByQuery(filtered, searchQuery)
    }
    val showFaces = filter == RecentsFilter.All && searchQuery.isBlank() && visible.isNotEmpty()
    // the faces' height is fixed, so their place is held from the first frame and the list never jumps
    val facesHeight = FACES_FIXED + with(density) { MaterialTheme.typography.labelLarge.lineHeight.toDp() }
    val facesPx = with(density) { facesHeight.roundToPx() }
    // rows under the bottom edge's fade can't be read; one behind the keypad button still shows its name
    val unseenPx = with(density) { (WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp).roundToPx() }
    val held = remember { arrayOfNulls<Pair<List<Pair<String, String>>, Map<String, String>>>(1) }
    val numberOf = remember(unfilteredVisible) {
        val rows = unfilteredVisible.map { it.group.key to DeliveryRules.last10(it.group.number) }
        held[0]?.takeIf { it.first == rows }?.second ?: rows.toMap().also { held[0] = rows to it }
    }
    var measured by remember { mutableStateOf<Pair<Map<String, String>, Set<String>>?>(null) }
    var measuredDims by remember { mutableStateOf(0 to 0) }
    val shown = measured?.takeIf { it.first === numberOf }?.second
    val firstUnfilteredKey = unfilteredVisible.firstOrNull()?.group?.key
    LaunchedEffect(list, numberOf, facesPx, unseenPx, showFaces) {
        if (!showFaces) return@LaunchedEffect
        if (measured?.first === numberOf && measuredDims == (facesPx to unseenPx)) return@LaunchedEffect
        val seen = snapshotFlow {
            val info = list.layoutInfo
            if (list.firstVisibleItemIndex != 0 || info.visibleItemsInfo.isEmpty()) return@snapshotFlow null
            if (firstUnfilteredKey != null && info.visibleItemsInfo.none { it.key == firstUnfilteredKey || it.key == "day-$firstUnfilteredKey" }) return@snapshotFlow null
            val scrolled = list.firstVisibleItemScrollOffset
            val faces = info.visibleItemsInfo.firstOrNull { it.key == FACES_KEY }?.size ?: 0
            val end = info.viewportEndOffset - unseenPx - (facesPx - faces).coerceAtLeast(0)
            info.visibleItemsInfo.filter { it.offset + scrolled + it.size / 2 < end }.mapNotNullTo(HashSet()) { item -> numberOf[item.key]?.takeIf { it.isNotEmpty() } }
        }.filterNotNull().first()
        measured = numberOf to seen
        measuredDims = facesPx to unseenPx
    }
    val anyone = remember(contacts, recents, usual, hiddenFaces, elsewhere, now) {
        Suggestions.pick(contacts, recents, usual, now, hidden = hiddenFaces, elsewhere = elsewhere).isNotEmpty()
    }
    val suggested = remember(contacts, recents, usual, shown, hiddenFaces, elsewhere, now) {
        shown?.let { Suggestions.pick(contacts, recents, usual, now, it, hidden = hiddenFaces, elsewhere = elsewhere) }.orEmpty()
    }
    // the faces leaving still show who they were while they fade
    var lastSuggested by remember { mutableStateOf(suggested) }
    if (suggested.isNotEmpty()) lastSuggested = suggested
    // folding the row away (or filtering it out of sight) stops its recording, rather than leaving sound with no button to stop it
    LaunchedEffect(open, visible) {
        val playingIn = visible.firstOrNull { row -> row.recordings.values.any { it.id == playback.id } }?.group?.key
        if (playback.id != null && playingIn != open) playback.stop()
    }
    LazyColumn(state = list, contentPadding = padding, modifier = Modifier.fillMaxSize()) {
        if (!setup.isPhoneApp) {
            item(key = "setup-phone") {
                SetupCard(
                    "Make Ghanti your phone app",
                    "Strangers stop ringing out loud, unless a delivery is on its way.",
                    "Switch", actions::makeDefault, Modifier.animateItem(),
                )
            }
        } else if (!setup.showsOverLock) {
            item(key = "setup-full-screen") {
                SetupCard(
                    "Show calls on the lock screen",
                    "Android stopped Ghanti from opening the call screen, so calls only arrive as a notification.",
                    "Allow", actions::allowFullScreen, Modifier.animateItem(),
                )
            }
        } else if (!setup.screensCalls) {
            item(key = "setup-screening") {
                SetupCard(
                    "Let Ghanti silence strangers",
                    "Android asks its \"Caller ID & spam app\" which calls ring. Make that Ghanti too.",
                    "Allow", actions::makeDefault, Modifier.animateItem(),
                )
            }
        } else if (!setup.readsNotifications) {
            item(key = "setup-listener") {
                SetupCard(
                    "Let delivery calls through",
                    "Ghanti looks at notifications for words like \"on the way\", so the rider's call rings. Nothing leaves this phone.",
                    "Allow", actions::allowNotifications, Modifier.animateItem(),
                )
            }
        }
        if (recents.isEmpty()) {
            item(key = "empty") { Empty("No calls yet", Modifier.animateItem()) }
        } else {
            item(key = FACES_KEY) {
                val motion = MaterialTheme.motionScheme
                AnimatedVisibility(
                    visible = showFaces && (if (shown == null) anyone else suggested.isNotEmpty()),
                    enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                    exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
                ) {
                    Box(Modifier.fillMaxWidth().height(facesHeight)) {
                        AnimatedVisibility(
                            suggested.isNotEmpty(),
                            enter = fadeIn(motion.fastEffectsSpec()) + scaleIn(motion.fastSpatialSpec(), initialScale = 0.92f),
                            exit = fadeOut(motion.fastEffectsSpec()),
                        ) {
                            AnimatedContent(
                                lastSuggested,
                                contentKey = { people -> people.map { it.number } },
                                transitionSpec = {
                                    if (initialState.isEmpty()) EnterTransition.None togetherWith ExitTransition.None
                                    else fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())
                                },
                                label = "faces",
                            ) { people ->
                                Faces(
                                    people,
                                    onCall = { person ->
                                        haptics.play(Haptic.Send)
                                        actions.call(person.number)
                                    },
                                    onInfo = { person -> person.contactId?.let(actions::openContact) ?: actions.addContact(person.number) },
                                    onHide = onHideFace,
                                )
                            }
                        }
                    }
                }
            }
            if (visible.isEmpty()) {
                item(key = "empty-filtered") {
                    when {
                        searchQuery.isNotBlank() -> EmptyAction("No calls matching \"$searchQuery\"", "Clear search", onClick = onClearSearch, Modifier.animateItem())
                        filter != RecentsFilter.All -> EmptyAction(RecentsFiltering.emptyLabel(filter), "Show all", onClick = { onSelectFilter(RecentsFilter.All) }, Modifier.animateItem())
                        else -> EmptyAction("Only older deliveries", "Show deliveries", onClick = { onSelectFilter(RecentsFilter.Deliveries) }, Modifier.animateItem())
                    }
                }
            }
        }
        visible.forEachIndexed { i, row ->
            if (i == 0 || !sameDay(visible[i - 1].group.latest.date, row.group.latest.date)) {
                item(key = "day-${row.group.key}") { DayHeader(dayLabel(row.group.latest.date), Modifier.animateItem()) }
            }
            item(key = row.group.key) {
                RecentItem(
                    row = row,
                    sims = sims,
                    unseenMissed = unseenMissed,
                    open = open == row.group.key,
                    onToggle = {
                        onMarkRowSeen(row)
                        open = if (open == row.group.key) null else row.group.key
                    },
                    onMemo = { memoFor = row },
                    onCallStarted = { onMarkRowSeen(row) },
                    onDeleteIds = onDeleteIds,
                    actions = actions,
                    playback = playback,
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
    memoFor?.let { row ->
        val latest = row.group.latest
        MemoSheet(
            subtitle = listOf(row.name ?: row.group.number.ifBlank { "Private number" }, dayLabel(latest.date), clockTime(latest.date)).joinToString(" · "),
            stranger = row.name == null && row.group.number.isNotBlank(),
            suggestions = suggestionsFor(row),
            memo = row.memos[latest.id],
            onSave = { label, note -> actions.saveMemo(row.group.number, latest.date, label, note) },
            onDismiss = { memoFor = null },
        )
    }
}

private const val FACES_KEY = "faces"
// the row's and each face's padding, the avatar and the gap under it; the name's line comes on top
private val FACES_FIXED = 12.dp + 16.dp + 56.dp + 6.dp

/** people you might call now, above Recents; a tap rings them, a long press offers who they are or to stop suggesting them */
@Composable
private fun Faces(people: List<Suggested>, modifier: Modifier = Modifier, onCall: (Suggested) -> Unit, onInfo: (Suggested) -> Unit, onHide: (Suggested) -> Unit) {
    val haptics = rememberHaptics()
    var menuFor by remember { mutableStateOf<String?>(null) }
    // each face has a third of the row, however many there are, so a name has all of it before it's cut
    BoxWithConstraints(modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 6.dp)) {
        val slot = maxWidth / 3
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly) {
            people.forEach { person ->
                key(person.number) {
                    val interaction = remember { MutableInteractionSource() }
                    val faceKey = "face:" + person.number
                    val faceAt = remember { mutableStateOf<LayoutCoordinates?>(null) }
                    Box {
                        Column(
                            Modifier
                                .width(slot)
                                .pressScale(interaction, 0.92f)
                                .combinedClickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    hapticFeedbackEnabled = false,
                                    onClickLabel = "Call",
                                    onLongClickLabel = "More",
                                    onLongClick = { haptics.play(Haptic.Hold); menuFor = person.number },
                                    onClick = { onCall(person) },
                                )
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(Modifier.onGloballyPositioned { faceAt.value = it }.graphicsLayer { if (CardOrigin.away == faceKey) alpha = 0f }) {
                                Avatar(person.name, person.photo, person.number, size = 56.dp, picture = LocalPictures.current.of(person.contactId, person.number), birthday = person.birthday)
                                if (person.birthday) BirthdayCake(Modifier.align(Alignment.BottomEnd).offset(x = 6.dp, y = 4.dp))
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                person.name ?: person.number,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = if (person.name == null) TextOverflow.StartEllipsis else TextOverflow.Ellipsis,
                                // a long name gets a little smaller before it's cut
                                autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = MaterialTheme.typography.labelLarge.fontSize, stepSize = 0.5.sp),
                            )
                        }
                        DropdownMenu(expanded = menuFor == person.number, onDismissRequest = { menuFor = null }, shape = RoundedCornerShape(16.dp)) {
                            val saved = person.contactId != null
                            DropdownMenuItem(
                                text = { Text(if (saved) "Contact info" else "Add to contacts") },
                                leadingIcon = { Icon(if (saved) Icons.Rounded.Person else Icons.Rounded.PersonAdd, null) },
                                onClick = {
                                    haptics.play(Haptic.Tap)
                                    menuFor = null
                                    if (saved) CardOrigin.start(faceKey, faceAt.value)
                                    onInfo(person)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Don't suggest") },
                                leadingIcon = { Icon(Icons.Rounded.VisibilityOff, null) },
                                onClick = { haptics.play(Haptic.Tap); menuFor = null; onHide(person) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** it's their birthday: a cake on their face pops in with a bounce, then gives a little wiggle */
@Composable
internal fun BirthdayCake(modifier: Modifier = Modifier, size: Dp = 24.dp) {
    val scheme = MaterialTheme.colorScheme
    val pop = remember { Animatable(0f) }
    val tilt = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        motionDelay(250)
        pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
        repeat(2) {
            tilt.animateTo(-12f, tween(90))
            tilt.animateTo(12f, tween(140))
        }
        tilt.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    }
    Box(
        modifier
            .graphicsLayer { scaleX = pop.value; scaleY = pop.value; rotationZ = tilt.value }
            .size(size)
            .clip(CircleShape)
            .background(scheme.tertiary)
            .border(2.dp, scheme.surface, CircleShape)
            .semantics { contentDescription = "Birthday today" },
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Rounded.Cake, null, tint = scheme.onTertiary, modifier = Modifier.size(size * 0.58f)) }
}

/** what this stranger might have been: the guess at the time, and who they were before */
private fun suggestionsFor(row: RecentRow) =
    (row.outcome?.guess?.brands.orEmpty().map(DeliveryRules::tagFor) + listOfNotNull(row.before)).distinct()

private fun hintFor(tag: String) = when {
    DeliveryRules.isRide(tag) -> AvatarHint.Ride
    tag == "Delivery" || tag.endsWith(" delivery") -> AvatarHint.Delivery
    else -> AvatarHint.None
}

@Composable
private fun RecentItem(
    row: RecentRow,
    sims: List<ActiveSim>,
    unseenMissed: Set<Long>,
    open: Boolean,
    onToggle: () -> Unit,
    onMemo: () -> Unit,
    onCallStarted: () -> Unit,
    onDeleteIds: (List<Long>, String) -> Unit,
    actions: HomeActions,
    playback: RecentsPlayback,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    val latest = row.group.latest
    val silenced = row.outcome?.rang == false && latest.kind == Kind.Missed
    val missed = latest.kind == Kind.Missed && !silenced
    val missedBold = missed && (latest.isNew || latest.id in unseenMissed)
    val interaction = remember { MutableInteractionSource() }
    val guess = row.outcome?.guess
    val label = row.label
    val hint = when {
        label != null -> null
        guess != null -> guess.brief
        row.before != null -> "${row.before} last time"
        else -> null
    }
    val hasNote = row.memos.values.any { it.note.isNotBlank() }
    val face = remember { MutableInteractionSource() }
    var rowMenuOpen by remember { mutableStateOf(false) }
    var simMenuOpen by remember { mutableStateOf(false) }
    val latestSim = remember(latest.phoneAccountId, sims) { Sims.match(latest.phoneAccountId, sims) }
    val dialableSims = remember(sims) { sims.filter { it.handle != null } }
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .rowShade(open),
    ) {
        Box {
            Row(
                Modifier
                    .fillMaxWidth()
                    .pressScale(interaction, 0.98f)
                    .combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        hapticFeedbackEnabled = false,
                        onClick = { haptics.play(Haptic.Tap); onToggle() },
                        onLongClick = { haptics.play(Haptic.Hold); rowMenuOpen = true },
                    )
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val faceKey = "recent:" + row.group.key
                val faceAt = remember { mutableStateOf<LayoutCoordinates?>(null) }
                Avatar(
                    name = row.name, photo = row.photo, seed = row.group.number, size = 48.dp,
                    picture = if (row.name != null) LocalPictures.current.of(number = row.group.number) else null,
                    birthday = row.contactId != null && row.contactId in LocalBirthdays.current,
                    hint = label?.let(::hintFor) ?: guess?.let { if (it.ride) AvatarHint.Ride else AvatarHint.Delivery } ?: AvatarHint.None,
                    modifier = Modifier
                        .onGloballyPositioned { faceAt.value = it }
                        .graphicsLayer { if (CardOrigin.away == faceKey) alpha = 0f }
                        .pressScale(face, 0.88f)
                        .clip(CircleShape)
                        .combinedClickable(
                            interactionSource = face,
                            indication = null,
                            enabled = row.contactId != null || row.group.number.isNotBlank(),
                            onClick = {
                                haptics.play(Haptic.Tap)
                                row.contactId?.let { CardOrigin.start(faceKey, faceAt.value); actions.openContact(it) } ?: actions.addContact(row.group.number)
                            },
                        ),
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            row.title,
                            style = if (missedBold) MaterialTheme.typography.titleMediumEmphasized else MaterialTheme.typography.titleMedium,
                            color = if (missed) scheme.error else scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (row.group.entries.size > 1) {
                            Text("  ${row.group.entries.size}", style = MaterialTheme.typography.titleMedium, color = scheme.onSurfaceVariant)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val (icon, kindLabel) = kindOf(latest.kind, silenced)
                        Icon(icon, null, tint = if (missed) scheme.error else scheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        val tint = if (hint != null) scheme.tertiary else scheme.onSurfaceVariant
                        Text(
                            hint ?: kindLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Text(" · ${clockTime(latest.date)}", style = MaterialTheme.typography.bodyMedium, color = tint, maxLines = 1, softWrap = false)
                        if (latestSim != null) {
                            Spacer(Modifier.width(6.dp))
                            SimSlotPill(latestSim.slot)
                        }
                        if (hasNote) {
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Rounded.Notes, "Has a note", tint = scheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                        }
                        if (row.recordings.isNotEmpty()) {
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Rounded.GraphicEq, "Recorded", tint = scheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                        }
                    }
                }
                if (row.group.number.isNotBlank()) {
                    Box {
                        val press = remember { MutableInteractionSource() }
                        val shape = pressMorph(MaterialShapes.Circle, MaterialShapes.Cookie6Sided, press)
                        Box(
                            Modifier
                                .size(40.dp)
                                .pressScale(press, 0.92f)
                                .clip(shape)
                                .background(scheme.secondaryContainer)
                                .combinedClickable(
                                    interactionSource = press,
                                    indication = LocalIndication.current,
                                    hapticFeedbackEnabled = false,
                                    onClick = { haptics.play(Haptic.Send); onCallStarted(); actions.call(row.group.number) },
                                    onLongClick = if (dialableSims.size > 1) ({ haptics.play(Haptic.Hold); simMenuOpen = true }) else null,
                                )
                                .semantics { contentDescription = "Call" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Call, null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
                        }
                        if (dialableSims.size > 1) {
                            DropdownMenu(expanded = simMenuOpen, onDismissRequest = { simMenuOpen = false }, shape = RoundedCornerShape(18.dp)) {
                                dialableSims.forEach { sim ->
                                    val title = if (sim.label.equals("SIM ${sim.slot}", ignoreCase = true)) sim.label else "SIM ${sim.slot} · ${sim.label}"
                                    DropdownMenuItem(
                                        text = { Text("Call on $title") },
                                        leadingIcon = { Icon(Icons.Rounded.SimCard, null) },
                                        onClick = {
                                            simMenuOpen = false
                                            haptics.play(Haptic.Send)
                                            onCallStarted()
                                            sim.handle?.let { actions.callWithSim(row.group.number, it) }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            DropdownMenu(expanded = rowMenuOpen, onDismissRequest = { rowMenuOpen = false }, shape = RoundedCornerShape(18.dp)) {
                if (row.group.number.isNotBlank()) {
                    DropdownMenuItem(
                        text = { Text("Copy number") },
                        leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                        onClick = { rowMenuOpen = false; haptics.play(Haptic.Copy); actions.copy(row.group.number) },
                    )
                    DropdownMenuItem(
                        text = { Text("WhatsApp") },
                        leadingIcon = { Icon(Icons.Rounded.Chat, null) },
                        onClick = { rowMenuOpen = false; haptics.play(Haptic.Tap); actions.openWhatsAppChat(row.group.number) },
                    )
                }
                if (row.contactId != null) {
                    DropdownMenuItem(
                        text = { Text("Contact card") },
                        leadingIcon = { Icon(Icons.Rounded.Person, null) },
                        onClick = { rowMenuOpen = false; haptics.play(Haptic.Tap); actions.openContact(row.contactId) },
                    )
                } else if (row.group.number.isNotBlank()) {
                    DropdownMenuItem(
                        text = { Text("Save to contacts") },
                        leadingIcon = { Icon(Icons.Rounded.PersonAdd, null) },
                        onClick = { rowMenuOpen = false; haptics.play(Haptic.Tap); actions.addContact(row.group.number) },
                    )
                }
                if (row.group.number.isNotBlank()) {
                    DropdownMenuItem(
                        text = { Text("Block number") },
                        leadingIcon = { Icon(Icons.Rounded.Block, null) },
                        onClick = { rowMenuOpen = false; haptics.play(Haptic.ToggleOn); actions.block(row.group.number) },
                    )
                }
                val entryCount = row.group.entries.size
                DropdownMenuItem(
                    text = { Text(if (entryCount > 1) "Delete all $entryCount calls" else "Delete call") },
                    leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null) },
                    onClick = {
                        rowMenuOpen = false
                        haptics.play(Haptic.Delete)
                        val msg = if (entryCount > 1) "Removed $entryCount calls" else "Removed call"
                        onDeleteIds(row.group.entries.map { it.id }, msg)
                    },
                )
            }
        }
        AnimatedVisibility(open, enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()), exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())) {
            Column(Modifier.padding(bottom = 12.dp).inViewOnOpen()) {
                Column(Modifier.padding(start = 70.dp, end = 12.dp)) {
                    if (row.name == null && label != null && row.group.number.isNotBlank()) {
                        Text(row.group.number, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface, modifier = Modifier.padding(bottom = 4.dp))
                    }
                    val stranger = row.name == null && row.group.number.isNotBlank()
                    val candidates = guess?.brands.orEmpty().map(DeliveryRules::tagFor)
                    if (stranger && label == null && candidates.isNotEmpty()) {
                        Confirm(candidates) { tag ->
                            actions.saveMemo(row.group.number, latest.date, tag, row.memos[latest.id]?.note.orEmpty())
                        }
                    }
                    val multiEntry = row.group.entries.size > 1
                    row.group.entries.forEach { e ->
                        val entrySilenced = row.outcome?.rang == false && e.kind == Kind.Missed
                        val entrySim = Sims.match(e.phoneAccountId, sims)
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                listOfNotNull(
                                    clockTime(e.date),
                                    kindOf(e.kind, entrySilenced).second,
                                    e.durationSec.takeIf { it > 0 }?.let(::talkTime),
                                    entrySim?.let { "SIM ${it.slot}" },
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            if (multiEntry) {
                                Box(
                                    Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            haptics.play(Haptic.Delete)
                                            onDeleteIds(listOf(e.id), "Removed call")
                                        }
                                        .semantics { contentDescription = "Remove this call entry" },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        row.recordings[e.id]?.let { RecordingPlayer(it, playback) }
                        row.memos[e.id]?.note?.takeIf { it.isNotBlank() }?.let { note ->
                            Text(
                                note,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier
                                    .padding(top = 2.dp, bottom = 6.dp)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(scheme.surfaceContainerHighest)
                                    .combinedClickable(onClick = { haptics.play(Haptic.Tap); onMemo() })
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                ) {
                    if (row.group.number.isNotBlank()) Action(Icons.Rounded.Sms, "Message") { actions.message(row.group.number) }
                    if (row.group.number.isNotBlank()) Action(Icons.Rounded.Chat, "WhatsApp") { actions.openWhatsAppChat(row.group.number) }
                    Action(Icons.Rounded.EditNote, "Note") { onMemo() }
                    if (row.name == null && row.group.number.isNotBlank()) Action(Icons.Rounded.PersonAdd, "Save") { actions.addContact(row.group.number) }
                    if (row.group.number.isNotBlank()) Action(Icons.Rounded.Block, "Block", haptic = Haptic.ToggleOn) { actions.block(row.group.number) }
                    val n = row.group.entries.size
                    Action(Icons.Rounded.Delete, "Remove", haptic = Haptic.Delete) {
                        onDeleteIds(row.group.entries.map { it.id }, if (n > 1) "Removed $n calls" else "Removed call")
                    }
                }
            }
        }
    }
}

@Composable
private fun SimSlotPill(slot: Int) {
    val scheme = MaterialTheme.colorScheme
    Text(
        "SIM $slot",
        style = MaterialTheme.typography.labelSmall,
        color = scheme.onSurfaceVariant,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(scheme.surfaceContainerHighest)
            .padding(horizontal = 5.dp, vertical = 1.dp),
    )
}

/** "Was it Ownly delivery?": one tap remembers who called */
@Composable
private fun Confirm(candidates: List<String>, onPick: (String) -> Unit) {
    val haptics = rememberHaptics()
    Column(Modifier.padding(bottom = 8.dp)) {
        Text(
            if (candidates.size == 1) "Was it ${candidates.single()}?" else "Who was it?",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.tertiary,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            candidates.forEach { tag ->
                SuggestionChip(
                    onClick = { haptics.play(Haptic.ToggleOn); onPick(tag) },
                    label = { Text(if (candidates.size == 1) "Yes, remember it" else tag) },
                    icon = { Icon(Icons.Rounded.Check, null, Modifier.size(SuggestionChipDefaults.IconSize)) },
                )
            }
        }
    }
}

private fun kindOf(kind: Kind, silenced: Boolean): Pair<ImageVector, String> = when {
    silenced -> Icons.Rounded.NotificationsOff to "Silenced"
    kind == Kind.Missed -> Icons.AutoMirrored.Rounded.CallMissed to "Missed"
    kind == Kind.Declined -> Icons.AutoMirrored.Rounded.CallMissed to "Declined"
    kind == Kind.Blocked -> Icons.Rounded.Block to "Blocked"
    kind == Kind.Outgoing -> Icons.AutoMirrored.Rounded.CallMade to "Outgoing"
    else -> Icons.AutoMirrored.Rounded.CallReceived to "Incoming"
}

@Composable
private fun Action(icon: ImageVector, label: String, haptic: Haptic = Haptic.Tap, onClick: () -> Unit) {
    val haptics = rememberHaptics()
    val interaction = remember { MutableInteractionSource() }
    Column(
        Modifier
            .widthIn(min = 60.dp)
            .pressScale(interaction, 0.92f)
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                hapticFeedbackEnabled = false,
                onClick = { haptics.play(haptic); onClick() },
            )
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DayHeader(label: String, modifier: Modifier = Modifier) {
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 24.dp, top = 14.dp, bottom = 4.dp),
    )
}

@Composable
private fun SetupCard(title: String, line: String, button: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).clip(RoundedCornerShape(28.dp))
            .background(scheme.primaryContainer).padding(20.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleLargeEmphasized, color = scheme.onPrimaryContainer)
        Spacer(Modifier.height(4.dp))
        Text(line, style = MaterialTheme.typography.bodyMedium, color = scheme.onPrimaryContainer)
        Spacer(Modifier.height(14.dp))
        Button(onClick = { haptics.play(Haptic.Tap); onClick() }) { Text(button) }
    }
}

@Composable
private fun Empty(line: String, modifier: Modifier = Modifier) {
    Text(
        line,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.fillMaxWidth().padding(top = 96.dp),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
}

@Composable
private fun EmptyAction(line: String, button: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = rememberHaptics()
    Column(
        modifier.fillMaxWidth().padding(top = 84.dp, start = 24.dp, end = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            line,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(Modifier.height(14.dp))
        FilledTonalButton(onClick = { haptics.play(Haptic.Tap); onClick() }) { Text(button) }
    }
}

@Composable
private fun ContactsPage(
    contacts: List<Contact>,
    query: String,
    usual: Map<Long, String>,
    list: androidx.compose.foundation.lazy.LazyListState,
    padding: PaddingValues,
    actions: HomeActions,
    record: RecordChoice?,
    onRemoveFavoriteWithUndo: (Contact) -> Unit,
) {
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    var open by rememberSaveable { mutableStateOf<Long?>(null) }
    var picking by remember { mutableStateOf<Contact?>(null) }
    var holding by remember { mutableStateOf<Contact?>(null) }
    var pickingFavorites by remember { mutableStateOf(false) }
    var lastQuery by remember { mutableStateOf(query) }
    LaunchedEffect(query) {
        if (query == lastQuery) return@LaunchedEffect
        lastQuery = query
        list.scrollToItem(0)
    }
    val shown = remember(contacts, query) {
        if (query.isBlank()) contacts
        else {
            val q = query.trim().lowercase()
            val digits = q.filter(Char::isDigit)
            contacts.filter { c ->
                c.name.lowercase().split(' ').any { it.startsWith(q) } || c.name.lowercase().contains(q) ||
                    (digits.length >= 3 && c.numbers.any { it.number.filter(Char::isDigit).contains(digits) })
            }
        }
    }
    val favorites = remember(contacts) { contacts.filter { it.starred } }
    val showFavoritesBlock = query.isBlank() && contacts.isNotEmpty()
    // the letter each list item sits under, in list order, for the scroll thumb's bubble
    val letters = remember(shown, showFavoritesBlock, query) {
        buildList {
            if (showFavoritesBlock) add('★')
            if (shown.isEmpty()) add(null)
            shown.forEachIndexed { i, c ->
                val letter = letterOf(c)
                if (query.isBlank() && (i == 0 || letter != letterOf(shown[i - 1]))) add(letter)
                add(letter)
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(state = list, contentPadding = padding, modifier = Modifier.fillMaxSize()) {
            if (showFavoritesBlock) {
                item(key = "favorites") {
                    if (favorites.isNotEmpty()) {
                        Column(Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, top = 8.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Favourites", style = MaterialTheme.typography.labelLarge, color = scheme.primary, modifier = Modifier.weight(1f))
                                Row(
                                    Modifier
                                        .clip(CircleShape)
                                        .background(scheme.secondaryContainer)
                                        .clickable { haptics.play(Haptic.Tap); pickingFavorites = true }
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.Add, null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add", style = MaterialTheme.typography.labelMedium, color = scheme.onSecondaryContainer)
                                }
                            }
                            Favorites(
                                favorites, usual,
                                onTap = { c ->
                                    val number = c.usualNumber(usual[c.id])
                                    if (number != null) { haptics.play(Haptic.Send); actions.call(number.number) } else { haptics.play(Haptic.Tap); picking = c }
                                },
                                onHold = { c -> haptics.play(Haptic.Hold); holding = c },
                            )
                        }
                    } else {
                        val isAmoled = scheme.surface == Color.Black
                        val shape = RoundedCornerShape(24.dp)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .clip(shape)
                                .background(scheme.surfaceContainerHigh)
                                .then(if (isAmoled) Modifier.border(1.dp, scheme.outlineVariant.copy(alpha = 0.35f), shape) else Modifier)
                                .clickable { haptics.play(Haptic.Tap); pickingFavorites = true }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(38.dp).clip(CircleShape).background(scheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.StarOutline, null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Add favourites", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                                Text("Keep closest people a tap away", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                            }
                            Text(
                                "Add",
                                style = MaterialTheme.typography.labelLarge,
                                color = scheme.onSecondaryContainer,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(scheme.secondaryContainer)
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
            if (shown.isEmpty()) {
                item(key = "empty") {
                    val digits = query.filter(Char::isDigit)
                    if (query.isNotBlank() && digits.length >= 3) {
                        val dialTarget = query.trim()
                        Column(
                            Modifier.fillMaxWidth().padding(top = 72.dp, start = 24.dp, end = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                "No saved contact for \"$dialTarget\"",
                                style = MaterialTheme.typography.titleMedium,
                                color = scheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                            Spacer(Modifier.height(16.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(onClick = { haptics.play(Haptic.Send); actions.phoneCall(dialTarget) }) {
                                    Icon(Icons.Rounded.Call, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Call")
                                }
                                FilledTonalButton(onClick = { haptics.play(Haptic.Tap); actions.addContact(dialTarget) }) {
                                    Icon(Icons.Rounded.PersonAdd, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save")
                                }
                                FilledTonalButton(onClick = { haptics.play(Haptic.Tap); actions.message(dialTarget) }) {
                                    Icon(Icons.Rounded.Sms, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Message")
                                }
                            }
                        }
                    } else {
                        Empty(if (query.isBlank()) "No contacts" else "No one called \"$query\"")
                    }
                }
            }
            shown.forEachIndexed { i, contact ->
                val letter = letterOf(contact)
                if (query.isBlank() && (i == 0 || letter != letterOf(shown[i - 1]))) {
                    item(key = "letter-$letter-${contact.id}") { DayHeader(letter.toString()) }
                }
                item(key = contact.id) {
                    ContactItem(contact, open == contact.id, onToggle = { open = if (open == contact.id) null else contact.id }, actions = actions, record = record, modifier = Modifier.animateItem())
                }
            }
        }
        if (query.isBlank() && shown.size > 30) {
            FastScroller(
                list = list,
                letters = letters,
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding(),
                end = padding.calculateEndPadding(LocalLayoutDirection.current),
            )
        }
    }

    picking?.let { c ->
        PickNumberSheet(
            c,
            onCall = { n, always -> if (always) actions.setUsual(c.id, n.number); actions.call(n.number) },
            onDismiss = { picking = null },
        )
    }
    holding?.let { c ->
        FavoriteSheet(
            c, usual[c.id],
            onCall = actions::call,
            onMessage = actions::message,
            onForget = { actions.setUsual(c.id, null) },
            onOpen = { actions.openContact(c.id) },
            onDismiss = { holding = null },
            onRemoveFavorite = { onRemoveFavoriteWithUndo(c) },
        )
    }
    if (pickingFavorites) {
        AddFavoritesSheet(
            contacts = contacts,
            onToggleStar = actions::setStarred,
            onDismiss = { pickingFavorites = false },
        )
    }
}

private fun letterOf(c: Contact) = c.name.firstOrNull()?.uppercaseChar()?.takeIf { it.isLetter() } ?: '#'

/**
 * A thumb along the right edge: always grabbable from rest and showing while the list moves.
 * Dragging flies through the alphabet with the current letter in a bubble beside your thumb.
 */
@Composable
private fun FastScroller(
    list: androidx.compose.foundation.lazy.LazyListState,
    letters: List<Char?>,
    top: Dp,
    bottom: Dp,
    end: Dp = 0.dp,
) {
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var dragging by remember { mutableStateOf(false) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(list.isScrollInProgress, dragging) {
        if (list.isScrollInProgress || dragging) shown = true else { delay(1_500); shown = false }
    }
    val alpha by animateFloatAsState(if (shown) 1f else 0.25f, label = "thumb")
    val width by animateDpAsState(if (dragging) 10.dp else 5.dp, label = "thumbWidth")
    BoxWithConstraints(Modifier.fillMaxSize().padding(top = top + 8.dp, bottom = bottom, end = end)) {
        val thumb = with(density) { 56.dp.toPx() }
        val track = (constraints.maxHeight - thumb).coerceAtLeast(1f)
        var dragFraction by remember { mutableFloatStateOf(0f) }
        val listFraction by remember {
            derivedStateOf {
                val info = list.layoutInfo
                val scrollable = (info.totalItemsCount - info.visibleItemsInfo.size).coerceAtLeast(0)
                if (scrollable <= 0) 0f else (list.firstVisibleItemIndex.toFloat() / scrollable).coerceIn(0f, 1f)
            }
        }
        val fraction = if (dragging) dragFraction else listFraction
        val lastIdx = (letters.size - 1).coerceAtLeast(0)
        val index = (fraction * lastIdx).roundToInt().coerceIn(0, lastIdx)
        val letter = letters.getOrNull(index)
        LaunchedEffect(letter) { if (dragging) haptics.play(Haptic.Segment) }
        AnimatedVisibility(
            visible = dragging && letter != null,
            enter = scaleIn(transformOrigin = TransformOrigin(1f, 0.5f)) + fadeIn(),
            exit = scaleOut(transformOrigin = TransformOrigin(1f, 0.5f)) + fadeOut(),
            modifier = Modifier.align(Alignment.TopEnd).offset { IntOffset(-56.dp.roundToPx(), (fraction * track).roundToInt()) },
        ) {
            Box(
                Modifier.size(56.dp).clip(MaterialShapes.Cookie9Sided.toShape()).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) { Text(letter.toString(), style = MaterialTheme.typography.headlineSmallEmphasized, color = MaterialTheme.colorScheme.onPrimaryContainer) }
        }
        // Full-height invisible grab rail on the right edge so dragging from rest works immediately without drift
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .width(28.dp)
                .fillMaxHeight()
                .pointerInput(lastIdx, track) {
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            dragging = true
                            val f = ((offset.y - thumb / 2f) / track).coerceIn(0f, 1f)
                            dragFraction = f
                            val target = (f * lastIdx).roundToInt().coerceIn(0, lastIdx)
                            scope.launch { list.scrollToItem(target) }
                        },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false },
                    ) { change, _ ->
                        change.consume()
                        val f = ((change.position.y - thumb / 2f) / track).coerceIn(0f, 1f)
                        dragFraction = f
                        val target = (f * lastIdx).roundToInt().coerceIn(0, lastIdx)
                        scope.launch { list.scrollToItem(target) }
                    }
                },
        ) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(0, (fraction * track).roundToInt()) }
                    .size(28.dp, 56.dp)
                    .graphicsLayer { this.alpha = alpha },
                contentAlignment = Alignment.CenterEnd,
            ) {
                Box(Modifier.padding(end = 4.dp).width(width).fillMaxHeight().clip(CircleShape).background(MaterialTheme.colorScheme.primary))
            }
        }
    }
}

/** starred people as big faces: a tap calls (asking which number if they have a few), holding shows everything */
@Composable
private fun Favorites(favorites: List<Contact>, usual: Map<Long, String>, onTap: (Contact) -> Unit, onHold: (Contact) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        items(favorites, key = { it.id }) { c ->
            val interaction = remember { MutableInteractionSource() }
            Column(
                Modifier
                    .animateItem()
                    .width(72.dp)
                    .pressScale(interaction, 0.92f)
                    .combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        hapticFeedbackEnabled = false,
                        onClick = { onTap(c) },
                        onLongClick = { onHold(c) },
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Avatar(c.name, c.photo, c.id.toString(), size = 64.dp, picture = LocalPictures.current.of(c.id), birthday = c.id in LocalBirthdays.current)
                Spacer(Modifier.height(6.dp))
                Text(c.name.substringBefore(' '), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (c.numbers.size > 1) {
                    // which number a tap will ring, so it's never a surprise
                    val line = c.usualNumber(usual[c.id])?.label ?: "${c.numbers.size} numbers"
                    AnimatedContent(line, label = "usual") { shown ->
                        Text(shown, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/** stays out of the way as you scroll down the contacts, back the moment you scroll up */
@Composable
private fun ContactSearch(query: String, onQuery: (String) -> Unit, backdrop: Color, modifier: Modifier = Modifier) {
    // picks up the header's fade at the top and lets it go over a short strip below the bar
    Column(
        modifier
            .fillMaxWidth()
            .drawBehind {
                val strip = (size.height - FADE_STRIP.toPx()) / size.height
                drawRect(Brush.verticalGradient(0f to backdrop.copy(alpha = 0.65f), strip to backdrop.copy(alpha = 0.65f), 1f to backdrop.copy(alpha = 0f)))
            }
            .windowInsetsPadding(
                WindowInsets.displayCutout
                    .union(WindowInsets.navigationBars)
                    .only(WindowInsetsSides.Horizontal),
            ),
    ) {
        TextField(
            value = query,
            onValueChange = onQuery,
            placeholder = { Text("Search contacts") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = {
                AnimatedVisibility(query.isNotEmpty(), enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
                    IconButton(onClick = { onQuery("") }) { Icon(Icons.Rounded.Close, "Clear") }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        )
        Spacer(Modifier.height(FADE_STRIP))
    }
}

private val FADE_STRIP = 12.dp

@Composable
private fun ContactItem(contact: Contact, open: Boolean, onToggle: () -> Unit, actions: HomeActions, record: RecordChoice?, modifier: Modifier = Modifier) {
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier.fillMaxWidth().padding(horizontal = 8.dp).rowShade(open),
    ) {
        Row(
            Modifier.fillMaxWidth().pressScale(interaction, 0.98f)
                .combinedClickable(interactionSource = interaction, indication = null, onClick = { haptics.play(Haptic.Tap); onToggle() })
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val face = remember { MutableInteractionSource() }
            val faceKey = "contact:" + contact.id
            val faceAt = remember { mutableStateOf<LayoutCoordinates?>(null) }
            Avatar(
                contact.name, contact.photo, contact.id.toString(), size = 44.dp, picture = LocalPictures.current.of(contact.id),
                birthday = contact.id in LocalBirthdays.current,
                modifier = Modifier
                    .onGloballyPositioned { faceAt.value = it }
                    .graphicsLayer { if (CardOrigin.away == faceKey) alpha = 0f }
                    .pressScale(face, 0.88f).clip(CircleShape)
                    .combinedClickable(interactionSource = face, indication = null, onClick = {
                        haptics.play(Haptic.Tap)
                        CardOrigin.start(faceKey, faceAt.value)
                        actions.openContact(contact.id)
                    }),
            )
            Spacer(Modifier.width(14.dp))
            Text(contact.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (contact.starred) {
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Rounded.Star, "Favourite", tint = scheme.primary, modifier = Modifier.size(17.dp))
            }
        }
        AnimatedVisibility(open, enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()), exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())) {
            Column(Modifier.padding(start = 66.dp, end = 8.dp, bottom = 8.dp).inViewOnOpen()) {
                contact.numbers.forEach { n ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                .combinedClickable(
                                    hapticFeedbackEnabled = false,
                                    onClick = {},
                                    onLongClick = { haptics.play(Haptic.Copy); actions.copy(n.number) },
                                )
                                .padding(vertical = 4.dp),
                        ) {
                            Text(n.number, style = MaterialTheme.typography.bodyLarge)
                            Text(n.label, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { haptics.play(Haptic.Tap); actions.message(n.number) }) { Icon(Icons.Rounded.Sms, "Message") }
                        val press = remember { MutableInteractionSource() }
                        FilledTonalIconButton(
                            onClick = { haptics.play(Haptic.Send); actions.call(n.number) },
                            shape = pressMorph(MaterialShapes.Circle, MaterialShapes.Cookie6Sided, press),
                            interactionSource = press,
                        ) { Icon(Icons.Rounded.Call, "Call") }
                    }
                }
                Row(
                    Modifier.padding(top = 6.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .background(if (contact.starred) scheme.primaryContainer else scheme.surfaceContainerHigh)
                            .clickable {
                                val next = !contact.starred
                                haptics.play(if (next) Haptic.ToggleOn else Haptic.ToggleOff)
                                actions.setStarred(contact.id, next)
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (contact.starred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            null,
                            tint = if (contact.starred) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (contact.starred) "Favourite" else "Add to favourites",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (contact.starred) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .background(scheme.surfaceContainerHigh)
                            .clickable {
                                haptics.play(Haptic.Tap)
                                actions.openContact(contact.id)
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Person, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Details", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                    }
                }
                if (record != null && contact.numbers.isNotEmpty()) {
                    RecordChoiceRow(record, contact.numbers.map { it.number }, onRule = { actions.setRecordRule(contact.numbers.map { it.number }, it) }, Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp, bottom = 4.dp))
                }
            }
        }
    }
}

/** an open row's rounded shade, fading in with the opening and out as fast as it folds */
@Composable
private fun Modifier.rowShade(open: Boolean): Modifier {
    val colour = MaterialTheme.colorScheme.surfaceContainer
    val motion = MaterialTheme.motionScheme
    val shade = animateFloatAsState(if (open) 1f else 0f, if (open) motion.defaultEffectsSpec() else motion.fastEffectsSpec(), label = "shade")
    return drawBehind {
        if (shade.value > 0f) drawRoundRect(colour.copy(alpha = colour.alpha * shade.value), cornerRadius = CornerRadius(24.dp.toPx()))
    }
}

/**
 * A row opening near the bottom scrolls up as it opens, so its buttons end up above the keypad button rather than
 * under it. Asked once, for the size it's opening to.
 */
@Composable
private fun Modifier.inViewOnOpen(): Modifier {
    val requester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    var asked by remember { mutableStateOf(false) }
    val room = with(LocalDensity.current) { 96.dp.toPx() }
    return bringIntoViewRequester(requester).onPlaced { coords ->
        if (!asked) {
            asked = true
            scope.launch { requester.bringIntoView(Rect(0f, 0f, coords.size.width.toFloat(), coords.size.height + room)) }
        }
    }
}

