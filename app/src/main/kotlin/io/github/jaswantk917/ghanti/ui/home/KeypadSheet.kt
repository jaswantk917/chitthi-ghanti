package io.github.jaswantk917.ghanti.ui.home

import android.content.ClipDescription
import android.content.ClipboardManager
import android.telecom.PhoneAccountHandle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import io.github.jaswantk917.ghanti.data.ActiveSim
import io.github.jaswantk917.ghanti.data.Contact
import io.github.jaswantk917.ghanti.data.Kind
import io.github.jaswantk917.ghanti.data.LocalPictures
import io.github.jaswantk917.ghanti.data.RecentRow
import io.github.jaswantk917.ghanti.data.SpecialCode
import io.github.jaswantk917.ghanti.data.T9
import io.github.jaswantk917.ghanti.signals.DeliveryRules
import io.github.jaswantk917.ghanti.ui.components.Avatar
import io.github.jaswantk917.ghanti.ui.components.Dialpad
import io.github.jaswantk917.ghanti.ui.components.pressMorph
import io.github.jaswantk917.ghanti.ui.components.rememberDialpadTones
import io.github.jaswantk917.ghanti.ui.util.Haptic
import io.github.jaswantk917.ghanti.ui.util.onLongPress
import io.github.jaswantk917.ghanti.ui.util.pressScale
import io.github.jaswantk917.ghanti.ui.util.rememberHaptics

private data class Match(val name: String?, val number: String, val photo: android.net.Uri?, val score: Int, val affinity: Double)

/**
 * Places the typed phone number dead-center while short, and smoothly reclaims the left side
 * (avoiding the backspace button on the right) before font auto-sizing or ellipsis ever activates.
 */
internal fun placeTypedNumberX(
    totalWidth: Int,
    textWidth: Int,
    startPad: Int,
    endPad: Int,
    trailingWidth: Int,
    gap: Int,
): Int {
    val maxAllowed = (totalWidth - endPad - trailingWidth - gap - textWidth).coerceAtLeast(startPad)
    val centered = (totalWidth - textWidth) / 2
    return centered.coerceIn(startPad, maxAllowed)
}

/** Highlights digits inside [number] matching [queryDigits] while ignoring separators like spaces/dashes. */
internal fun highlightNumber(number: String, queryDigits: String, accent: Color): AnnotatedString {
    if (queryDigits.isEmpty()) return AnnotatedString(number)
    val onlyDigits = StringBuilder()
    val indexMap = IntArray(number.length)
    number.forEachIndexed { idx, ch ->
        if (ch.isDigit()) {
            indexMap[onlyDigits.length] = idx
            onlyDigits.append(ch)
        }
    }
    val start = onlyDigits.indexOf(queryDigits)
    if (start < 0) return AnnotatedString(number)
    val end = start + queryDigits.length
    return buildAnnotatedString {
        append(number)
        for (i in start until end) {
            val pos = indexMap[i]
            addStyle(SpanStyle(color = accent, fontWeight = FontWeight.Bold), pos, pos + 1)
        }
    }
}

/** Highlights the T9-matched prefix/word or initials in [name] for [queryDigits]. */
internal fun highlightName(name: String, queryDigits: String, accent: Color): AnnotatedString {
    if (queryDigits.isEmpty()) return AnnotatedString(name)
    val mapped = T9.digitsOf(name)
    // Prefer matching start of any word
    var idx = 0
    while (idx < mapped.length) {
        while (idx < mapped.length && mapped[idx] == ' ') idx++
        if (idx >= mapped.length) break
        var wordEnd = idx
        while (wordEnd < mapped.length && mapped[wordEnd] != ' ') wordEnd++
        if (mapped.substring(idx, wordEnd).startsWith(queryDigits)) {
            return buildAnnotatedString {
                append(name)
                addStyle(SpanStyle(color = accent, fontWeight = FontWeight.Bold), idx, (idx + queryDigits.length).coerceAtMost(name.length))
            }
        }
        idx = wordEnd
    }
    return AnnotatedString(name)
}

@Composable
fun KeypadSheet(
    initial: String,
    contacts: List<Contact>,
    recents: List<RecentRow>,
    onCall: (String) -> Unit,
    onSpecial: (SpecialCode) -> Unit,
    onDismiss: () -> Unit,
    sims: List<ActiveSim> = emptyList(),
    onCallWithSim: ((String, PhoneAccountHandle) -> Unit)? = null,
    onSave: ((String) -> Unit)? = null,
    onMessage: ((String) -> Unit)? = null,
    onWhatsApp: ((String) -> Unit)? = null,
) {
    val haptics = rememberHaptics()
    val dialpadTones = rememberDialpadTones()
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val isCompactLandscape = config.screenWidthDp > config.screenHeightDp && config.screenHeightDp < 540
    var typed by rememberSaveable { mutableStateOf(initial) }
    var simMenuOpen by remember { mutableStateOf(false) }
    val digits = typed.filter { it.isDigit() }
    val callsByLast10 = remember(recents) {
        recents.flatMap { it.group.entries }.groupBy { DeliveryRules.last10(it.number) }
    }
    val savedLast10s = remember(contacts) {
        contacts.flatMapTo(HashSet()) { c -> c.numbers.map { DeliveryRules.last10(it.number) } }
    }
    val matches = remember(digits, contacts, recents, callsByLast10) {
        if (digits.isEmpty()) emptyList()
        else {
            val now = System.currentTimeMillis()
            fun affinity(starred: Boolean, number: String) = T9.affinity(starred, callsByLast10[DeliveryRules.last10(number)].orEmpty(), now)
            val people = contacts.flatMap { c -> c.numbers.map { Match(c.name, it.number, c.photo, T9.score(digits, c.name, it.number), affinity(c.starred, it.number)) } }
            val strangers = recents.filter { it.name == null }.map { Match(null, it.group.number, null, T9.score(digits, "", it.group.number), affinity(false, it.group.number)) }
            T9.rank(people + strangers, Match::score, Match::affinity)
                .distinctBy { DeliveryRules.last10(it.number) }
                .take(40)
        }
    }
    val lastDialled = remember(recents) { recents.firstOrNull { it.group.latest.kind == Kind.Outgoing }?.group?.number }
    val hasQuickCallbacks = onSave != null || onMessage != null || onWhatsApp != null
    val unsavedTyped = digits.length >= 3 && (digits.length < 10 || DeliveryRules.last10(digits) !in savedLast10s)
    // Show quick chips inside the fixed-height suggestion region (never between suggestions and dialpad)
    // so the dialpad keys never shift vertically while typing.
    val showQuickChipsEmpty = hasQuickCallbacks && unsavedTyped && matches.isEmpty()
    val showQuickChipsInList = hasQuickCallbacks && unsavedTyped && digits.length >= 7 && matches.isNotEmpty()
    // Peek mime type only (never reads clipboard text until user taps Paste, avoiding Android's pasted toast)
    val canPaste = remember(typed) {
        if (typed.isNotEmpty()) false
        else runCatching {
            val desc = context.getSystemService(ClipboardManager::class.java)?.primaryClipDescription
            desc != null && (desc.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) || desc.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML))
        }.getOrDefault(false)
    }

    fun pasteFromClipboard() {
        val clip = runCatching {
            context.getSystemService(ClipboardManager::class.java)?.primaryClip?.getItemAt(0)?.text?.toString()
        }.getOrNull().orEmpty()
        // pauses (,) and waits (;) carry an extension or menu choices after the number
        val number = clip.filter { it.isDigit() || it in "+*#,;" }
        if (number.isNotEmpty()) {
            haptics.play(Haptic.Copy)
            typed = number
        }
    }

    fun onDialKey(key: Char) {
        dialpadTones.play(key)
        typed += key
        // codes act the moment the last key lands, only from keys pressed here: a number arriving from a link or the clipboard never fires one
        SpecialCode.parse(typed)?.let { code ->
            haptics.play(Haptic.Arrive)
            typed = ""
            onSpecial(code)
        }
    }

    fun onCallPress() {
        when {
            typed.isNotBlank() -> { haptics.play(Haptic.Send); onCall(typed) }
            // like the iPhone: an empty pad brings back the last number you dialled
            lastDialled != null -> { haptics.play(Haptic.Segment); typed = lastDialled }
            else -> haptics.play(Haptic.Error)
        }
    }

    val dialableSims = remember(sims) { sims.filter { it.handle != null } }
    val hasDualSim = dialableSims.size > 1 && onCallWithSim != null
    val motion = MaterialTheme.motionScheme
    val suggestionsList = rememberLazyListState()
    LaunchedEffect(digits) {
        if (suggestionsList.firstVisibleItemIndex > 0 || suggestionsList.firstVisibleItemScrollOffset > 0) {
            suggestionsList.scrollToItem(0)
        }
    }
    // Keep scrolling inside the suggestions area completely independent from ModalBottomSheet's drag-to-dismiss
    val keepSheetStill = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset = available
            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
        }
    }
    val typedBar: @Composable (Modifier, Dp, Dp) -> Unit = { rowModifier, startPad, endPad ->
        val minRowHeight = if (isCompactLandscape) 48.dp else 52.dp
        val maxTextSize = if (isCompactLandscape) 28.sp else 36.sp
        val minTextSize = if (isCompactLandscape) 16.sp else 18.sp
        val baseStyle = (if (isCompactLandscape) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displaySmall)
            .copy(lineHeight = 1.15.em)
        Layout(
            modifier = rowModifier,
            content = {
                // Full-width long-press target so pasting works even when the field is empty
                Box(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .combinedClickable(
                            hapticFeedbackEnabled = false,
                            onClick = {},
                            onLongClick = ::pasteFromClipboard,
                        ),
                )
                Text(
                    typed.ifEmpty { " " },
                    style = baseStyle,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.StartEllipsis,
                    autoSize = TextAutoSize.StepBased(minFontSize = minTextSize, maxFontSize = maxTextSize, stepSize = 1.sp),
                )
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    AnimatedVisibility(typed.isNotEmpty(), enter = scaleIn(), exit = scaleOut()) {
                        val interaction = remember { MutableInteractionSource() }
                        Box(
                            Modifier
                                .size(48.dp)
                                .pressScale(interaction, 0.85f)
                                .clip(RoundedCornerShape(24.dp))
                                // holding it clears everything
                                .onLongPress { haptics.play(Haptic.Delete); typed = "" }
                                .clickable(interactionSource = interaction, indication = LocalIndication.current) { haptics.play(Haptic.Tap); typed = typed.dropLast(1) },
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.AutoMirrored.Rounded.Backspace, "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    AnimatedVisibility(typed.isEmpty() && canPaste, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                        val interaction = remember { MutableInteractionSource() }
                        Box(
                            Modifier
                                .size(44.dp)
                                .pressScale(interaction, 0.88f)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = ::pasteFromClipboard),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Rounded.ContentPaste, "Paste number", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp)) }
                    }
                }
            },
        ) { measurables, constraints ->
            val totalWidth = constraints.maxWidth
            val startPx = startPad.roundToPx()
            val endPx = endPad.roundToPx()
            val gapPx = 4.dp.roundToPx()
            val backspaceSizePx = 48.dp.roundToPx()
            val rowHeight = maxOf(minRowHeight.roundToPx(), backspaceSizePx)
            val textMaxWidth = (totalWidth - startPx - endPx - backspaceSizePx - gapPx).coerceAtLeast(0)

            val pastePlaceable = measurables[0].measure(Constraints.fixed(textMaxWidth, rowHeight))
            val textPlaceable = measurables[1].measure(
                Constraints(minWidth = 0, maxWidth = textMaxWidth, minHeight = 0, maxHeight = rowHeight),
            )
            val backspacePlaceable = measurables[2].measure(Constraints.fixed(backspaceSizePx, backspaceSizePx))

            val textX = placeTypedNumberX(
                totalWidth = totalWidth,
                textWidth = textPlaceable.width,
                startPad = startPx,
                endPad = endPx,
                trailingWidth = backspaceSizePx,
                gap = gapPx,
            )
            layout(totalWidth, rowHeight) {
                pastePlaceable.placeRelative(startPx, 0)
                textPlaceable.placeRelative(textX, (rowHeight - textPlaceable.height) / 2)
                backspacePlaceable.placeRelative(totalWidth - endPx - backspaceSizePx, (rowHeight - backspaceSizePx) / 2)
            }
        }
    }

    val quickActionRow: @Composable (Modifier) -> Unit = { rowModifier ->
        Row(
            rowModifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onSave != null) {
                KeypadQuickChip(Icons.Rounded.PersonAdd, "Save") { haptics.play(Haptic.Tap); onSave(typed) }
            }
            if (onMessage != null) {
                KeypadQuickChip(Icons.Rounded.Sms, "Message") { haptics.play(Haptic.Tap); onMessage(typed) }
            }
            if (onWhatsApp != null) {
                KeypadQuickChip(Icons.Rounded.Chat, "WhatsApp") { haptics.play(Haptic.Tap); onWhatsApp(typed) }
            }
        }
    }

    val sheetBg = BottomSheetDefaults.ContainerColor
    val suggestionsBox: @Composable (Modifier, Dp) -> Unit = { boxModifier, horizontalPad ->
        Box(boxModifier) {
            if (matches.isNotEmpty()) {
                LazyColumn(
                    state = suggestionsList,
                    contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 4.dp),
                    verticalArrangement = Arrangement.Top,
                    modifier = Modifier.fillMaxSize().nestedScroll(keepSheetStill),
                ) {
                    items(matches, key = { DeliveryRules.last10(it.number) }) { m ->
                        Suggestion(
                            m,
                            digits = digits,
                            modifier = Modifier.animateItem(
                                fadeInSpec = motion.defaultEffectsSpec(),
                                placementSpec = motion.defaultSpatialSpec(),
                                fadeOutSpec = motion.fastEffectsSpec(),
                            ),
                            onClick = { haptics.play(Haptic.Send); onCall(m.number) },
                        )
                    }
                    if (showQuickChipsInList) {
                        item(key = "quick-actions") {
                            quickActionRow(Modifier.animateItem().padding(top = 4.dp))
                        }
                    }
                }
                if (suggestionsList.canScrollBackward) {
                    Box(
                        Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(16.dp)
                            .background(Brush.verticalGradient(0f to sheetBg, 1f to Color.Transparent)),
                    )
                }
                if (suggestionsList.canScrollForward) {
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(22.dp)
                            .background(Brush.verticalGradient(0f to Color.Transparent, 1f to sheetBg)),
                    )
                }
            }
            AnimatedVisibility(
                visible = showQuickChipsEmpty,
                enter = fadeIn(motion.fastEffectsSpec()),
                exit = fadeOut(motion.fastEffectsSpec()),
                modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = horizontalPad, vertical = 4.dp),
            ) {
                quickActionRow(Modifier)
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        if (isCompactLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                    .padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f).height(274.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    typedBar(Modifier.fillMaxWidth().padding(bottom = 4.dp), 4.dp, 0.dp)
                    suggestionsBox(Modifier.fillMaxWidth().weight(1f), 0.dp)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Dialpad(
                        onKey = ::onDialKey,
                        keyWidth = 74.dp,
                        keyHeight = 48.dp,
                        horizontalGap = 14.dp,
                        verticalGap = 6.dp,
                        compactText = true,
                    )
                    Spacer(Modifier.height(10.dp))
                    Box {
                        val interaction = remember { MutableInteractionSource() }
                        Box(
                            Modifier
                                .size(width = 136.dp, height = 50.dp)
                                .pressScale(interaction, 0.94f)
                                .clip(pressMorph(MaterialShapes.Pill, MaterialShapes.Square, interaction))
                                .background(Color(0xFF1E8E3E))
                                .combinedClickable(
                                    interactionSource = interaction,
                                    indication = LocalIndication.current,
                                    hapticFeedbackEnabled = false,
                                    onClick = ::onCallPress,
                                    onLongClick = if (hasDualSim && typed.isNotBlank()) ({ haptics.play(Haptic.Hold); simMenuOpen = true }) else null,
                                ),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Rounded.Call, "Call", tint = Color.White, modifier = Modifier.size(26.dp)) }
                        if (hasDualSim) {
                            SimCallMenu(
                                expanded = simMenuOpen,
                                sims = dialableSims,
                                onPick = { sim ->
                                    simMenuOpen = false
                                    haptics.play(Haptic.Send)
                                    sim.handle?.let { onCallWithSim?.invoke(typed, it) }
                                },
                                onDismiss = { simMenuOpen = false },
                            )
                        }
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                // Constant-height suggestion box keeps typedBar, Dialpad, and Call button pixel-locked for dialing muscle memory
                suggestionsBox(Modifier.fillMaxWidth().height(196.dp), 16.dp)
                typedBar(Modifier.fillMaxWidth().padding(vertical = 6.dp), 16.dp, 8.dp)
                Spacer(Modifier.height(6.dp))
                Dialpad(onKey = ::onDialKey)
                Spacer(Modifier.height(18.dp))
                Box(contentAlignment = Alignment.Center) {
                    val interaction = remember { MutableInteractionSource() }
                    Box(
                        Modifier
                            .size(76.dp)
                            .pressScale(interaction, 0.9f)
                            .clip(pressMorph(MaterialShapes.Circle, MaterialShapes.Cookie9Sided, interaction))
                            .background(Color(0xFF1E8E3E))
                            .combinedClickable(
                                interactionSource = interaction,
                                indication = LocalIndication.current,
                                hapticFeedbackEnabled = false,
                                onClick = ::onCallPress,
                                onLongClick = if (hasDualSim && typed.isNotBlank()) ({ haptics.play(Haptic.Hold); simMenuOpen = true }) else null,
                            ),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.Call, "Call", tint = Color.White, modifier = Modifier.size(32.dp)) }
                    if (hasDualSim) {
                        SimCallMenu(
                            expanded = simMenuOpen,
                            sims = dialableSims,
                            onPick = { sim ->
                                simMenuOpen = false
                                haptics.play(Haptic.Send)
                                sim.handle?.let { onCallWithSim?.invoke(typed, it) }
                            },
                            onDismiss = { simMenuOpen = false },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KeypadQuickChip(icon: ImageVector, label: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier
            .pressScale(interaction, 0.94f)
            .clip(CircleShape)
            .background(scheme.secondaryContainer)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = scheme.onSecondaryContainer, maxLines = 1)
    }
}

@Composable
private fun SimCallMenu(expanded: Boolean, sims: List<ActiveSim>, onPick: (ActiveSim) -> Unit, onDismiss: () -> Unit) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss, shape = RoundedCornerShape(18.dp)) {
        sims.forEach { sim ->
            val title = if (sim.label.equals("SIM ${sim.slot}", ignoreCase = true)) sim.label else "SIM ${sim.slot} · ${sim.label}"
            DropdownMenuItem(
                text = { Text("Call on $title") },
                leadingIcon = { Icon(Icons.Rounded.SimCard, null) },
                onClick = { onPick(sim) },
            )
        }
    }
}

@Composable
private fun Suggestion(m: Match, digits: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .pressScale(interaction, 0.97f)
            .clip(RoundedCornerShape(20.dp))
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(m.name, m.photo, m.number, size = 40.dp, picture = if (m.name != null) LocalPictures.current.of(number = m.number) else null)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            if (m.name != null) {
                Text(highlightName(m.name, digits, scheme.primary), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(highlightNumber(m.number, digits, scheme.primary), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1)
            } else {
                Text(highlightNumber(m.number, digits, scheme.primary), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Icon(Icons.Rounded.Call, null, tint = scheme.primary)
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

