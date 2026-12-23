package io.github.jaswantk917.showcase

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.RectF
import android.telecom.Call
import android.telecom.CallAudioState
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.jaswantk917.chitthi.classify.Classifier
import io.github.jaswantk917.chitthi.classify.SenderId
import io.github.jaswantk917.chitthi.data.FreshOtp
import io.github.jaswantk917.chitthi.data.InboxState
import io.github.jaswantk917.chitthi.model.Box as MessageBox
import io.github.jaswantk917.chitthi.model.Category
import io.github.jaswantk917.chitthi.model.Conversation
import io.github.jaswantk917.chitthi.model.Message
import io.github.jaswantk917.chitthi.model.SenderInfo
import io.github.jaswantk917.chitthi.model.Verdict
import io.github.jaswantk917.chitthi.ui.inbox.InboxActions
import io.github.jaswantk917.chitthi.ui.inbox.InboxScreen
import io.github.jaswantk917.chitthi.ui.theme.ChitthiTheme
import io.github.jaswantk917.ghanti.data.CallEntry
import io.github.jaswantk917.ghanti.data.CallStyle
import io.github.jaswantk917.ghanti.data.Contact
import io.github.jaswantk917.ghanti.data.HomeState
import io.github.jaswantk917.ghanti.data.IgnoreRule
import io.github.jaswantk917.ghanti.data.Kind
import io.github.jaswantk917.ghanti.data.Person
import io.github.jaswantk917.ghanti.data.PhoneNumber
import io.github.jaswantk917.ghanti.data.RecentRow
import io.github.jaswantk917.ghanti.data.Recents
import io.github.jaswantk917.ghanti.data.RecordRule
import io.github.jaswantk917.ghanti.data.WhatsApp
import io.github.jaswantk917.ghanti.incall.CallUi
import io.github.jaswantk917.ghanti.incall.Phase
import io.github.jaswantk917.ghanti.screen.Outcome
import io.github.jaswantk917.ghanti.signals.Guess
import io.github.jaswantk917.ghanti.signals.Signal
import io.github.jaswantk917.ghanti.signals.Strength
import io.github.jaswantk917.ghanti.ui.home.ContactCard
import io.github.jaswantk917.ghanti.ui.home.ContactCardActions
import io.github.jaswantk917.ghanti.ui.home.HomeActions
import io.github.jaswantk917.ghanti.ui.home.HomeScreen
import io.github.jaswantk917.ghanti.ui.home.Setup
import io.github.jaswantk917.ghanti.ui.incall.InCallScreen
import io.github.jaswantk917.ghanti.ui.theme.GhantiTheme
import io.github.jaswantk917.ghanti.ui.theme.RoundedFlex
import io.github.jaswantk917.ghanti.ui.theme.SansFlex
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.time.DayOfWeek

/**
 * Play Store & Orion Store framed phone screenshots (1080 × 1920):
 * real Tring Compose screens composited inside a crisp minimal studio phone bezel
 * with clean editorial headlines. Output lands in files/store_showcase.
 */
class StoreShowcaseTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val now = System.currentTimeMillis()
    private val minute = 60_000L
    private val clock = now / (15 * minute) * (15 * minute)
    private val hour = 60 * minute
    private val day = 24 * hour
    private var nextId = 1L

    private data class PosterSpec(
        val fileName: String,
        val eyebrow: String,
        val headline: String,
        val subtitle: String,
        val bgTop: Color,
        val bgBottom: Color,
        val ink: Color,
        val subInk: Color,
        val eyebrowBg: Color,
        val eyebrowInk: Color,
        val darkCanvas: Boolean,
        val darkStatusBarIcons: Boolean,
        val bottomScrimColor: Color? = null,
    )

    private fun prepareActivity() {
        rule.runOnUiThread {
            rule.activity.setShowWhenLocked(true)
            rule.activity.setTurnScreenOn(true)
            rule.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            rule.activity.enableEdgeToEdge()
        }
    }

    private fun renderPoster(
        spec: PosterSpec,
        dark: Boolean,
        manualClock: Boolean = false,
        captureDialogOverBackdrop: Boolean = false,
        afterSettle: () -> Unit = {},
        body: @Composable () -> Unit,
    ) {
        prepareActivity()
        rule.mainClock.autoAdvance = !manualClock
        var captured by mutableStateOf<Bitmap?>(null)
        rule.setContent {
            val shot = captured
            if (shot == null) {
                val density = LocalDensity.current
                val base = LocalConfiguration.current
                val night = remember(base, dark) {
                    Configuration(base).apply {
                        uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                            if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
                    }
                }
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, 1f),
                    LocalConfiguration provides night,
                ) {
                    val size = with(LocalDensity.current) { Modifier.requiredSize(APP_W.toDp(), APP_H.toDp()) }
                    Box(size.testTag(APP_TAG)) { body() }
                }
            } else {
                CompositionLocalProvider(LocalDensity provides Density(1f, 1f)) {
                    Box(Modifier.requiredSize(POSTER_W.dp, POSTER_H.dp).testTag(POSTER_TAG)) {
                        StorePoster(shot, spec)
                    }
                }
            }
        }
        settle()
        afterSettle()
        val baseBmp = rule.onNodeWithTag(APP_TAG).captureToImage().asAndroidBitmap()
        captured = if (captureDialogOverBackdrop) {
            val dialogBmp = rule.onNode(isDialog()).captureToImage().asAndroidBitmap()
            val merged = Bitmap.createBitmap(baseBmp.width, baseBmp.height, Bitmap.Config.ARGB_8888)
            val canvas = AndroidCanvas(merged)
            canvas.drawBitmap(baseBmp, 0f, 0f, null)
            // Keep the top of the sheet (with collapsed avatar + contact name) visible below the status bar
            val srcTop = 0
            val copyH = minOf(dialogBmp.height, baseBmp.height)
            val srcRect = android.graphics.Rect(0, srcTop, minOf(dialogBmp.width, baseBmp.width), srcTop + copyH)
            val dstRect = android.graphics.Rect(0, 0, minOf(dialogBmp.width, baseBmp.width), copyH)
            canvas.drawBitmap(dialogBmp, srcRect, dstRect, null)
            merged
        } else {
            baseBmp
        }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        val dir = File(rule.activity.getExternalFilesDir(null), "store_showcase").apply { mkdirs() }
        File(dir, "${spec.fileName}.png").outputStream().use {
            rule.onNodeWithTag(POSTER_TAG).captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun settle() {
        rule.mainClock.advanceTimeBy(1_500)
        repeat(8) { Thread.sleep(80); rule.mainClock.advanceTimeBy(100) }
    }

    // ---- Shared demo fixtures ----

    private fun sms(address: String, body: String, ago: Long, incoming: Boolean = true, read: Boolean = true) =
        Message("s$nextId", nextId++, false, nextId, address, body, now - ago, if (incoming) MessageBox.Inbox else MessageBox.Sent, read)

    private fun chat(
        sender: SenderInfo,
        category: Category,
        latest: Message,
        verdict: Verdict = Verdict(category),
        unread: Int = 0,
        pinned: Boolean = false,
    ) = Conversation(sender.key, category, sender, latest, verdict, unread, pinned)

    private fun classified(message: Message) =
        Classifier.classify(SenderId.parse(message.address), message.body, isContact = false)

    private fun important(sender: SenderInfo, message: Message) =
        chat(sender, Category.Important, message, classified(message))

    private fun person(key: String, name: String) =
        SenderInfo(key, name, null, canReply = true, replyAddresses = listOf(key), isContact = true)

    private fun business(key: String, name: String, subtitle: String) =
        SenderInfo(key, name, subtitle, canReply = false)

    private fun inboxState(): InboxState {
        val bank = business("JM-KUBERB", "Kuber Bank", "JM-KUBERB")
        val otp = sms("JM-KUBERB", "482913 is your OTP to log in to Kuber Bank. It expires in 5 minutes. Never share it with anyone.", 2 * minute, read = false)
        val importantList = listOf(
            chat(bank, Category.Important, otp, classified(otp), unread = 1),
            important(business("VM-IRAILW", "Rail booking", "VM-IRAILW"), sms("VM-IRAILW", "PNR 4521 897632: Simran K, coach S4, berth 32. Train leaves at 9:15 pm from platform 4.", 40 * minute)),
            important(business("AD-BIJLIB", "Bijli Board", "AD-BIJLIB"), sms("AD-BIJLIB", "Your bill of Rs 1,240 is due on 28 Nov. Pay online to avoid a late fee.", 3 * hour)),
            important(business("JM-KUBERD", "Kuber Bank", "JM-KUBERD"), sms("JM-KUBERD", "Rs 650 debited from A/c XX4410 at Chai Tapri on 24 Nov.", 6 * hour)),
        )
        val personalList = listOf(
            chat(person("+919000000101", "Simran"), Category.Personal, sms("+919000000101", "Train 9:15 ki hai, platform 4. Late mat hona", 12 * minute, read = false), unread = 2, pinned = true),
            chat(person("+919000000102", "Raj"), Category.Personal, sms("+919000000102", "Main station ke bahar hoon, gate 2 pe", 25 * minute, incoming = false)),
            chat(person("+919000000103", "Babu Bhaiya"), Category.Personal, sms("+919000000103", "Kal dukaan 7 baje khulegi, time pe aana", 2 * hour)),
            chat(person("+919000000104", "Anjali"), Category.Personal, sms("+919000000104", "Basketball match Sunday ko hai, aa rahe ho?", 5 * hour)),
            chat(person("+919000000105", "Poo"), Category.Personal, sms("+919000000105", "Photos bhejo na, abhi ke abhi", day)),
        )
        return InboxState(
            loaded = true, hasPermission = true, isDefault = true,
            conversations = mapOf(
                Category.Important to importantList,
                Category.Personal to personalList,
                Category.Promotions to emptyList(),
                Category.Unknown to emptyList(),
            ),
            freshOtp = FreshOtp("482913", bank, otp),
        )
    }

    private val simran = Contact(101, "Simran", null, true, listOf(PhoneNumber("+919000000101", "Mobile")))
    private val raj = Contact(102, "Raj", null, false, listOf(PhoneNumber("+919000000102", "Mobile")))
    private val babu = Contact(103, "Babu Bhaiya", null, true, listOf(PhoneNumber("+919000000103", "Mobile")))
    private val anjali = Contact(104, "Anjali", null, true, listOf(PhoneNumber("+919000000104", "Mobile")))
    private val poo = Contact(105, "Poo", null, false, listOf(PhoneNumber("+919000000105", "Mobile")))
    private val munna = Contact(106, "Munna", null, false, listOf(PhoneNumber("+919000000106", "Mobile")))
    private val geet = Contact(107, "Geet", null, true, listOf(PhoneNumber("+919000000107", "Mobile")))
    private val contacts = listOf(simran, raj, babu, anjali, poo, munna, geet)

    private val bistroNumber = "+91 90000 77123"
    private val unknownNumber = "+91 90000 41234"

    private fun callEntry(number: String, name: String?, kind: Kind, ago: Long, seconds: Long = 0) =
        CallEntry(nextId++, number, name, kind, clock - ago, seconds, false)

    private fun recents(): List<RecentRow> {
        val entries = listOf(
            callEntry(bistroNumber, null, Kind.Incoming, 23 * minute, 34),
            callEntry("+919000000102", "Raj", Kind.Outgoing, 77 * minute, 240),
            callEntry(unknownNumber, null, Kind.Missed, 2 * hour + 6 * minute),
            callEntry("+919000000103", "Babu Bhaiya", Kind.Incoming, 3 * hour + 38 * minute, 412),
            callEntry("+919000000101", "Simran", Kind.Outgoing, 5 * hour + 12 * minute, 610),
            callEntry("+919000000105", "Poo", Kind.Missed, day + 2 * hour + 44 * minute),
            callEntry("+919000000106", "Munna", Kind.Outgoing, day + 5 * hour + 19 * minute, 95),
        )
        val bistro = Outcome(bistroNumber, clock - 23 * minute, rang = true, Guess("Probably Bistro delivery", brands = listOf("Bistro")))
        val silenced = Outcome(unknownNumber, clock - 2 * hour - 6 * minute, rang = false, null)
        return Recents.group(entries.sortedByDescending { it.date }).map { group ->
            val contact = contacts.firstOrNull { c -> c.numbers.any { it.number == group.number } }
            RecentRow(
                group, contact?.name, null, contact?.id,
                outcome = when (group.number) {
                    bistroNumber -> bistro
                    unknownNumber -> silenced
                    else -> null
                },
            )
        }
    }

    private fun blankCall(): Call {
        val unsafeClass = Class.forName("sun.misc.Unsafe")
        val unsafe = unsafeClass.getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null)
        return unsafeClass.getMethod("allocateInstance", Class::class.java).invoke(unsafe, Call::class.java) as Call
    }

    // ---- 6 Store Posters ----

    @Test
    fun slide01_chitthiOtp() {
        val state = inboxState()
        renderPoster(
            spec = PosterSpec(
                fileName = "01_chitthi_otp",
                eyebrow = "CHITTHI  ·  SMS",
                headline = "One-tap OTPs.\nZero clutter.",
                subtitle = "Codes, bills and travel sorted automatically.",
                bgTop = Color(0xFFF3F6FC),
                bgBottom = Color(0xFFE5ECF9),
                ink = Color(0xFF0E1B38),
                subInk = Color(0xFF42506B),
                eyebrowBg = Color(0xFFDCE7FB),
                eyebrowInk = Color(0xFF1A4B9C),
                darkCanvas = false,
                darkStatusBarIcons = true,
                bottomScrimColor = Color(0xFFFDFBFF),
            ),
            dark = false,
        ) {
            ChitthiTheme { InboxScreen(state, NoInbox, remember { SnackbarHostState() }) }
        }
    }

    @Test
    fun slide02_ghantiRecents() {
        val onItsWay = listOf(Signal("Bistro", Strength.Live, now - 9 * minute, due = now + 6 * minute))
        renderPoster(
            spec = PosterSpec(
                fileName = "02_ghanti_recents",
                eyebrow = "GHANTI  ·  PHONE",
                headline = "Strangers quiet.\nDeliveries ring.",
                subtitle = "Expected orders break through. Spam stays silent.",
                bgTop = Color(0xFF0C1018),
                bgBottom = Color(0xFF151C2B),
                ink = Color(0xFFF5F7FC),
                subInk = Color(0xFF9EAAC0),
                eyebrowBg = Color(0xFF232C3F),
                eyebrowInk = Color(0xFFF6C76B),
                darkCanvas = true,
                darkStatusBarIcons = false,
                bottomScrimColor = Color(0xFF111318),
            ),
            dark = true,
        ) {
            GhantiTheme {
                HomeScreen(
                    HomeState(loaded = true, recents = recents(), contacts = contacts),
                    Setup(true, true, true, true),
                    onItsWay,
                    emptyMap(),
                    NoHome,
                )
            }
        }
    }

    @Test
    fun slide03_deliveryCall() {
        val rider = CallUi(
            call = blankCall(),
            phase = Phase.Ringing,
            number = bistroNumber,
            person = null,
            networkName = null,
            connectedAt = 0,
            createdAt = now - 4_000,
            outcome = Outcome(bistroNumber, now - 4_000, rang = true, Guess("Probably Swiggy delivery", brands = listOf("Swiggy"))),
            canHold = false,
            canMerge = false,
            canSwap = false,
            isConference = false,
            sims = emptyList(),
        )
        val earpiece = CallAudioState(false, CallAudioState.ROUTE_EARPIECE, CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER)
        renderPoster(
            spec = PosterSpec(
                fileName = "03_delivery_call",
                eyebrow = "DELIVERY AWARE",
                headline = "Know the rider\nbefore you pick up.",
                subtitle = "Live order context right on your call screen.",
                bgTop = Color(0xFFFDF5EE),
                bgBottom = Color(0xFFF6E4D2),
                ink = Color(0xFF27170C),
                subInk = Color(0xFF6B4D38),
                eyebrowBg = Color(0xFFF6D9BF),
                eyebrowInk = Color(0xFF9E4408),
                darkCanvas = false,
                darkStatusBarIcons = true,
            ),
            dark = false,
            manualClock = true,
            afterSettle = { rule.mainClock.advanceTimeBy(600) },
        ) {
            GhantiTheme {
                InCallScreen(
                    rider, emptyList(), earpiece, endedAt = null, noting = false,
                    onNoting = {}, onAddCall = {}, style = CallStyle.Photo,
                )
            }
        }
    }

    @Test
    fun slide04_photoCall() {
        val call = CallUi(
            call = blankCall(),
            phase = Phase.Dialing,
            number = "+91 90000 00104",
            person = Person("Anjali", null, null, picture = "portrait:1"),
            networkName = null,
            connectedAt = 0,
            createdAt = now - 3_000,
            outcome = null,
            canHold = true,
            canMerge = false,
            canSwap = false,
            isConference = false,
            sims = emptyList(),
        )
        val earpiece = CallAudioState(false, CallAudioState.ROUTE_EARPIECE, CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER)
        renderPoster(
            spec = PosterSpec(
                fileName = "04_photo_call",
                eyebrow = "PHOTO CALL SCREEN",
                headline = "Full-bleed art.\nTinted to match.",
                subtitle = "Adaptive colors & gentle aura on every call.",
                bgTop = Color(0xFF171014),
                bgBottom = Color(0xFF25171F),
                ink = Color(0xFFFBF3F6),
                subInk = Color(0xFFC2A6B1),
                eyebrowBg = Color(0xFF35202B),
                eyebrowInk = Color(0xFFF5A7C2),
                darkCanvas = true,
                darkStatusBarIcons = false,
            ),
            dark = true,
            manualClock = true,
            afterSettle = { rule.mainClock.advanceTimeBy(900) },
        ) {
            GhantiTheme {
                InCallScreen(
                    call, emptyList(), earpiece, endedAt = null, noting = false,
                    onNoting = {}, onAddCall = {}, style = CallStyle.Photo,
                )
            }
        }
    }

    @Test
    fun slide05_contactIgnore() {
        val babuContact = Contact(
            id = 9_999_001L,
            name = "Babu Bhaiya",
            photo = null,
            starred = false,
            numbers = listOf(PhoneNumber("+91 90000 00103", "Shop")),
        )
        val babuCalls = listOf(
            CallEntry(801, "+919000000103", "Babu Bhaiya", Kind.Incoming, now - day, 8 * 60, false),
            CallEntry(802, "+919000000103", "Babu Bhaiya", Kind.Outgoing, now - 3 * day, 14 * 60, false),
        )
        val babuRecents = Recents.group(babuCalls).map { RecentRow(it, "Babu Bhaiya", null, babuContact.id, null) }
        val schedule = IgnoreRule.Schedule(
            days = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY),
            startMin = 21 * 60,
            endMin = 9 * 60,
        )
        renderPoster(
            spec = PosterSpec(
                fileName = "05_contact_ignore",
                eyebrow = "CONTACT CARD",
                headline = "Quiet anyone,\non your schedule.",
                subtitle = "Silence calls by day and hour — without blocking.",
                bgTop = Color(0xFFEEF4F1),
                bgBottom = Color(0xFFDEEAE4),
                ink = Color(0xFF102119),
                subInk = Color(0xFF455C51),
                eyebrowBg = Color(0xFFD2E5DB),
                eyebrowInk = Color(0xFF1D543C),
                darkCanvas = false,
                darkStatusBarIcons = true,
                bottomScrimColor = Color(0xFFD7EBE0),
            ),
            dark = false,
            captureDialogOverBackdrop = true,
            afterSettle = {
                rule.onAllNodes(hasScrollAction()).onFirst().performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 1260f) }
                settle()
            },
        ) {
            GhantiTheme(amoled = false) {
                Box(Modifier.fillMaxSize().background(Color(0xFFF7F9FC)))
                ContactCard(
                    contact = babuContact,
                    usual = "+91 90000 00103",
                    recents = babuRecents,
                    callOnWhatsApp = emptySet(),
                    record = null,
                    hiddenFaces = emptySet(),
                    actions = NoCardActions,
                    onDismiss = {},
                    picture = "portrait:4",
                    ignoreRules = mapOf("9000000103" to schedule),
                )
            }
        }
    }

    @Test
    fun slide06_chitthiPersonal() {
        val state = inboxState()
        renderPoster(
            spec = PosterSpec(
                fileName = "06_personal_private",
                eyebrow = "PRIVATE BY DESIGN",
                headline = "People up front.\nZero ads. Ever.",
                subtitle = "No account. Messages & calls never leave your phone.",
                bgTop = Color(0xFFF2F3FA),
                bgBottom = Color(0xFFE3E6F6),
                ink = Color(0xFF121833),
                subInk = Color(0xFF4C5473),
                eyebrowBg = Color(0xFFDBDFF5),
                eyebrowInk = Color(0xFF2D3E8F),
                darkCanvas = false,
                darkStatusBarIcons = true,
            ),
            dark = false,
            afterSettle = {
                rule.mainClock.autoAdvance = false
                rule.onAllNodesWithText("Personal", substring = true).onFirst().performClick()
                settle()
            },
        ) {
            ChitthiTheme { InboxScreen(state, NoInbox, remember { SnackbarHostState() }) }
        }
    }

    // ---- Studio Minimal Poster + Phone Mockup Frame ----

    @Composable
    private fun StorePoster(screen: Bitmap, spec: PosterSpec) {
        val imageBitmap = remember(screen) { screen.asImageBitmap() }
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(spec.bgTop, spec.bgBottom))),
        ) {
            // Editorial header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 66.dp, start = 64.dp, end = 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(spec.eyebrowBg)
                        .padding(horizontal = 22.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = spec.eyebrow,
                        fontFamily = SansFlex,
                        fontWeight = FontWeight(750),
                        fontSize = 18.sp,
                        letterSpacing = 0.11.em,
                        color = spec.eyebrowInk,
                    )
                }
                Spacer(Modifier.height(22.dp))
                Text(
                    text = spec.headline,
                    fontFamily = RoundedFlex,
                    fontWeight = FontWeight(850),
                    fontSize = 72.sp,
                    lineHeight = 76.sp,
                    letterSpacing = (-0.032).em,
                    color = spec.ink,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = spec.subtitle,
                    fontFamily = SansFlex,
                    fontWeight = FontWeight(500),
                    fontSize = 27.sp,
                    lineHeight = 35.sp,
                    color = spec.subInk,
                    textAlign = TextAlign.Center,
                )
            }

            // Minimal flagship phone frame (centered below header)
            MinimalPhoneFrame(
                imageBitmap = imageBitmap,
                darkCanvas = spec.darkCanvas,
                darkStatusBarIcons = spec.darkStatusBarIcons,
                bottomScrimColor = spec.bottomScrimColor,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 38.dp),
            )
        }
    }

    @Composable
    private fun MinimalPhoneFrame(
        imageBitmap: androidx.compose.ui.graphics.ImageBitmap,
        darkCanvas: Boolean,
        darkStatusBarIcons: Boolean,
        bottomScrimColor: Color?,
        modifier: Modifier = Modifier,
    ) {
        val frameW = 816.dp
        val frameH = 1480.dp
        val outerRadius = 60.dp
        val bezel = 16.dp
        val innerRadius = 46.dp

        val chassisTop = if (darkCanvas) Color(0xFF2E3340) else Color(0xFF232730)
        val chassisBottom = if (darkCanvas) Color(0xFF1A1E27) else Color(0xFF12151B)
        val rimColor = if (darkCanvas) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.14f)
        val keyColor = if (darkCanvas) Color(0xFF343A48) else Color(0xFF2A2F3A)

        Box(modifier = modifier.size(frameW + 10.dp, frameH + 20.dp), contentAlignment = Alignment.TopCenter) {
            // Smooth Gaussian studio drop shadow (zero banding)
            Canvas(Modifier.size(frameW, frameH)) {
                drawIntoCanvas { canvas ->
                    val ambientPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        color = (if (darkCanvas) Color.Black else Color(0xFF0A1428))
                            .copy(alpha = if (darkCanvas) 0.55f else 0.22f)
                            .toArgb()
                        maskFilter = BlurMaskFilter(56f, BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.nativeCanvas.drawRoundRect(
                        RectF(8f, 34f, size.width - 8f, size.height + 24f),
                        60f, 60f, ambientPaint,
                    )
                    val contactPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        color = (if (darkCanvas) Color.Black else Color(0xFF0A1428))
                            .copy(alpha = if (darkCanvas) 0.42f else 0.14f)
                            .toArgb()
                        maskFilter = BlurMaskFilter(18f, BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.nativeCanvas.drawRoundRect(
                        RectF(2f, 10f, size.width - 2f, size.height + 8f),
                        60f, 60f, contactPaint,
                    )
                }
            }

            // Subtle hardware buttons on right rail (power + volume)
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-1).dp, y = 290.dp)
                    .size(width = 6.dp, height = 74.dp)
                    .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                    .background(keyColor),
            )
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-1).dp, y = 400.dp)
                    .size(width = 6.dp, height = 136.dp)
                    .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                    .background(keyColor),
            )

            // Outer matte titanium/graphite chassis
            Box(
                Modifier
                    .size(frameW, frameH)
                    .clip(RoundedCornerShape(outerRadius))
                    .background(Brush.verticalGradient(listOf(chassisTop, chassisBottom)))
                    .border(1.5.dp, rimColor, RoundedCornerShape(outerRadius))
                    .padding(bezel),
            ) {
                // Inner glass display
                Box(
                    Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(innerRadius))
                        .background(Color(0xFF0E1015)),
                ) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        filterQuality = FilterQuality.High,
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Clean minimal status bar (9:41 + centered camera punch-hole + signal/wifi/battery)
                    MinimalStatusBar(
                        darkIcons = darkStatusBarIcons,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )

                    // Optional soft edge-to-edge bottom scrim so list rows fade cleanly behind the gesture pill
                    if (bottomScrimColor != null) {
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(46.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, bottomScrimColor.copy(alpha = 0.94f), bottomScrimColor),
                                    ),
                                ),
                        )
                    }

                    // Clean bottom gesture pill
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp)
                            .size(width = 164.dp, height = 6.dp)
                            .clip(CircleShape)
                            .background(
                                (if (darkStatusBarIcons) Color.Black else Color.White).copy(alpha = 0.28f),
                            ),
                    )

                    // Subtle inner screen glass edge
                    Box(
                        Modifier
                            .fillMaxSize()
                            .border(1.dp, Color.Black.copy(alpha = 0.22f), RoundedCornerShape(innerRadius)),
                    )
                }
            }
        }
    }

    @Composable
    private fun MinimalStatusBar(darkIcons: Boolean, modifier: Modifier = Modifier) {
        val ink = if (darkIcons) Color(0xFF141820) else Color(0xFFF4F6FA)
        Box(
            modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 34.dp),
        ) {
            Text(
                text = "9:41",
                fontFamily = SansFlex,
                fontWeight = FontWeight(650),
                fontSize = 21.sp,
                color = ink,
                modifier = Modifier.align(Alignment.CenterStart),
            )

            // Minimal centered front camera punch-hole
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0A0C10))
                    .border(1.dp, Color(0xFF282E3A), CircleShape),
            )

            // Vector signal + wifi + battery cluster
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Signal bars
                Canvas(Modifier.size(width = 22.dp, height = 16.dp)) {
                    val barW = 3.6f
                    val gap = 2.4f
                    val heights = floatArrayOf(0.40f, 0.58f, 0.78f, 1.0f)
                    heights.forEachIndexed { i, f ->
                        val h = size.height * f
                        drawRoundRect(
                            color = ink,
                            topLeft = Offset(i * (barW + gap), size.height - h),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(1.5f, 1.5f),
                        )
                    }
                }
                // Wi-Fi arcs
                Canvas(Modifier.size(width = 22.dp, height = 16.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height - 2f
                    drawCircle(ink, radius = 2.1f, center = Offset(cx, cy))
                    listOf(6.8f, 11.4f, 16.0f).forEach { r ->
                        drawArc(
                            color = ink,
                            startAngle = -132f,
                            sweepAngle = 84f,
                            useCenter = false,
                            topLeft = Offset(cx - r, cy - r),
                            size = Size(r * 2f, r * 2f),
                            style = Stroke(width = 2.1f, cap = StrokeCap.Round),
                        )
                    }
                }
                // Battery
                Canvas(Modifier.size(width = 30.dp, height = 15.dp)) {
                    val bodyW = size.width - 4f
                    drawRoundRect(
                        color = ink.copy(alpha = 0.85f),
                        topLeft = Offset(0f, 1f),
                        size = Size(bodyW, size.height - 2f),
                        cornerRadius = CornerRadius(4f, 4f),
                        style = Stroke(width = 1.8f),
                    )
                    drawRoundRect(
                        color = ink,
                        topLeft = Offset(3f, 4f),
                        size = Size((bodyW - 6f) * 0.86f, size.height - 8f),
                        cornerRadius = CornerRadius(2f, 2f),
                    )
                    drawRoundRect(
                        color = ink.copy(alpha = 0.85f),
                        topLeft = Offset(bodyW + 1.5f, size.height * 0.30f),
                        size = Size(2.5f, size.height * 0.40f),
                        cornerRadius = CornerRadius(1.5f, 1.5f),
                    )
                }
            }
        }
    }

    private object NoHome : HomeActions {
        override fun call(number: String) {}
        override fun message(number: String) {}
        override fun copy(number: String) {}
        override fun block(number: String) {}
        override fun addContact(number: String) {}
        override fun openContact(id: Long) {}
        override fun setUsual(contactId: Long, number: String?) {}
        override fun setRecordRule(numbers: List<String>, rule: RecordRule?) {}
        override fun saveMemo(number: String, at: Long, label: String?, note: String) {}
        override fun delete(row: RecentRow) {}
        override fun keypad() {}
        override fun settings() {}
        override fun expecting() {}
        override fun makeDefault() {}
        override fun allowNotifications() {}
        override fun allowFullScreen() {}
        override fun recentsSeen() {}
    }

    private object NoInbox : InboxActions {
        override fun open(conversation: Conversation) {}
        override fun contact(conversation: Conversation) {}
        override fun newChat() {}
        override fun search() {}
        override fun settings() {}
        override fun makeDefault() {}
        override fun markRead(conversation: Conversation) {}
        override fun markAllRead(category: Category) {}
        override fun setPinned(conversation: Conversation, pinned: Boolean) {}
        override fun moveTo(conversation: Conversation, category: Category) {}
        override suspend fun delete(conversation: Conversation) = false
    }

    private object NoCardActions : ContactCardActions {
        override fun phoneCall(number: String) {}
        override fun message(number: String) {}
        override fun copy(number: String) {}
        override fun whatsApp(row: WhatsApp.Row) {}
        override fun openInContacts(id: Long) {}
        override fun setCallOnWhatsApp(numbers: List<String>, on: Boolean) {}
        override fun setRecordRule(numbers: List<String>, rule: RecordRule?) {}
        override fun hideFace(number: String, hidden: Boolean) {}
    }

    private companion object {
        const val APP_TAG = "store-app"
        const val POSTER_TAG = "store-poster"
        const val POSTER_W = 1080
        const val POSTER_H = 1920
        // Exact aspect ratio of the inner screen glass (784 × 1448) scaled up to 1080 wide
        const val APP_W = 1080
        const val APP_H = 1995
    }
}
