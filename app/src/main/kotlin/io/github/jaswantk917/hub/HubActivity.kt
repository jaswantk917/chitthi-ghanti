package io.github.jaswantk917.hub

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.app.role.RoleManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.ContentUris
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.ContactsContract
import android.provider.Settings
import android.telecom.TelecomManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCameraFront
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.lifecycleScope
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import io.github.jaswantk917.chitthi.ChitthiApp
import io.github.jaswantk917.chitthi.R
import io.github.jaswantk917.chitthi.data.FreshOtp
import io.github.jaswantk917.chitthi.data.Settings as ChitthiSettings
import io.github.jaswantk917.chitthi.notify.Clipboard
import io.github.jaswantk917.chitthi.notify.Notifier
import io.github.jaswantk917.chitthi.ui.components.pressMorph
import io.github.jaswantk917.chitthi.ui.theme.ChitthiTheme
import io.github.jaswantk917.chitthi.ui.theme.Palette as ChitthiPalette
import io.github.jaswantk917.chitthi.ui.util.Haptic
import io.github.jaswantk917.chitthi.ui.util.LocalBlur
import io.github.jaswantk917.chitthi.ui.util.edgeBlur
import io.github.jaswantk917.chitthi.ui.util.pressScale
import io.github.jaswantk917.chitthi.ui.util.rememberHaptics
import io.github.jaswantk917.chitthi.ui.util.shortTime
import io.github.jaswantk917.chitthi.work.OtpSweepWorker
import io.github.jaswantk917.ghanti.GhantiApp
import io.github.jaswantk917.ghanti.data.Contact
import io.github.jaswantk917.ghanti.data.Contacts
import io.github.jaswantk917.ghanti.data.Home
import io.github.jaswantk917.ghanti.data.Kind
import io.github.jaswantk917.ghanti.data.LocalPictures
import io.github.jaswantk917.ghanti.data.Settings as GhantiSettings
import io.github.jaswantk917.ghanti.data.rememberPictures
import io.github.jaswantk917.ghanti.incall.CallUi
import io.github.jaswantk917.ghanti.incall.Calls
import io.github.jaswantk917.ghanti.incall.Recorder
import io.github.jaswantk917.ghanti.incall.ScreenHandoff
import io.github.jaswantk917.ghanti.signals.DeliveryListener
import io.github.jaswantk917.ghanti.signals.DeliveryRules
import io.github.jaswantk917.ghanti.signals.Signal
import io.github.jaswantk917.ghanti.signals.StrangersRing
import io.github.jaswantk917.ghanti.signals.Strength
import io.github.jaswantk917.ghanti.ui.components.Avatar
import io.github.jaswantk917.ghanti.ui.home.ExpectingSheet
import io.github.jaswantk917.ghanti.ui.home.Setup
import io.github.jaswantk917.ghanti.ui.theme.Palette as GhantiPalette
import io.github.jaswantk917.sheet.CardPosition
import io.github.jaswantk917.sheet.SecondaryPageHost
import io.github.jaswantk917.sheet.SettingsCard
import io.github.jaswantk917.sheet.SettingsGroup
import io.github.jaswantk917.sheet.SettingsSectionLabel
import io.github.jaswantk917.sheet.TransitionOrigin
import io.github.jaswantk917.sheet.cardPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import io.github.jaswantk917.chitthi.MainActivity as ChitthiActivity
import io.github.jaswantk917.ghanti.MainActivity as GhantiActivity

/**
 * Tring's People Hub (category INFO — what Play Store's "Open" button lands on, with no third
 * launcher icon):
 * - Walks un-onboarded users through the unified 3-step setup.
 * - Afterwards serves as a live People Hub across Ghanti (calls, contacts, deliveries) and Chitthi
 *   (unread chats, fresh OTPs), surfaces only setup features still missed, and lifts smoothly via
 *   [SecondaryPageHost] into dedicated **Features** and **Apps & defaults** pages.
 */
class HubActivity : ComponentActivity() {
    private val chitthiApp get() = application as ChitthiApp
    private val ghantiApp get() = GhantiApp.instance
    private lateinit var home: Home

    private var sides by mutableStateOf(Sides())
    private var hasPermissions by mutableStateOf(false)
    private var readsNotifications by mutableStateOf(false)
    private var showsOverLock by mutableStateOf(true)
    private var hasRecorder by mutableStateOf(false)
    private var fallbackContacts by mutableStateOf<List<Contact>>(emptyList())
    private var showOnboarding by mutableStateOf(false)

    private val roleLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        refreshState()
        startLiveSources()
    }
    private val permissionsLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        refreshState()
        startLiveSources()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        home = Home(this, lifecycleScope)
        refreshState()
        val hubDone = getSharedPreferences("hub_onboarding", MODE_PRIVATE).getBoolean("done", false)
        val chitthiDone = getSharedPreferences("chitthi_onboarding", MODE_PRIVATE).getBoolean("done", false)
        val ghantiDone = getSharedPreferences("ghanti_onboarding", MODE_PRIVATE).getBoolean("done", false)
        showOnboarding = !hubDone && !(chitthiDone && ghantiDone)

        setContent {
            val chitthiSettings by chitthiApp.prefs.settings.collectAsState()
            val ghantiSettings by ghantiApp.prefs.settings.collectAsState()
            ChitthiTheme(chitthiSettings.palette, chitthiSettings.amoled, chitthiSettings.darkMode, chitthiSettings.font) {
                CompositionLocalProvider(
                    LocalBlur provides chitthiSettings.blur,
                    LocalPictures provides rememberPictures(),
                ) {
                    val motion = MaterialTheme.motionScheme
                    AnimatedContent(
                        targetState = showOnboarding,
                        transitionSpec = {
                            fadeIn(motion.defaultEffectsSpec()) togetherWith
                                fadeOut(motion.fastEffectsSpec())
                        },
                        label = "hub-root",
                    ) { onboarding ->
                        if (onboarding) {
                            TringHubOnboarding(
                                state = HubOnboardingState(
                                    isPhoneApp = sides.phone,
                                    isSmsApp = sides.sms,
                                    hasPermissions = hasPermissions,
                                    screensCalls = sides.screening,
                                    readsNotifications = readsNotifications,
                                    callStyle = ghantiSettings.callStyle,
                                    darkMode = chitthiSettings.darkMode,
                                    palette = chitthiSettings.palette,
                                ),
                                onSelectDarkMode = { mode ->
                                    chitthiApp.prefs.update { it.copy(darkMode = mode) }
                                    ghantiApp.prefs.update { it.copy(darkMode = mode) }
                                },
                                onSelectPalette = { p ->
                                    chitthiApp.prefs.update { it.copy(palette = p) }
                                    ghantiApp.prefs.update { it.copy(palette = p.toGhanti()) }
                                },
                                onSelectCallStyle = { style ->
                                    ghantiApp.prefs.update { it.copy(callStyle = style) }
                                },
                                onAskPhoneApp = { requestRole(RoleManager.ROLE_DIALER) },
                                onAskSmsApp = { requestRole(RoleManager.ROLE_SMS) },
                                onAskPermissions = ::askPermissions,
                                onAskScreening = { requestRole(RoleManager.ROLE_CALL_SCREENING) },
                                onAllowNotifications = ::openListenerSettings,
                                onFinish = ::finishOnboarding,
                            )
                        } else {
                            HubRoot(
                                chitthiSettings = chitthiSettings,
                                ghantiSettings = ghantiSettings,
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun HubRoot(
        chitthiSettings: ChitthiSettings,
        ghantiSettings: GhantiSettings,
    ) {
        val homeState by home.state.collectAsState()
        val inboxState by chitthiApp.inbox.state.collectAsState()
        val usual by ghantiApp.prefs.usual.collectAsState()
        val signalTicks by ghantiApp.signals.changes.collectAsState()
        val strangersRing by ghantiApp.prefs.strangersRing.collectAsState()
        val blockRules by chitthiApp.blocks.rules.collectAsState()
        val nanoStatus by chitthiApp.inbox.nano.status.collectAsState()
        val screeningCall by Calls.screening.collectAsState()
        val tringPlusReady by ScreenHandoff.ready.collectAsState()

        // Exact parity with Ghanti MainActivity: filter dismissed (Strength.Done) & expired hints via DeliveryRules.active
        val expecting by produceState(emptyList<Signal>(), signalTicks, sides.sms, sides.phone) {
            while (true) {
                val now = System.currentTimeMillis()
                value = withContext(Dispatchers.IO) {
                    runCatching { DeliveryRules.active(ghantiApp.signals.current(now), now) }.getOrDefault(emptyList())
                }
                delay(60_000)
            }
        }
        val contacts = if (sides.phone && homeState.contacts.isNotEmpty()) homeState.contacts else fallbackContacts
        val recents = if (sides.phone) homeState.recents else emptyList()
        val conversations = if (sides.sms) inboxState.conversations else emptyMap()
        val freshOtp = if (sides.sms) inboxState.freshOtp else null
        val today = LocalDate.now()

        val people = remember(contacts, recents, conversations, usual, today) {
            buildHubPeople(contacts, recents, conversations, usual, today)
        }
        val activity = remember(recents, conversations) {
            buildHubActivity(recents, conversations)
        }
        val unreadTotal = remember(conversations) {
            conversations.values.flatten().distinctBy { it.senderKey }.sumOf { it.unread }
        }
        val missedCount = remember(recents) {
            recents.count { it.group.latest.kind == Kind.Missed }
        }
        val missedSetup = remember(sides, hasPermissions, readsNotifications, showsOverLock) {
            missedSetupItems(
                sides = sides,
                hasPermissions = hasPermissions,
                readsNotifications = readsNotifications,
                showsOverLock = showsOverLock,
            )
        }

        var activeRoute by remember { mutableStateOf<HubRoute?>(null) }
        var routeOrigin by remember { mutableStateOf<TransitionOrigin?>(null) }
        var featuresFromHeader by remember { mutableStateOf(true) }
        var featuresBounds by remember { mutableStateOf<Rect?>(null) }
        var manageBounds by remember { mutableStateOf<Rect?>(null) }
        var selectedPerson by remember { mutableStateOf<HubPerson?>(null) }
        var expectingOpen by remember { mutableStateOf(false) }
        val actionBg = MaterialTheme.colorScheme.surfaceContainerHigh
        val actionInk = MaterialTheme.colorScheme.onSurfaceVariant
        val currentColors = rememberUpdatedState(actionBg to actionInk)

        fun openFeatures(cardBounds: Rect? = null) {
            val (bg, ink) = currentColors.value
            val fromHeader = cardBounds == null
            featuresFromHeader = fromHeader
            val bounds = cardBounds ?: featuresBounds
            routeOrigin = bounds?.let {
                TransitionOrigin(
                    bounds = it,
                    cornerRadius = if (fromHeader) 22.dp else 24.dp,
                    containerColor = bg,
                    icon = if (fromHeader) Icons.Outlined.AutoAwesome else null,
                    iconTint = ink,
                    iconSize = 20.dp,
                )
            }
            activeRoute = HubRoute.Features
        }

        fun openManage() {
            val (bg, ink) = currentColors.value
            routeOrigin = manageBounds?.let {
                TransitionOrigin(
                    bounds = it,
                    cornerRadius = 22.dp,
                    containerColor = bg,
                    icon = Icons.Outlined.Tune,
                    iconTint = ink,
                    iconSize = 20.dp,
                )
            }
            activeRoute = HubRoute.Manage
        }

        SecondaryPageHost(
            activeRoute = activeRoute,
            origin = routeOrigin,
            onDismissRequest = { activeRoute = null },
            blurEnabled = chitthiSettings.blur,
            rootContent = { rootModifier, airborneRoute ->
                PeopleHubHome(
                    sides = sides,
                    screeningCall = screeningCall,
                    expecting = expecting,
                    freshOtp = freshOtp,
                    people = people,
                    activity = activity,
                    unreadTotal = unreadTotal,
                    missedCount = missedCount,
                    missedSetup = missedSetup,
                    activeFeatureCount = countActiveFeatures(sides, readsNotifications, chitthiSettings.otpDeleteAfterMinutes, blockRules.size),
                    hideFeaturesIcon = featuresFromHeader && airborneRoute == HubRoute.Features,
                    hideManageIcon = airborneRoute == HubRoute.Manage,
                    onFeaturesBoundsChanged = { featuresBounds = it },
                    onManageBoundsChanged = { manageBounds = it },
                    onOpenSide = ::open,
                    onReopenScreening = {
                        ScreenHandoff.reopenScreen(this@HubActivity) { ok ->
                            if (!ok) Toast.makeText(this@HubActivity, "Tap & Talk session ended", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onOpenExpecting = { expectingOpen = true },
                    onCopyOtp = ::copyCode,
                    onPickPerson = { selectedPerson = it },
                    onOpenChat = ::openChatThread,
                    onOpenCall = { row ->
                        if (row.contactId != null && sides.ghantiShown) openContactCard(row.contactId)
                        else open(Side.Ghanti)
                    },
                    onResolveMissed = ::resolveMissedSetup,
                    onOpenFeatures = { cardBounds -> openFeatures(cardBounds) },
                    onOpenManage = ::openManage,
                    modifier = rootModifier,
                )
            },
            pageContent = { route ->
                when (route) {
                    HubRoute.Features -> HubFeaturesPage(
                        state = HubFeaturesState(
                            sides = sides,
                            readsNotifications = readsNotifications,
                            callStyle = ghantiSettings.callStyle,
                            silenceUnknown = ghantiSettings.screen.silenceUnknown,
                            letDeliveries = ghantiSettings.screen.letDeliveries,
                            repeatCallers = ghantiSettings.screen.repeatCallers,
                            otpAutoCopy = chitthiSettings.otpAutoCopy,
                            otpDeleteAfterMinutes = chitthiSettings.otpDeleteAfterMinutes,
                            mergePersonal = chitthiSettings.mergePersonal,
                            useNano = chitthiSettings.useNano,
                            nanoStatus = nanoStatus,
                            hasRecorder = hasRecorder,
                            tringPlusReady = tringPlusReady,
                            blockedRulesCount = blockRules.size,
                            darkMode = chitthiSettings.darkMode,
                            palette = chitthiSettings.palette,
                            amoled = chitthiSettings.amoled,
                            font = chitthiSettings.font,
                            blurEnabled = chitthiSettings.blur,
                        ),
                        onSelectCallStyle = { style ->
                            ghantiApp.prefs.update { it.copy(callStyle = style) }
                        },
                        onSetSilenceUnknown = { on ->
                            ghantiApp.prefs.update { it.copy(screen = it.screen.copy(silenceUnknown = on)) }
                        },
                        onSetLetDeliveries = { on ->
                            ghantiApp.prefs.update { it.copy(screen = it.screen.copy(letDeliveries = on)) }
                        },
                        onSetRepeatCallers = { on ->
                            ghantiApp.prefs.update { it.copy(screen = it.screen.copy(repeatCallers = on)) }
                        },
                        onAskScreening = { requestRole(RoleManager.ROLE_CALL_SCREENING) },
                        onAllowNotifications = ::openListenerSettings,
                        onSetOtpAutoCopy = { on ->
                            chitthiApp.prefs.update { it.copy(otpAutoCopy = on) }
                        },
                        onSetOtpDeleteAfter = ::setOtpDeleteAfter,
                        countExpiredOtps = { minutes ->
                            withContext(Dispatchers.IO) { OtpSweepWorker.expired(this@HubActivity, minutes).size }
                        },
                        onSetMergePersonal = { on ->
                            chitthiApp.prefs.update { it.copy(mergePersonal = on) }
                        },
                        onSetUseNano = { on ->
                            val before = chitthiApp.prefs.settings.value.useNano
                            chitthiApp.prefs.update { it.copy(useNano = on) }
                            if (!before && on) chitthiApp.inbox.refineWithNano()
                        },
                        onSelectDarkMode = { mode ->
                            chitthiApp.prefs.update { it.copy(darkMode = mode) }
                            ghantiApp.prefs.update { it.copy(darkMode = mode) }
                        },
                        onSelectPalette = { p ->
                            chitthiApp.prefs.update { it.copy(palette = p) }
                            ghantiApp.prefs.update { it.copy(palette = p.toGhanti()) }
                        },
                        onSetAmoled = { on ->
                            chitthiApp.prefs.update { it.copy(amoled = on) }
                            ghantiApp.prefs.update { it.copy(amoled = on) }
                        },
                        onSelectFont = { font ->
                            chitthiApp.prefs.update { it.copy(font = font) }
                            ghantiApp.prefs.update { it.copy(font = font) }
                        },
                        onSetBlur = { on ->
                            chitthiApp.prefs.update { it.copy(blur = on) }
                            ghantiApp.prefs.update { it.copy(blur = on) }
                        },
                        onOpenSide = ::open,
                        onOpenTringPlus = ::openTringPlus,
                        onReplayOnboarding = {
                            activeRoute = null
                            showOnboarding = true
                        },
                        onBack = { activeRoute = null },
                    )
                    HubRoute.Manage -> HubManagePage(
                        sides = sides,
                        blockedRulesCount = blockRules.size,
                        blurEnabled = chitthiSettings.blur,
                        onAskPhoneApp = { requestRole(RoleManager.ROLE_DIALER) },
                        onAskSmsApp = { requestRole(RoleManager.ROLE_SMS) },
                        onAskScreening = { requestRole(RoleManager.ROLE_CALL_SCREENING) },
                        onShowIcon = ::show,
                        onDefaultApps = { startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)) },
                        onUninstall = { startActivity(Intent(Intent.ACTION_DELETE, Uri.fromParts("package", packageName, null))) },
                        onReplayOnboarding = {
                            activeRoute = null
                            showOnboarding = true
                        },
                        onBack = { activeRoute = null },
                    )
                }
            },
        )

        if (expectingOpen) {
            val swipeHintSeen by ghantiApp.prefs.hintExpectingSwipeSeen.collectAsState()
            ExpectingSheet(
                expecting = expecting,
                setup = Setup(
                    isPhoneApp = sides.phone,
                    screensCalls = sides.screening,
                    readsNotifications = readsNotifications,
                    silencing = ghantiSettings.screen.silenceUnknown,
                    showsOverLock = showsOverLock,
                ),
                strangers = strangersRing,
                onStrangersRing = { hours ->
                    if (hours == null) StrangersRing.stop(this@HubActivity) else StrangersRing.start(this@HubActivity, hours)
                },
                onAllowNotifications = ::openListenerSettings,
                onClear = { brand -> ghantiApp.signals.record(Signal(brand, Strength.Done, System.currentTimeMillis())) },
                onDismiss = { expectingOpen = false },
                showSwipeHint = !swipeHintSeen,
                onSwipeUsed = ghantiApp.prefs::markExpectingSwipeHintSeen,
            )
        }

        selectedPerson?.let { person ->
            PersonQuickSheet(
                person = person,
                onCall = {
                    selectedPerson = null
                    callNumber(person.number)
                },
                onMessage = {
                    selectedPerson = null
                    if (person.senderKey != null && sides.chitthiShown) openChatThread(person.senderKey)
                    else messageNumber(person.number)
                },
                onOpenCard = person.contactId?.takeIf { sides.ghantiShown }?.let { id ->
                    {
                        selectedPerson = null
                        openContactCard(id)
                    }
                },
                onDismiss = { selectedPerson = null },
            )
        }
    }

    override fun onStart() {
        super.onStart()
        refreshState()
        startLiveSources()
    }

    override fun onStop() {
        home.stop()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        refreshState()
    }

    private fun startLiveSources() {
        // Play policy: read call log only while Ghanti is the default phone app
        if (sides.phone) {
            home.start()
        } else {
            home.stop()
            if (checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                lifecycleScope.launch {
                    fallbackContacts = withContext(Dispatchers.IO) { Contacts.all(this@HubActivity) }
                }
            }
        }
        // Play policy: read SMS inbox only while Chitthi is the default SMS app
        if (sides.sms) {
            chitthiApp.inbox.start()
            chitthiApp.inbox.refresh(contactsToo = true)
        }
    }

    private fun refreshState() {
        val roles = getSystemService(RoleManager::class.java)
        sides = Sides(
            sms = roles.isRoleHeld(RoleManager.ROLE_SMS),
            phone = roles.isRoleHeld(RoleManager.ROLE_DIALER),
            screening = roles.isRoleHeld(RoleManager.ROLE_CALL_SCREENING),
            chitthiShown = shown(ChitthiActivity::class.java),
            ghantiShown = shown(GhantiActivity::class.java),
        )
        hasPermissions = combinedPermissions.all { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
        readsNotifications = packageName in NotificationManagerCompat.getEnabledListenerPackages(this)
        showsOverLock = Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
            getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
        hasRecorder = Recorder.installed(this)
        if (hasRecorder) ScreenHandoff.refreshReady(this)
    }

    private fun openTringPlus() {
        if (hasRecorder) {
            Recorder.openSetup(this)
        } else {
            runCatching {
                startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/jaswantk917/tring-recorder/releases/latest"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }

    private fun resolveMissedSetup(item: MissedSetupItem) {
        when (item) {
            MissedSetupItem.DefaultPhone -> requestRole(RoleManager.ROLE_DIALER)
            MissedSetupItem.DefaultSms -> requestRole(RoleManager.ROLE_SMS)
            MissedSetupItem.Permissions -> askPermissions()
            MissedSetupItem.CallScreening -> requestRole(RoleManager.ROLE_CALL_SCREENING)
            MissedSetupItem.DeliveryAlerts -> openListenerSettings()
            MissedSetupItem.FullScreenIncoming -> openFullScreenSettings()
        }
    }

    private fun setOtpDeleteAfter(minutes: Int) {
        chitthiApp.prefs.update { it.copy(otpDeleteAfterMinutes = minutes) }
        OtpSweepWorker.schedule(this, minutes)
        if (minutes > 0) {
            WorkManager.getInstance(this).enqueue(OneTimeWorkRequestBuilder<OtpSweepWorker>().build())
        }
    }

    private fun askPermissions() {
        val missing = combinedPermissions.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) permissionsLauncher.launch(missing.toTypedArray()) else refreshState()
    }

    private fun requestRole(role: String) {
        val roles = getSystemService(RoleManager::class.java)
        if (roles.isRoleAvailable(role) && !roles.isRoleHeld(role)) {
            roleLauncher.launch(roles.createRequestRoleIntent(role))
        } else {
            refreshState()
        }
    }

    private fun openListenerSettings() {
        val component = ComponentName(this, DeliveryListener::class.java)
        val detail = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component.flattenToString())
        runCatching { startActivity(detail) }.onFailure { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
    }

    private fun openFullScreenSettings() {
        val app = Uri.parse("package:$packageName")
        runCatching { startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, app)) }
            .onFailure { startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)) }
    }

    private fun finishOnboarding() {
        refreshState()
        startLiveSources()
        getSharedPreferences("hub_onboarding", MODE_PRIVATE).edit().putBoolean("done", true).apply()
        getSharedPreferences("chitthi_onboarding", MODE_PRIVATE).edit().putBoolean("done", true).apply()
        getSharedPreferences("ghanti_onboarding", MODE_PRIVATE).edit().putBoolean("done", true).apply()
        showOnboarding = false
    }

    private fun shown(activity: Class<*>) =
        packageManager.getComponentEnabledSetting(ComponentName(this, activity)) != PackageManager.COMPONENT_ENABLED_STATE_DISABLED

    private fun open(side: Side) {
        if (!sides.shown(side)) return
        val target = if (side == Side.Chitthi) ChitthiActivity::class.java else GhantiActivity::class.java
        startActivity(Intent(this, target).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun openChatThread(senderKey: String) {
        if (!sides.chitthiShown) return
        startActivity(
            Intent(this, ChitthiActivity::class.java)
                .putExtra(Notifier.EXTRA_SENDER, senderKey)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    private fun messageNumber(number: String) {
        val intent = if (sides.chitthiShown) {
            Intent(this, ChitthiActivity::class.java).setAction(Intent.ACTION_SENDTO).setData(Uri.parse("smsto:$number"))
        } else {
            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$number"))
        }
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    @SuppressLint("MissingPermission")
    private fun callNumber(number: String) {
        val waMode = ghantiApp.prefs.settings.value.whatsAppMode
        if (io.github.jaswantk917.ghanti.data.WhatsApp.shouldPreferCall(number, waMode, ghantiApp.prefs.whatsAppNumbers.value)) {
            lifecycleScope.launch {
                val row = withContext(Dispatchers.IO) { io.github.jaswantk917.ghanti.data.WhatsApp.forNumber(this@HubActivity, number)?.voice }
                if (row == null || !io.github.jaswantk917.ghanti.data.WhatsApp.open(this@HubActivity, row)) {
                    if (waMode) Toast.makeText(this@HubActivity, "Not on WhatsApp · calling by phone", Toast.LENGTH_SHORT).show()
                    placePhoneCall(number)
                }
            }
            return
        }
        placePhoneCall(number)
    }

    @SuppressLint("MissingPermission")
    private fun placePhoneCall(number: String) {
        if (checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
            runCatching {
                getSystemService(TelecomManager::class.java).placeCall(Uri.fromParts("tel", number, null), Bundle())
            }.onFailure { openDialerWithNumber(number) }
        } else {
            openDialerWithNumber(number)
        }
    }

    private fun openDialerWithNumber(number: String) {
        val intent = if (sides.ghantiShown) {
            Intent(this, GhantiActivity::class.java).setAction(Intent.ACTION_DIAL).setData(Uri.fromParts("tel", number, null))
        } else {
            Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null))
        }
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun openContactCard(contactId: Long) {
        startActivity(
            Intent(this, GhantiActivity::class.java)
                .setAction(Intent.ACTION_VIEW)
                .setData(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    private fun copyCode(code: String) {
        Clipboard.copyOtp(this, code)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(this, "Copied $code", Toast.LENGTH_SHORT).show()
        }
    }

    /** hiding disables the side's launcher activity, so its icon goes from the home screen and the app list; its services stay */
    private fun show(side: Side, on: Boolean) {
        val target = if (side == Side.Chitthi) ChitthiActivity::class.java else GhantiActivity::class.java
        packageManager.setComponentEnabledSetting(
            ComponentName(this, target),
            if (on) PackageManager.COMPONENT_ENABLED_STATE_DEFAULT else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP,
        )
        sides = if (side == Side.Chitthi) sides.copy(chitthiShown = on) else sides.copy(ghantiShown = on)
    }

    private companion object {
        val combinedPermissions = buildList {
            add(Manifest.permission.CALL_PHONE)
            add(Manifest.permission.READ_CALL_LOG)
            add(Manifest.permission.WRITE_CALL_LOG)
            add(Manifest.permission.READ_CONTACTS)
            add(Manifest.permission.READ_PHONE_STATE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

private fun ChitthiPalette.toGhanti(): GhantiPalette =
    if (this == ChitthiPalette.Chitthi) GhantiPalette.Ghanti else GhantiPalette.valueOf(name)

private fun countActiveFeatures(
    sides: Sides,
    readsNotifications: Boolean,
    otpDeleteAfterMinutes: Int,
    blockedRulesCount: Int,
): Int {
    var count = 0
    if (sides.phone) count++
    if (sides.sms) count++
    if (sides.screening) count++
    if (readsNotifications) count++
    if (otpDeleteAfterMinutes > 0) count++
    if (blockedRulesCount > 0) count++
    return count
}

@Composable
private fun PeopleHubHome(
    sides: Sides,
    screeningCall: CallUi?,
    expecting: List<Signal>,
    freshOtp: FreshOtp?,
    people: List<HubPerson>,
    activity: List<HubActivityItem>,
    unreadTotal: Int,
    missedCount: Int,
    missedSetup: List<MissedSetupItem>,
    activeFeatureCount: Int,
    hideFeaturesIcon: Boolean,
    hideManageIcon: Boolean,
    onFeaturesBoundsChanged: (Rect) -> Unit,
    onManageBoundsChanged: (Rect) -> Unit,
    onOpenSide: (Side) -> Unit,
    onReopenScreening: () -> Unit,
    onOpenExpecting: () -> Unit,
    onCopyOtp: (String) -> Unit,
    onPickPerson: (HubPerson) -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenCall: (io.github.jaswantk917.ghanti.data.RecentRow) -> Unit,
    onResolveMissed: (MissedSetupItem) -> Unit,
    onOpenFeatures: (Rect?) -> Unit,
    onOpenManage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberHaptics()
    val density = LocalDensity.current
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var headerHeight by remember { mutableStateOf(96.dp) }
    var titleHeight by remember { mutableFloatStateOf(0f) }
    var collapse by remember { mutableFloatStateOf(0f) }
    val collapser = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                collapse = (collapse - consumed.y).coerceIn(0f, titleHeight)
                return Offset.Zero
            }
        }
    }

    val subtitle = remember(expecting, unreadTotal, missedCount, missedSetup.size) {
        hubStatusSubtitle(expecting, unreadTotal, missedCount, missedSetup.size)
    }

    BoxWithConstraints(modifier.fillMaxSize().background(scheme.surface).nestedScroll(collapser)) {
        val isCompactLandscape = maxWidth > maxHeight && maxHeight < 520.dp
        val layoutDir = LocalLayoutDirection.current
        val horizontalSafe = WindowInsets.displayCutout
            .union(WindowInsets.navigationBars)
            .only(WindowInsetsSides.Horizontal)
            .asPaddingValues()
        val safeStart = horizontalSafe.calculateStartPadding(layoutDir)
        val safeEnd = horizontalSafe.calculateEndPadding(layoutDir)

        Column(
            Modifier
                .fillMaxSize()
                .edgeBlur(top = { headerHeight - with(density) { collapse.toDp() } }, bottom = navBottom + 24.dp)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp + safeStart,
                    end = 16.dp + safeEnd,
                    top = headerHeight + 8.dp,
                    bottom = navBottom + 32.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (screeningCall != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(scheme.primaryContainer)
                        .clickable { haptics.play(Haptic.Tap); onReopenScreening() }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Subtitles, null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Tap & Talk · ${screeningCall.title}",
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            color = scheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "Tap to return to live transcript & replies",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onPrimaryContainer.copy(alpha = 0.82f),
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
                }
            }

            // Side-by-side compact glass app launchers
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val ghantiStatus = when {
                    !sides.ghantiShown -> "Icon hidden"
                    missedCount > 0 -> "$missedCount missed"
                    expecting.any { it.strength == Strength.Live } -> "Delivery live"
                    sides.phone -> "Phone app"
                    else -> "Open"
                }
                val chitthiStatus = when {
                    !sides.chitthiShown -> "Icon hidden"
                    freshOtp != null -> "Fresh code"
                    unreadTotal > 0 -> "$unreadTotal unread"
                    sides.sms -> "SMS app"
                    else -> "Open"
                }
                AppTile(
                    name = "Ghanti",
                    status = ghantiStatus,
                    highlight = missedCount > 0 || expecting.any { it.strength == Strength.Live },
                    enabled = sides.ghantiShown,
                    icon = R.drawable.ghanti_launcher_foreground,
                    iconBackground = R.drawable.ghanti_launcher_background,
                    onClick = { if (sides.ghantiShown) onOpenSide(Side.Ghanti) else onOpenManage() },
                    modifier = Modifier.weight(1f),
                )
                AppTile(
                    name = "Chitthi",
                    status = chitthiStatus,
                    highlight = unreadTotal > 0 || freshOtp != null,
                    enabled = sides.chitthiShown,
                    icon = R.drawable.ic_launcher_foreground,
                    iconBackground = R.drawable.ic_launcher_background,
                    onClick = { if (sides.chitthiShown) onOpenSide(Side.Chitthi) else onOpenManage() },
                    modifier = Modifier.weight(1f),
                )
            }

            // Live Now: Fresh OTP & active delivery cards (shown only when real live items exist)
            if (freshOtp != null) {
                FreshOtpBanner(
                    otp = freshOtp,
                    onCopy = {
                        haptics.play(Haptic.Copy)
                        onCopyOtp(freshOtp.code)
                    },
                    onOpen = { onOpenChat(freshOtp.sender.key) },
                )
            }

            val liveDeliveries = expecting.filter { it.strength == Strength.Live }
            if (liveDeliveries.isNotEmpty()) {
                val names = liveDeliveries
                    .sortedByDescending { it.at }
                    .map { if (it.brand == DeliveryRules.DELIVERY) "A delivery" else it.brand }
                    .distinct()
                    .joinToString(", ")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(scheme.tertiaryContainer)
                        .clickable { haptics.play(Haptic.Tap); onOpenExpecting() }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.DeliveryDining, null, tint = scheme.onTertiaryContainer, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("$names on the way", style = MaterialTheme.typography.titleSmallEmphasized, color = scheme.onTertiaryContainer)
                        Text("Tap to manage or dismiss", style = MaterialTheme.typography.bodySmall, color = scheme.onTertiaryContainer.copy(alpha = 0.8f))
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = scheme.onTertiaryContainer, modifier = Modifier.size(18.dp))
                }
            }

            // Your People strip
            if (people.isNotEmpty()) {
                Column {
                    SettingsSectionLabel("Your people", modifier = Modifier.padding(top = 0.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(people, key = { it.key }) { person ->
                            PersonPill(person = person, onClick = {
                                haptics.play(Haptic.Tap)
                                onPickPerson(person)
                            })
                        }
                    }
                }
            }

            // Cross-app Recent Activity (unread chats + missed / latest calls)
            if (activity.isNotEmpty()) {
                Column {
                    val heading = if (unreadTotal > 0 || missedCount > 0) "Needs attention" else "Recent"
                    SettingsSectionLabel(heading, modifier = Modifier.padding(top = 0.dp))
                    SettingsGroup {
                        activity.forEachIndexed { index, item ->
                            val pos = cardPosition(index, activity.size)
                            when (item) {
                                is HubActivityItem.UnreadChat -> {
                                    val convo = item.conversation
                                    ActivityCardRow(
                                        position = pos,
                                        leading = {
                                            Avatar(
                                                name = convo.sender.title,
                                                photo = convo.sender.photo,
                                                seed = convo.senderKey,
                                                size = 40.dp,
                                            )
                                        },
                                        title = convo.sender.title,
                                        subtitle = convo.latest.body.ifBlank { "New message" },
                                        trailing = shortTime(convo.latest.date),
                                        badge = if (convo.unread > 1) "${convo.unread}" else null,
                                        accent = scheme.primary,
                                        onClick = { haptics.play(Haptic.Tap); onOpenChat(convo.senderKey) },
                                    )
                                }
                                is HubActivityItem.RecentCall -> {
                                    val row = item.row
                                    val missed = row.group.latest.kind == Kind.Missed
                                    val callIcon = when (row.group.latest.kind) {
                                        Kind.Missed, Kind.Declined -> Icons.AutoMirrored.Rounded.CallMissed
                                        Kind.Outgoing -> Icons.AutoMirrored.Rounded.CallMade
                                        else -> Icons.AutoMirrored.Rounded.CallReceived
                                    }
                                    ActivityCardRow(
                                        position = pos,
                                        leading = {
                                            Avatar(
                                                name = row.name,
                                                photo = row.photo,
                                                seed = row.group.number,
                                                size = 40.dp,
                                                picture = row.contactId?.let { LocalPictures.current.of(it) },
                                            )
                                        },
                                        title = row.title,
                                        subtitle = if (missed) "Missed call" else row.group.latest.kind.name.lowercase().replaceFirstChar(Char::uppercase),
                                        trailing = shortTime(row.group.latest.date),
                                        badge = null,
                                        trailingIcon = callIcon,
                                        accent = if (missed) scheme.error else scheme.onSurfaceVariant,
                                        onClick = { haptics.play(Haptic.Tap); onOpenCall(row) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Missed-feature onboarding checklist (only shown when something is still unconfigured)
            if (missedSetup.isNotEmpty()) {
                Column {
                    SettingsSectionLabel("Finish setting up", modifier = Modifier.padding(top = 0.dp))
                    SettingsGroup {
                        missedSetup.forEachIndexed { index, item ->
                            MissedSetupRow(
                                item = item,
                                position = cardPosition(index, missedSetup.size),
                                onClick = {
                                    haptics.play(Haptic.Tap)
                                    onResolveMissed(item)
                                },
                            )
                        }
                    }
                }
            }

            // Dedicated Features entry card (compact visual cluster, zero prose)
            var featureCardBounds by remember { mutableStateOf<Rect?>(null) }
            val featPress = remember { MutableInteractionSource() }
            Surface(
                color = scheme.surfaceContainerHigh,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { featureCardBounds = it.boundsInRoot() }
                    .pressScale(featPress, 0.98f)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(interactionSource = featPress, indication = null) {
                        haptics.play(Haptic.Tap)
                        onOpenFeatures(featureCardBounds)
                    },
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                        val badges = listOf(
                            Triple(Icons.Rounded.PhotoCameraFront, scheme.primaryContainer, scheme.onPrimaryContainer),
                            Triple(Icons.Rounded.DeliveryDining, scheme.tertiaryContainer, scheme.onTertiaryContainer),
                            Triple(Icons.Rounded.Inbox, scheme.secondaryContainer, scheme.onSecondaryContainer),
                            Triple(Icons.Rounded.Block, scheme.errorContainer, scheme.onErrorContainer),
                        )
                        badges.forEach { (badgeIcon, bg, fg) ->
                            Box(
                                Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(bg)
                                    .border(2.dp, scheme.surfaceContainerHigh, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(badgeIcon, null, tint = fg, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text("Features", style = MaterialTheme.typography.titleMediumEmphasized, color = scheme.onSurface, modifier = Modifier.weight(1f))
                    if (activeFeatureCount > 0) {
                        Box(
                            Modifier
                                .clip(CircleShape)
                                .background(scheme.primaryContainer)
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        ) {
                            Text("$activeFeatureCount active", style = MaterialTheme.typography.labelSmall, color = scheme.onPrimaryContainer)
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
        }

        HubHeader(
            subtitle = subtitle,
            compact = isCompactLandscape,
            collapse = { collapse },
            hideFeaturesIcon = hideFeaturesIcon,
            hideManageIcon = hideManageIcon,
            onTitleHeight = { titleHeight = it.toFloat() },
            onFeaturesBoundsChanged = onFeaturesBoundsChanged,
            onManageBoundsChanged = onManageBoundsChanged,
            onOpenFeatures = { onOpenFeatures(null) },
            onOpenManage = onOpenManage,
            modifier = Modifier.onSizeChanged { headerHeight = with(density) { it.height.toDp() } },
        )

        Box(
            Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(Brush.verticalGradient(0f to scheme.surface.copy(alpha = 0.75f), 1f to scheme.surface.copy(alpha = 0f))),
        )
    }
}

@Composable
private fun HubHeader(
    subtitle: String,
    compact: Boolean,
    collapse: () -> Float,
    hideFeaturesIcon: Boolean,
    hideManageIcon: Boolean,
    onTitleHeight: (Int) -> Unit,
    onFeaturesBoundsChanged: (Rect) -> Unit,
    onManageBoundsChanged: (Rect) -> Unit,
    onOpenFeatures: () -> Unit,
    onOpenManage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    val surface = MaterialTheme.colorScheme.surface
    val actionSize = if (compact) 40.dp else 44.dp
    Column(
        modifier
            .fillMaxWidth()
            .graphicsLayer { translationY = -collapse() }
            .background(Brush.verticalGradient(0f to surface.copy(alpha = 0.85f), 0.65f to surface.copy(alpha = 0.65f), 1f to surface.copy(alpha = 0f)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(
                WindowInsets.displayCutout
                    .union(WindowInsets.navigationBars)
                    .only(WindowInsetsSides.Horizontal),
            )
            .padding(bottom = if (compact) 4.dp else 8.dp),
    ) {
        Row(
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
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (compact) {
                Row(
                    Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Tring", style = MaterialTheme.typography.headlineMediumEmphasized, color = MaterialTheme.colorScheme.onSurface)
                    Text(subtitle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            } else {
                Column(Modifier.weight(1f)) {
                    Text("Tring", style = MaterialTheme.typography.displaySmallEmphasized, color = MaterialTheme.colorScheme.onSurface)
                    Text(subtitle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            val pressFeat = remember { MutableInteractionSource() }
            FilledTonalIconButton(
                onClick = { haptics.play(Haptic.Tap); onOpenFeatures() },
                shape = pressMorph(MaterialShapes.Circle, MaterialShapes.Cookie6Sided, pressFeat),
                interactionSource = pressFeat,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier
                    .size(actionSize)
                    .onGloballyPositioned { onFeaturesBoundsChanged(it.boundsInRoot()) }
                    .graphicsLayer { alpha = if (hideFeaturesIcon) 0f else 1f }
                    .pressScale(pressFeat, 0.94f),
            ) { Icon(Icons.Outlined.AutoAwesome, "Features", modifier = Modifier.size(if (compact) 19.dp else 20.dp)) }
            Spacer(Modifier.width(8.dp))
            val pressManage = remember { MutableInteractionSource() }
            FilledTonalIconButton(
                onClick = { haptics.play(Haptic.Tap); onOpenManage() },
                shape = pressMorph(MaterialShapes.Cookie12Sided, MaterialShapes.Square, pressManage),
                interactionSource = pressManage,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier
                    .size(actionSize)
                    .onGloballyPositioned { onManageBoundsChanged(it.boundsInRoot()) }
                    .graphicsLayer { alpha = if (hideManageIcon) 0f else 1f }
                    .pressScale(pressManage, 0.94f),
            ) { Icon(Icons.Outlined.Tune, "Apps & defaults", modifier = Modifier.size(if (compact) 19.dp else 20.dp)) }
        }
    }
}

@Composable
private fun AppTile(
    name: String,
    status: String,
    highlight: Boolean,
    enabled: Boolean,
    @DrawableRes icon: Int,
    @DrawableRes iconBackground: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, spring(dampingRatio = 0.6f, stiffness = 550f), label = "tileScale")
    val alpha by animateFloatAsState(if (enabled) 1f else 0.45f, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "tileAlpha")

    Row(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale; this.alpha = alpha }
            .clip(RoundedCornerShape(24.dp))
            .background(scheme.surfaceContainerHigh)
            .clickable(interactionSource = press, indication = null) {
                haptics.play(Haptic.Tap)
                onClick()
            }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(15.dp))) {
            Image(painterResource(iconBackground), null, Modifier.fillMaxSize())
            Image(
                painterResource(icon),
                null,
                Modifier.fillMaxSize().graphicsLayer { scaleX = 1.5f; scaleY = 1.5f },
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleMediumEmphasized, color = scheme.onSurface, maxLines = 1)
            Text(
                status,
                style = MaterialTheme.typography.labelMedium,
                color = if (highlight && enabled) scheme.primary else scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FreshOtpBanner(otp: FreshOtp, onCopy: () -> Unit, onOpen: () -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(15_000); now = System.currentTimeMillis() } }
    if (now - otp.message.date > 10 * 60_000) return
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(scheme.primaryContainer)
            .clickable(onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "${otp.sender.title} · ${shortTime(otp.message.date, now)}",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onPrimaryContainer.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(otp.code, style = MaterialTheme.typography.headlineSmallEmphasized, fontFamily = FontFamily.Monospace, color = scheme.onPrimaryContainer)
        }
        FilledTonalButton(onClick = onCopy) {
            Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Copy")
        }
    }
}

@Composable
private fun PersonPill(person: HubPerson, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .width(68.dp)
            .pressScale(interaction, 0.92f)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            Avatar(
                name = person.name,
                photo = person.photo,
                seed = person.contactId?.toString() ?: person.number,
                size = 56.dp,
                picture = person.contactId?.let { LocalPictures.current.of(it) },
                birthday = person.birthday,
            )
            if (person.hasUnreadSms || person.hasMissedCall) {
                val dotColor = if (person.hasMissedCall) scheme.error else scheme.primary
                Box(
                    Modifier
                        .size(15.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                        .border(2.dp, scheme.surface, CircleShape),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            person.name.substringBefore(' '),
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ActivityCardRow(
    position: CardPosition,
    leading: @Composable () -> Unit,
    title: String,
    subtitle: String,
    trailing: String,
    badge: String?,
    accent: Color,
    trailingIcon: ImageVector? = null,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val press = remember { MutableInteractionSource() }
    SettingsCard(position = position) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pressScale(press, 0.98f)
                .clickable(interactionSource = press, indication = null, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading()
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (trailingIcon != null) {
                        Icon(trailingIcon, null, tint = accent, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (trailingIcon != null && accent == scheme.error) accent else scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(trailing, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                if (badge != null) {
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier.clip(CircleShape).background(accent).padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(badge, style = MaterialTheme.typography.labelSmall, color = scheme.onPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun MissedSetupRow(
    item: MissedSetupItem,
    position: CardPosition,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val icon = when (item) {
        MissedSetupItem.DefaultPhone -> Icons.Rounded.Call
        MissedSetupItem.DefaultSms -> Icons.Rounded.Sms
        MissedSetupItem.Permissions -> Icons.Rounded.Contacts
        MissedSetupItem.CallScreening -> Icons.Rounded.Shield
        MissedSetupItem.DeliveryAlerts -> Icons.Rounded.NotificationsActive
        MissedSetupItem.FullScreenIncoming -> Icons.Rounded.Lock
    }
    val press = remember { MutableInteractionSource() }
    SettingsCard(position = position) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pressScale(press, 0.98f)
                .clickable(interactionSource = press, indication = null, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(scheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = scheme.primary, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.titleSmallEmphasized, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(item.detail, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(scheme.secondaryContainer)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(item.actionLabel, style = MaterialTheme.typography.labelLargeEmphasized, color = scheme.onSecondaryContainer)
            }
        }
    }
}

@Composable
private fun PersonQuickSheet(
    person: HubPerson,
    onCall: () -> Unit,
    onMessage: () -> Unit,
    onOpenCard: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val haptics = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Avatar(
                name = person.name,
                photo = person.photo,
                seed = person.contactId?.toString() ?: person.number,
                size = 68.dp,
                picture = person.contactId?.let { LocalPictures.current.of(it) },
                birthday = person.birthday,
            )
            Spacer(Modifier.height(10.dp))
            Text(person.name, style = MaterialTheme.typography.headlineSmallEmphasized, color = scheme.onSurface)
            if (person.number != person.name) {
                Text(person.number, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(
                    onClick = { haptics.play(Haptic.Send); onCall() },
                    modifier = Modifier.weight(1f).height(52.dp),
                ) {
                    Icon(Icons.Rounded.Call, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Call")
                }
                FilledTonalButton(
                    onClick = { haptics.play(Haptic.Tap); onMessage() },
                    modifier = Modifier.weight(1f).height(52.dp),
                ) {
                    Icon(Icons.Rounded.Sms, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Message")
                }
            }
            if (onOpenCard != null) {
                Spacer(Modifier.height(10.dp))
                FilledTonalButton(
                    onClick = { haptics.play(Haptic.Tap); onOpenCard() },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Rounded.Person, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open contact card")
                }
            }
        }
    }
}
