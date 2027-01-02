package io.github.jaswantk917.chitthi

import android.widget.Toast
import io.github.jaswantk917.ghanti.data.rememberPictures
import io.github.jaswantk917.ghanti.data.LocalPictures
import io.github.jaswantk917.ghanti.data.WhatsApp
import io.github.jaswantk917.chitthi.send.Scheduler
import io.github.jaswantk917.chitthi.model.Scheduled
import androidx.compose.runtime.produceState
import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.lifecycle.compose.LifecycleResumeEffect
import android.provider.ContactsContract
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.jaswantk917.chitthi.data.Inbox
import io.github.jaswantk917.chitthi.model.Category
import io.github.jaswantk917.chitthi.model.Conversation
import io.github.jaswantk917.chitthi.model.Message
import io.github.jaswantk917.chitthi.model.SenderInfo
import io.github.jaswantk917.chitthi.notify.Notifier
import io.github.jaswantk917.chitthi.send.SmsSender
import io.github.jaswantk917.chitthi.ui.inbox.ConversationActionsSheet
import io.github.jaswantk917.chitthi.ui.inbox.InboxActions
import io.github.jaswantk917.chitthi.ui.inbox.InboxScreen
import io.github.jaswantk917.chitthi.ui.search.NewChatScreen
import io.github.jaswantk917.chitthi.ui.search.SearchScreen
import io.github.jaswantk917.chitthi.ui.settings.SettingsSheet
import io.github.jaswantk917.chitthi.ui.theme.ChitthiTheme
import io.github.jaswantk917.chitthi.ui.thread.ThreadActions
import io.github.jaswantk917.chitthi.ui.thread.ThreadScreen
import io.github.jaswantk917.chitthi.ui.util.Haptic
import io.github.jaswantk917.chitthi.ui.util.LocalBlur
import io.github.jaswantk917.chitthi.ui.util.rememberHaptics
import io.github.jaswantk917.chitthi.ui.welcome.ChitthiOnboardingState
import io.github.jaswantk917.chitthi.ui.welcome.WelcomeScreen
import io.github.jaswantk917.chitthi.work.OtpSweepWorker
import io.github.jaswantk917.ghanti.CardActions
import io.github.jaswantk917.ghanti.ui.home.CardHost
import io.github.jaswantk917.sheet.NestedDepthPushHost
import io.github.jaswantk917.sheet.SaveNumberChoice
import io.github.jaswantk917.sheet.SecondaryPageHost
import io.github.jaswantk917.sheet.TransitionOrigin
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import io.github.jaswantk917.chitthi.model.SearchTag
import io.github.jaswantk917.chitthi.ui.inbox.blockSender
import io.github.jaswantk917.chitthi.ui.inbox.senderBlockLabel

sealed interface Route {
    data class Thread(
        val key: String,
        val fallback: SenderInfo? = null,
        val text: String = "",
        val targetMessageKey: String? = null,
    ) : Route
    data object Search : Route
    data class NewChat(val text: String = "") : Route
}

private sealed interface ChitthiOverlay {
    data object Settings : ChitthiOverlay
    data object Search : ChitthiOverlay
    data class NewChat(val text: String = "") : ChitthiOverlay
}

class MainActivity : ComponentActivity() {
    private val app get() = application as ChitthiApp
    private var activeThread by mutableStateOf<Route.Thread?>(null)
    private var activeOverlay by mutableStateOf<ChitthiOverlay?>(null)
    private var overlayOrigin by mutableStateOf<TransitionOrigin?>(null)
    private var resumed = false
    /** a stranger's number being saved: Tring asks whether it's a new contact or goes to someone you have */
    private var saving by mutableStateOf<String?>(null)
    /** a saved person's card, over the chat: the same card Ghanti shows */
    private var cardFor by mutableStateOf<Long?>(null)
    private var cardToken by mutableLongStateOf(0L)
    private var pendingStar: Pair<Long, Boolean>? = null
    private val writeContactsPerm = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val req = pendingStar
        pendingStar = null
        if (req == null) return@registerForActivityResult
        if (granted) {
            cardActions.setStarred(req.first, req.second)
        } else {
            Toast.makeText(this, "Allow contacts access to edit favourites", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handle(intent)
        setContent {
            val settings by app.prefs.settings.collectAsState()
            ChitthiTheme(settings.palette, settings.amoled, settings.darkMode, settings.font) { CompositionLocalProvider(LocalBlur provides settings.blur, LocalPictures provides rememberPictures()) { Root() } }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        app.inbox.start()
        app.inbox.refresh(contactsToo = true)
        app.inbox.refineWithNano()
        syncVisible()
    }

    override fun onPause() {
        super.onPause()
        resumed = false
        app.inbox.visibleSender = null
    }

    private fun syncVisible() {
        app.inbox.visibleSender = if (resumed) activeThread?.key else null
    }

    private fun openThread(thread: Route.Thread) {
        activeThread = thread
        syncVisible()
    }

    private fun pop() {
        if (activeThread != null) activeThread = null
        else if (activeOverlay != null) activeOverlay = null
        syncVisible()
    }

    private fun handle(intent: Intent?) {
        intent ?: return
        intent.getStringExtra(Notifier.EXTRA_SENDER)?.let {
            activeOverlay = null
            overlayOrigin = null
            openThread(Route.Thread(it))
            return
        }
        val extra = intent.getStringExtra("sms_body") ?: intent.getStringExtra(Intent.EXTRA_TEXT)
        val data = intent.data
        when {
            data != null && data.scheme in setOf("sms", "smsto", "mms", "mmsto") -> {
                val link = SmsLink.parse(data.encodedSchemeSpecificPart.orEmpty())
                compose(link.number, extra ?: link.body)
            }
            // older apps' "compose an SMS": a type and an address extra in place of a link
            intent.type == "vnd.android-dir/mms-sms" ->
                compose(intent.getStringExtra("address")?.split(',', ';')?.map { it.trim() }?.firstOrNull { it.isNotEmpty() }, extra.orEmpty())
            intent.action == Intent.ACTION_SEND && !extra.isNullOrEmpty() -> compose(null, extra)
        }
    }

    private fun compose(number: String?, text: String) {
        if (number == null) {
            activeThread = null
            overlayOrigin = null
            activeOverlay = ChitthiOverlay.NewChat(text)
            syncVisible()
        } else {
            activeOverlay = null
            overlayOrigin = null
            app.inbox.senderForNumber(number).let { openThread(Route.Thread(it.key, it, text)) }
        }
    }

    /** a saved person opens their card (Ghanti's); a stranger's number asks: a new contact, or add it to someone */
    private fun showContact(sender: SenderInfo) {
        if (!sender.key.startsWith("p:")) return
        val number = sender.replyAddresses.firstOrNull() ?: return
        val saved = if (sender.isContact) {
            runCatching {
                contentResolver.query(
                    Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number)),
                    arrayOf(ContactsContract.PhoneLookup._ID), null, null, null,
                )?.use { c -> if (c.moveToFirst()) c.getLong(0) else null }
            }.getOrNull()
        } else null
        if (saved != null) { cardToken++; cardFor = saved } else saving = number
    }

    /** the card's taps, from Chitthi: Text goes to their chat here, not out to another app */
    private val cardActions: CardActions by lazy {
        object : CardActions(
            this,
            onLeave = { cardFor = null },
            onNeedWriteContacts = { id, starred ->
                pendingStar = id to starred
                writeContactsPerm.launch(Manifest.permission.WRITE_CONTACTS)
            },
        ) {
            override fun message(number: String) {
                cardFor = null
                val target = app.inbox.senderForNumber(number)
                if (activeThread?.key != target.key) openThread(Route.Thread(target.key, target))
            }
        }
    }

    /** Play allows SMS access only to the default SMS app, so being it comes before everything else */
    private fun isSmsApp() = getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_SMS)

    private fun isReady() = isSmsApp() && checkSelfPermission(Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED

    @Composable
    private fun Root() {
        val haptics = rememberHaptics()
        var ready by remember { mutableStateOf(isReady()) }
        var declined by remember { mutableStateOf(false) }
        var permTick by remember { mutableStateOf(0) }
        val onboardPrefs = remember { getSharedPreferences("chitthi_onboarding", MODE_PRIVATE) }
        // Show onboarding at least once to every user, including longtime upgraders
        var onboardingDone by remember { mutableStateOf(onboardPrefs.getBoolean("done", false)) }
        fun started() {
            app.inbox.start()
            app.inbox.refresh(contactsToo = true)
        }
        val rest = buildList {
            add(Manifest.permission.READ_CONTACTS)
            add(Manifest.permission.READ_PHONE_STATE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
        }.toTypedArray()
        val hasPermissions = remember(permTick, ready) {
            rest.all { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
        }
        // the SMS role grants the SMS permissions itself; this asks for the rest
        val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            permTick++
            ready = isReady()
            if (ready) started()
        }
        val becomeSmsApp = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            ready = isReady()
            if (isSmsApp()) {
                haptics.play(Haptic.Success)
                declined = false
                started()
            } else {
                declined = true
            }
        }
        // switched away in Settings, or back: follow it either way
        LifecycleResumeEffect(Unit) {
            val now = isReady()
            if (now != ready) {
                ready = now
                if (now) started()
            }
            permTick++
            onPauseOrDispose {}
        }
        val askForRole = {
            val roles = getSystemService(RoleManager::class.java)
            if (roles.isRoleAvailable(RoleManager.ROLE_SMS) && !roles.isRoleHeld(RoleManager.ROLE_SMS)) {
                becomeSmsApp.launch(roles.createRequestRoleIntent(RoleManager.ROLE_SMS))
            }
        }
        if (!ready || (!onboardingDone && activeThread == null && activeOverlay == null)) {
            WelcomeScreen(
                state = ChitthiOnboardingState(
                    isSmsApp = isSmsApp(),
                    hasPermissions = hasPermissions,
                    declined = declined,
                ),
                onAskSmsApp = askForRole,
                onAskPermissions = { permissions.launch(rest) },
                onFinish = {
                    onboardPrefs.edit().putBoolean("done", true).apply()
                    onboardingDone = true
                    if (isReady()) started()
                },
            )
            return
        }
        Screens(askForRole)
        SaveNumberChoice(saving, onTap = { haptics.play(Haptic.Tap) }, onClose = { saving = null })
        cardFor?.let { id ->
            val token = cardToken
            key(id, token) { CardHost(id, cardActions, onDismiss = { if (cardToken == token) cardFor = null }) }
        }
    }

    @Composable
    private fun Screens(askForRole: () -> Unit) {
        val inbox = app.inbox
        val state by inbox.state.collectAsState()
        val settings by app.prefs.settings.collectAsState()
        val nanoStatus by inbox.nano.status.collectAsState()
        val snackbar = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()
        val context = LocalContext.current
        var gearBounds by remember { mutableStateOf<Rect?>(null) }
        var searchBounds by remember { mutableStateOf<Rect?>(null) }
        var newChatBounds by remember { mutableStateOf<Rect?>(null) }
        val scheme = MaterialTheme.colorScheme
        val currentColors = remember { mutableStateOf(scheme) }
        currentColors.value = scheme

        val inboxActions = remember {
            object : InboxActions {
                override fun open(conversation: Conversation) = openThread(Route.Thread(conversation.senderKey, conversation.sender))
                override fun openMessage(sender: SenderInfo, messageKey: String?) =
                    openThread(Route.Thread(sender.key, sender, targetMessageKey = messageKey))
                override fun contact(conversation: Conversation) = showContact(conversation.sender)
                override fun newChat() {
                    val c = currentColors.value
                    overlayOrigin = newChatBounds?.let {
                        TransitionOrigin(
                            bounds = it,
                            cornerRadius = 16.dp,
                            containerColor = c.primaryContainer,
                            icon = Icons.Rounded.Edit,
                            iconTint = c.onPrimaryContainer,
                            iconSize = 24.dp,
                        )
                    }
                    activeOverlay = ChitthiOverlay.NewChat()
                }
                override fun search() {
                    val c = currentColors.value
                    overlayOrigin = searchBounds?.let {
                        TransitionOrigin(
                            bounds = it,
                            cornerRadius = 24.dp,
                            containerColor = c.secondaryContainer,
                            icon = Icons.Rounded.Search,
                            iconTint = c.onSecondaryContainer,
                            iconSize = 24.dp,
                        )
                    }
                    activeOverlay = ChitthiOverlay.Search
                }
                override fun settings() {
                    val c = currentColors.value
                    overlayOrigin = gearBounds?.let {
                        TransitionOrigin(
                            bounds = it,
                            cornerRadius = 22.dp,
                            containerColor = c.surfaceContainerHigh,
                            icon = Icons.Outlined.Settings,
                            iconTint = c.onSurfaceVariant,
                            iconSize = 21.dp,
                        )
                    }
                    activeOverlay = ChitthiOverlay.Settings
                }
                override fun makeDefault() = askForRole()
                override fun markRead(conversation: Conversation) {
                    scope.launch { inbox.markRead(conversation.senderKey); Notifier.cancel(context, conversation.senderKey) }
                }
                override fun markUnread(conversation: Conversation) {
                    scope.launch { inbox.markUnread(conversation.senderKey) }
                }
                override fun markAllRead(category: Category) { scope.launch { inbox.markAllRead(category) } }
                override fun setPinned(conversation: Conversation, pinned: Boolean) { scope.launch { inbox.setPinned(conversation.senderKey, pinned) } }
                override fun moveTo(conversation: Conversation, category: Category) {
                    scope.launch {
                        inbox.moveTo(conversation.senderKey, category)
                        snackbar.showSnackbar("${conversation.sender.title} now goes to ${category.label}")
                    }
                }
                override suspend fun delete(conversation: Conversation) = inbox.deleteConversation(conversation.senderKey, conversation.category)
            }
        }

        // Remember the last thread while NestedDepthPushHost animates it out cleanly.
        var lastThread by remember { mutableStateOf(activeThread) }
        if (activeThread != null) lastThread = activeThread

        NestedDepthPushHost(
            visible = activeThread != null,
            onDismissRequest = {
                activeThread = null
                syncVisible()
            },
            blurEnabled = settings.blur,
            parentContent = { threadParentModifier ->
                SecondaryPageHost(
                    activeRoute = activeOverlay,
                    origin = overlayOrigin,
                    onDismissRequest = { activeOverlay = null },
                    blurEnabled = settings.blur,
                    backEnabled = activeThread == null,
                    modifier = threadParentModifier,
                    rootContent = { rootModifier, airborneRoute ->
                        val scheduleTick by Scheduler.changes.collectAsState()
                        val scheduledKeys by produceState(emptySet<String>(), scheduleTick) {
                            value = withContext(Dispatchers.IO) { Scheduler.pending().mapTo(HashSet()) { it.senderKey } }
                        }
                        val tabs by app.prefs.settings.collectAsState()
                        InboxScreen(
                            state = state,
                            actions = inboxActions,
                            snackbar = snackbar,
                            scheduledKeys = scheduledKeys,
                            merge = tabs.mergePersonal,
                            personalFirst = tabs.personalFirst,
                            modifier = rootModifier,
                            pagerScrollEnabled = activeOverlay == null && activeThread == null,
                            hideSettings = airborneRoute == ChitthiOverlay.Settings,
                            hideSearch = airborneRoute == ChitthiOverlay.Search,
                            hideNewChat = airborneRoute is ChitthiOverlay.NewChat,
                            onSettingsBoundsChanged = { bounds ->
                                if (activeOverlay == null && airborneRoute == null) gearBounds = bounds
                            },
                            onSearchBoundsChanged = { bounds ->
                                if (activeOverlay == null && airborneRoute == null) searchBounds = bounds
                            },
                            onNewChatBoundsChanged = { bounds ->
                                if (activeOverlay == null && airborneRoute == null) newChatBounds = bounds
                            },
                        )
                    },
                    pageContent = { overlay ->
                        when (overlay) {
                            ChitthiOverlay.Settings -> SettingsSheet(
                                settings = settings,
                                isDefault = state.isDefault,
                                nanoStatus = nanoStatus,
                                onChange = { change ->
                                    val before = app.prefs.settings.value
                                    app.prefs.update(change)
                                    val after = app.prefs.settings.value
                                    if (before.otpDeleteAfterMinutes != after.otpDeleteAfterMinutes) {
                                        OtpSweepWorker.schedule(context, after.otpDeleteAfterMinutes)
                                        if (after.otpDeleteAfterMinutes > 0) {
                                            WorkManager.getInstance(context).enqueue(OneTimeWorkRequestBuilder<OtpSweepWorker>().build())
                                        }
                                    }
                                    if (!before.useNano && after.useNano) inbox.refineWithNano()
                                },
                                onMakeDefault = askForRole,
                                countExpired = { minutes -> withContext(Dispatchers.IO) { OtpSweepWorker.expired(context, minutes).size } },
                                onOpenBlocked = null,
                                onDismiss = { activeOverlay = null },
                            )
                            ChitthiOverlay.Search -> SearchScreen(
                                search = { q, tag -> inbox.search(q, tag) },
                                onOpen = { sender, msgKey -> openThread(Route.Thread(sender.key, sender, targetMessageKey = msgKey)) },
                                onBack = { activeOverlay = null },
                            )
                            is ChitthiOverlay.NewChat -> NewChatScreen(
                                contacts = remember(state.version) { inbox.contactList() },
                                senderFor = inbox::senderForNumber,
                                onPick = { sender ->
                                    activeOverlay = null
                                    openThread(Route.Thread(sender.key, sender, overlay.text))
                                },
                                onBack = { activeOverlay = null },
                            )
                        }
                    },
                )
            },
            childContent = {
                lastThread?.let { ThreadRoute(it, state.version, inbox, active = activeThread != null) }
            },
        )
    }

    @Composable
    private fun ThreadRoute(route: Route.Thread, version: Int, inbox: Inbox, active: Boolean) {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val haptics = rememberHaptics()
        var sheet by remember { mutableStateOf(false) }
        val sender = remember(version, route.key) {
            inbox.sender(route.key) ?: route.fallback
                ?: route.key.takeIf { it.startsWith("p:") || it.startsWith("c:") }?.let { inbox.senderForNumber(it.substring(2)) }
        }
        val messages = remember(version, route.key) { inbox.messagesOf(route.key) }
        LaunchedEffect(active, version, route.key) {
            if (!active) return@LaunchedEffect
            Notifier.cancel(context, route.key)
            if (inbox.hasUnread(route.key)) inbox.markRead(route.key)
        }
        if (sender == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (inbox.state.collectAsState().value.loaded) {
                    Text("This conversation is gone", style = MaterialTheme.typography.titleMedium)
                } else {
                    LoadingIndicator()
                }
            }
            return
        }
        val scheduleTick by Scheduler.changes.collectAsState()
        val scheduled by produceState(emptyList<Scheduled>(), scheduleTick, sender.key) {
            value = withContext(Dispatchers.IO) { Scheduler.pending(sender.key) }
        }
        val actions = remember(sender) {
            object : ThreadActions {
                override fun back() = pop()
                override fun send(text: String) = send(text, null)
                override fun send(text: String, subId: Int?) {
                    scope.launch(Dispatchers.IO) { SmsSender.send(context, sender.replyAddresses, text, subId) }
                }
                override fun retry(message: Message) {
                    scope.launch(Dispatchers.IO) {
                        inbox.delete(listOf(message))
                        SmsSender.send(context, listOf(message.address), message.body)
                    }
                }
                override suspend fun delete(message: Message) = inbox.delete(listOf(message))
                override fun call() {
                    sender.replyAddresses.firstOrNull()?.let { startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$it"))) }
                }
                override suspend fun hasWhatsApp() = withContext(Dispatchers.IO) { whatsAppChat() != null }
                override fun whatsApp() {
                    if (!WhatsApp.open(this@MainActivity, whatsAppChat())) Toast.makeText(this@MainActivity, "WhatsApp couldn't open it", Toast.LENGTH_SHORT).show()
                }
                private fun whatsAppChat() = sender.replyAddresses.firstOrNull()?.let { WhatsApp.forNumber(this@MainActivity, it)?.chat }
                override fun more() { sheet = true }
                override fun contact() = showContact(sender)
                override suspend fun smartReplies(chat: List<Pair<Boolean, String>>): List<String> {
                    val personal = sender.key.startsWith("p:") || sender.key.startsWith("t:")
                    if (!personal || !app.prefs.settings.value.useNano || !inbox.nano.isReady()) return emptyList()
                    return inbox.nano.smartReplies(chat)
                }
                override fun schedule(text: String, at: Long) = schedule(text, at, null)
                override fun schedule(text: String, at: Long, subId: Int?) {
                    scope.launch(Dispatchers.IO) { Scheduler.schedule(context, sender.key, sender.replyAddresses, text, at, subId) }
                }
                override fun sendNow(item: Scheduled) {
                    scope.launch(Dispatchers.IO) { Scheduler.sendNow(context, item) }
                }
                override fun reschedule(item: Scheduled, at: Long) {
                    scope.launch(Dispatchers.IO) { Scheduler.reschedule(context, item, at) }
                }
                override fun cancel(item: Scheduled) {
                    scope.launch(Dispatchers.IO) { Scheduler.cancel(context, item) }
                }
            }
        }
        val sendLaterHintSeen by app.prefs.hintSendLaterSeen.collectAsState()
        ThreadScreen(
            sender = sender,
            messages = messages,
            scheduled = scheduled,
            verdict = inbox::verdict,
            initialText = route.text,
            actions = actions,
            targetMessageKey = route.targetMessageKey,
            showSendLaterHint = !sendLaterHintSeen,
            onSendLaterUsed = app.prefs::markSendLaterHintSeen,
        )
        if (sheet) {
            val latest = messages.lastOrNull()
            ConversationActionsSheet(
                title = sender.title,
                pinned = inbox.isPinned(sender.key),
                current = latest?.let { inbox.verdict(it).category } ?: Category.Personal,
                hasUnread = false,
                onDismiss = { sheet = false },
                onPin = { scope.launch { inbox.setPinned(sender.key, !inbox.isPinned(sender.key)) } },
                onMarkRead = {},
                onMarkUnread = if (inbox.hasIncoming(sender.key)) {
                    {
                        pop()
                        scope.launch { inbox.markUnread(sender.key) }
                    }
                } else null,
                onMove = { scope.launch { inbox.moveTo(sender.key, it) } },
                merge = app.prefs.settings.value.mergePersonal,
                blockLabel = senderBlockLabel(sender),
                onBlock = {
                    scope.launch {
                        val done = blockSender(context, sender)
                        if (done) {
                            haptics.play(Haptic.ToggleOn)
                            Toast.makeText(context, "Blocked. Nothing new from them will reach you", Toast.LENGTH_SHORT).show()
                        } else {
                            haptics.play(Haptic.Error)
                            Toast.makeText(context, "Make Chitthi your SMS app to block numbers", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onDelete = {
                    scope.launch {
                        if (inbox.deleteSender(sender.key)) {
                            haptics.play(Haptic.Delete)
                            pop()
                        } else {
                            haptics.play(Haptic.Error)
                            Toast.makeText(context, "Make Chitthi your SMS app to delete", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
            )
        }
    }
}
