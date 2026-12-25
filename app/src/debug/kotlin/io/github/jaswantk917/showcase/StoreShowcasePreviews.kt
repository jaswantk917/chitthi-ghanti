package io.github.jaswantk917.showcase

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.SwapCalls
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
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
import io.github.jaswantk917.ghanti.data.Contact
import io.github.jaswantk917.ghanti.data.HomeState
import io.github.jaswantk917.ghanti.data.IgnoreRule
import io.github.jaswantk917.ghanti.data.Kind
import io.github.jaswantk917.ghanti.data.PhoneNumber
import io.github.jaswantk917.ghanti.data.RecentRow
import io.github.jaswantk917.ghanti.data.Recents
import io.github.jaswantk917.ghanti.data.RecordRule
import io.github.jaswantk917.ghanti.data.WhatsApp
import io.github.jaswantk917.ghanti.screen.Outcome
import io.github.jaswantk917.ghanti.signals.Guess
import io.github.jaswantk917.ghanti.signals.Signal
import io.github.jaswantk917.ghanti.signals.Strength
import io.github.jaswantk917.ghanti.ui.home.ContactCardActions
import io.github.jaswantk917.ghanti.ui.home.ContactCardPreview
import io.github.jaswantk917.ghanti.ui.home.HomeActions
import io.github.jaswantk917.ghanti.ui.home.HomeScreen
import io.github.jaswantk917.ghanti.ui.home.Setup
import io.github.jaswantk917.ghanti.ui.incall.AnswerGreen
import io.github.jaswantk917.ghanti.ui.incall.ArtColors
import io.github.jaswantk917.ghanti.ui.incall.CallArt
import io.github.jaswantk917.ghanti.ui.incall.DeclineRed
import io.github.jaswantk917.ghanti.ui.incall.MadeTop
import io.github.jaswantk917.ghanti.ui.incall.PhotoTheme
import io.github.jaswantk917.ghanti.ui.incall.Picks
import io.github.jaswantk917.ghanti.ui.theme.GhantiTheme
import io.github.jaswantk917.sheet.DarkMode
import java.time.DayOfWeek

internal const val PHONE_SPEC = "spec:width=412dp,height=800dp,dpi=420"

internal object PreviewFixtures {
    const val minute = 60_000L
    const val hour = 60 * minute
    const val day = 24 * hour
    val now: Long = System.currentTimeMillis()
    val clock: Long = now / (15 * minute) * (15 * minute)

    private var nextId = 1L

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

    fun inboxState(): InboxState {
        nextId = 1L
        val bank = business("JM-KUBERB", "Kuber Bank", "JM-KUBERB")
        val otp = sms("JM-KUBERB", "482913 is your OTP to log in to Kuber Bank. It expires in 5 minutes.", 2 * minute, read = false)
        val importantList = listOf(
            chat(bank, Category.Important, otp, classified(otp), unread = 1),
            important(business("VM-IRAILW", "Rail booking", "VM-IRAILW"), sms("VM-IRAILW", "PNR 4521 897632: Simran K, coach S4, berth 32. Train leaves at 9:15 pm.", 40 * minute)),
            important(business("AD-BIJLIB", "Bijli Board", "AD-BIJLIB"), sms("AD-BIJLIB", "Bill of Rs 1,240 due 28 Nov. Pay online.", 3 * hour)),
        )
        val personalList = listOf(
            chat(person("+919000000101", "Simran"), Category.Personal, sms("+919000000101", "Train 9:15 ki hai, platform 4. Late mat hona", 12 * minute, read = false), unread = 2, pinned = true),
            chat(person("+919000000102", "Raj"), Category.Personal, sms("+919000000102", "Main station ke bahar hoon, gate 2 pe", 25 * minute, incoming = false)),
            chat(person("+919000000103", "Rancho"), Category.Personal, sms("+919000000103", "All izz well! Kal subah 7 baje milte hain", 2 * hour)),
            chat(person("+919000000104", "Anjali"), Category.Personal, sms("+919000000104", "Basketball match Sunday ko hai, aa rahe ho?", 5 * hour)),
            chat(person("+919000000105", "Poo"), Category.Personal, sms("+919000000105", "Photos bhejo na, abhi ke abhi", day)),
        )
        return InboxState(
            loaded = true,
            hasPermission = true,
            isDefault = true,
            conversations = mapOf(
                Category.Important to importantList,
                Category.Personal to personalList,
                Category.Promotions to emptyList(),
                Category.Unknown to emptyList(),
            ),
            freshOtp = FreshOtp("482913", bank, otp),
        )
    }

    val simran = Contact(101, "Simran", null, true, listOf(PhoneNumber("+919000000101", "Mobile")))
    val raj = Contact(102, "Raj", null, false, listOf(PhoneNumber("+919000000102", "Mobile")))
    val rancho = Contact(103, "Rancho", null, true, listOf(PhoneNumber("+919000000103", "Mobile")))
    val anjali = Contact(104, "Anjali", null, true, listOf(PhoneNumber("+919000000104", "Mobile")))
    val poo = Contact(105, "Poo", null, false, listOf(PhoneNumber("+919000000105", "Mobile")))
    val munna = Contact(106, "Munna", null, false, listOf(PhoneNumber("+919000000106", "Mobile")))
    val geet = Contact(107, "Geet", null, true, listOf(PhoneNumber("+919000000107", "Mobile")))
    val contacts = listOf(simran, raj, rancho, anjali, poo, munna, geet)

    const val bistroNumber = "+91 90000 77123"
    const val unknownNumber = "+91 90000 41234"

    private fun callEntry(id: Long, number: String, name: String?, kind: Kind, ago: Long, seconds: Long = 0) =
        CallEntry(id, number, name, kind, clock - ago, seconds, false)

    fun recents(): List<RecentRow> {
        val entries = listOf(
            callEntry(1, bistroNumber, null, Kind.Incoming, 23 * minute, 34),
            callEntry(2, "+919000000102", "Raj", Kind.Outgoing, 77 * minute, 240),
            callEntry(3, unknownNumber, null, Kind.Missed, 2 * hour + 6 * minute),
            callEntry(4, "+919000000103", "Rancho", Kind.Incoming, 3 * hour + 38 * minute, 412),
            callEntry(5, "+919000000101", "Simran", Kind.Outgoing, 5 * hour + 12 * minute, 610),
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

    object NoHome : HomeActions {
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

    object NoInbox : InboxActions {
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

    object NoCard : ContactCardActions {
        override fun phoneCall(number: String) {}
        override fun message(number: String) {}
        override fun copy(number: String) {}
        override fun whatsApp(row: WhatsApp.Row) {}
        override fun openInContacts(id: Long) {}
        override fun setCallOnWhatsApp(numbers: List<String>, on: Boolean) {}
        override fun setRecordRule(numbers: List<String>, rule: RecordRule?) {}
        override fun hideFace(number: String, hidden: Boolean) {}
    }
}

@Preview(name = "01_chitthi_otp", device = PHONE_SPEC, showBackground = true)
@Composable
fun Store01ChitthiOtp() {
    ChitthiTheme(darkMode = DarkMode.LIGHT) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).padding(top = 34.dp)) {
            InboxScreen(
                state = remember { PreviewFixtures.inboxState() },
                actions = PreviewFixtures.NoInbox,
                snackbar = remember { SnackbarHostState() },
            )
        }
    }
}

@Preview(name = "02_ghanti_recents", device = PHONE_SPEC, uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
fun Store02GhantiRecents() {
    val onItsWay = remember {
        listOf(Signal("Bistro", Strength.Live, PreviewFixtures.now - 9 * PreviewFixtures.minute, due = PreviewFixtures.now + 6 * PreviewFixtures.minute))
    }
    GhantiTheme(darkMode = DarkMode.DARK) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).padding(top = 34.dp)) {
            HomeScreen(
                state = remember { HomeState(loaded = true, recents = PreviewFixtures.recents(), contacts = PreviewFixtures.contacts) },
                setup = Setup(true, true, true, true),
                expecting = onItsWay,
                usual = emptyMap(),
                actions = PreviewFixtures.NoHome,
                initialFiltersOpen = true,
            )
        }
    }
}

/** Pure-Compose preview of Ghanti's Photo call screen (reuses real PhotoTheme, MadeTop, Portrait, and controls without android.telecom). */
@Composable
private fun PhotoCallPreviewStage(
    art: CallArt,
    status: String,
    title: String,
    secondary: String,
    incoming: Boolean,
    dialingAura: Boolean,
    hintPill: @Composable () -> Unit,
) {
    PhotoTheme(art.seed) {
        val scheme = MaterialTheme.colorScheme
        val dark = io.github.jaswantk917.sheet.LocalDarkTheme.current
        BoxWithConstraints(Modifier.fillMaxSize().background(scheme.surface)) {
            val side = maxWidth
            val width = maxWidth - 48.dp
            val gap = 10.dp
            val split = 16.dp
            val big = (width * 0.42f).coerceIn(128.dp, 168.dp)
            val column = width - big - split
            val pill = (column - gap * 2) / 3
            val small = 52.dp
            val tall = big - small - gap

            // Full-bleed square art fading smoothly into the tinted surface
            Box(Modifier.fillMaxWidth().height(side).clip(androidx.compose.ui.graphics.RectangleShape)) {
                MadeTop(art = art, scale = 1f, colour = if (dialingAura) 0.82f else 1f, moving = false)
                if (dialingAura) {
                    val ringColor = scheme.primary
                    val glowColor = if (dark) scheme.primaryContainer else scheme.primary
                    Canvas(Modifier.fillMaxSize()) {
                        val s = size.width
                        val center = Offset(s * 0.5f, s * 0.42f)
                        val baseR = s * 0.16f
                        val travel = s * 0.48f
                        drawCircle(
                            brush = Brush.radialGradient(
                                0f to glowColor.copy(alpha = if (dark) 0.22f else 0.14f),
                                0.65f to glowColor.copy(alpha = 0.06f),
                                1f to Color.Transparent,
                                center = center,
                                radius = baseR + travel * 0.95f,
                            ),
                            radius = baseR + travel * 0.95f,
                            center = center,
                        )
                        listOf(0.28f, 0.62f).forEach { p ->
                            val eased = 1f - (1f - p) * (1f - p)
                            val r = baseR + travel * eased
                            val alpha = (1f - p) * (1f - p) * (if (dark) 0.58f else 0.48f)
                            drawCircle(
                                color = ringColor.copy(alpha = alpha),
                                radius = r,
                                center = center,
                                style = Stroke(width = (3.2f - 1.5f * eased).dp.toPx()),
                            )
                        }
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.35f to scheme.surface.copy(alpha = 0.32f),
                                0.68f to scheme.surface.copy(alpha = 0.82f),
                                0.90f to scheme.surface.copy(alpha = 0.98f),
                                1f to scheme.surface,
                            ),
                        ),
                )
            }

            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
            ) {
                Text(status, style = MaterialTheme.typography.titleMedium, color = scheme.onSurfaceVariant)
                Spacer(Modifier.height(2.dp))
                val isNum = title.firstOrNull()?.let { it == '+' || it.isDigit() } == true
                Text(
                    title,
                    style = MaterialTheme.typography.displayMediumEmphasized.copy(lineHeight = 1.06.em),
                    color = scheme.onSurface,
                    maxLines = if (isNum) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                    autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = if (isNum) 44.sp else 52.sp, stepSize = 2.sp),
                )
                Spacer(Modifier.height(4.dp))
                Text(secondary, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) {
                    hintPill()
                }
                Spacer(Modifier.height(24.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (incoming) {
                        Column(Modifier.width(column), verticalArrangement = Arrangement.spacedBy(gap)) {
                            PreviewWidePill(Icons.Rounded.CallEnd, "Decline", DeclineRed, Color.White, tall)
                            PreviewWidePill(Icons.Rounded.Sms, "Message", scheme.surfaceContainerHigh, scheme.onSurface, small)
                        }
                        Spacer(Modifier.width(split))
                        PreviewBigRound(Icons.Rounded.Call, AnswerGreen, big, rotation = 0f)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                                PreviewControlPill(Icons.Rounded.Mic, pill, tall, scheme.surfaceContainerHigh, scheme.onSurface)
                                PreviewControlPill(Icons.AutoMirrored.Rounded.VolumeUp, pill, tall, scheme.surfaceContainerHigh, scheme.onSurface)
                                PreviewControlPill(Icons.Rounded.Dialpad, pill, tall, scheme.surfaceContainerHigh, scheme.onSurface)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                                PreviewControlPill(Icons.Rounded.Pause, pill, small, scheme.surfaceContainerHigh, scheme.onSurface)
                                PreviewControlPill(Icons.Rounded.PersonAdd, pill, small, scheme.surfaceContainerHigh, scheme.onSurface)
                                PreviewControlPill(Icons.Rounded.SwapCalls, pill, small, scheme.surfaceContainerHigh, scheme.onSurfaceVariant.copy(alpha = 0.5f))
                            }
                        }
                        Spacer(Modifier.width(split))
                        PreviewBigRound(Icons.Rounded.Call, DeclineRed, big, rotation = 135f)
                    }
                }
                Spacer(Modifier.height(40.dp))
            }
        }
    }
}

@Composable
private fun PreviewWidePill(icon: ImageVector, label: String, container: Color, content: Color, height: Dp) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(minOf(height / 2, 36.dp)))
            .background(container)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = content, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.titleMedium, color = content)
    }
}

@Composable
private fun PreviewControlPill(icon: ImageVector, width: Dp, height: Dp, container: Color, tint: Color) {
    Box(
        Modifier
            .size(width, height)
            .clip(RoundedCornerShape(minOf(width, height) / 2))
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun PreviewBigRound(icon: ImageVector, color: Color, size: Dp, rotation: Float) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(size * 0.3f).graphicsLayer { rotationZ = rotation })
    }
}

@Preview(name = "03_delivery_call", device = PHONE_SPEC, showBackground = true)
@Composable
fun Store03DeliveryCall() {
    val art = remember { CallArt.Courier(ride = false, seed = ArtColors.forBrand(listOf("Swiggy"))) }
    GhantiTheme(darkMode = DarkMode.LIGHT) {
        PhotoCallPreviewStage(
            art = art,
            status = "Incoming call",
            title = PreviewFixtures.bistroNumber,
            secondary = "Not in your contacts",
            incoming = true,
            dialingAura = false,
            hintPill = {
                val scheme = MaterialTheme.colorScheme
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(scheme.tertiaryContainer)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.DeliveryDining, null, tint = scheme.onTertiaryContainer, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Probably Swiggy delivery", style = MaterialTheme.typography.labelLarge, color = scheme.onTertiaryContainer)
                }
            },
        )
    }
}

@Preview(name = "04_photo_call", device = PHONE_SPEC, uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
fun Store04PhotoCall() {
    val art = remember { Picks.art("portrait:1", "Anjali")!! }
    GhantiTheme(darkMode = DarkMode.DARK) {
        PhotoCallPreviewStage(
            art = art,
            status = "Calling…",
            title = "Anjali",
            secondary = "+91 90000 00104",
            incoming = false,
            dialingAura = true,
            hintPill = {
                val scheme = MaterialTheme.colorScheme
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(scheme.surfaceContainerHigh)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.EditNote, null, tint = scheme.onSurface, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Add a note", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                }
            },
        )
    }
}

@Preview(name = "05_contact_ignore", device = PHONE_SPEC, showBackground = true)
@Composable
fun Store05ContactIgnore() {
    val chatur = remember {
        Contact(
            id = 9_999_001L,
            name = "Chatur",
            photo = null,
            starred = false,
            numbers = listOf(PhoneNumber("+91 90000 00108", "Office")),
        )
    }
    val schedule = remember {
        IgnoreRule.Schedule(
            days = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY),
            startMin = 21 * 60,
            endMin = 9 * 60,
        )
    }
    GhantiTheme(darkMode = DarkMode.LIGHT) {
        ContactCardPreview(
            contact = chatur,
            usual = "+91 90000 00108",
            recents = emptyList(),
            actions = PreviewFixtures.NoCard,
            picture = "portrait:4",
            ignoreRules = mapOf("9000000108" to schedule),
            initialScrollIndex = 1,
            initialScrollOffset = 460,
            initialOpenChoice = "ignore",
            topPadding = 28.dp,
        )
    }
}

@Preview(name = "06_personal_private", device = PHONE_SPEC, showBackground = true)
@Composable
fun Store06PersonalPrivate() {
    ChitthiTheme(darkMode = DarkMode.LIGHT) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).padding(top = 34.dp)) {
            InboxScreen(
                state = remember { PreviewFixtures.inboxState() },
                actions = PreviewFixtures.NoInbox,
                snackbar = remember { SnackbarHostState() },
                initialCategory = Category.Personal,
            )
        }
    }
}
