package io.github.jaswantk917.ghanti.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import io.github.jaswantk917.ghanti.GhantiApp
import io.github.jaswantk917.ghanti.data.Home
import io.github.jaswantk917.ghanti.data.HomeState
import io.github.jaswantk917.ghanti.data.RecordChoice
import io.github.jaswantk917.ghanti.incall.Recorder
import io.github.jaswantk917.ghanti.ui.theme.GhantiTheme
import io.github.jaswantk917.ghanti.ui.util.LocalBlur

/**
 * Ghanti's card for a saved person, shown anywhere else (Chitthi): it reads the person, their calls and Tring's
 * switches for them itself, the way Ghanti's home does, and opens once they're read. Someone no longer in
 * Contacts gets Contacts' own page instead.
 */
@Composable
fun CardHost(contactId: Long, actions: ContactCardActions, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val home = remember { Home(context.applicationContext, scope) }
    DisposableEffect(home) {
        home.start()
        onDispose { home.stop() }
    }
    val state by home.state.collectAsState()
    CardFromState(contactId, state, actions, onDismiss)
}

/** the card for [contactId] once [state] has read them; split from [CardHost] so it can be shown with made-up people */
@Composable
fun CardFromState(contactId: Long, state: HomeState, actions: ContactCardActions, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val prefs = GhantiApp.instance.prefs
    val settings by prefs.settings.collectAsState()
    val usual by prefs.usual.collectAsState()
    val whatsAppNumbers by prefs.whatsAppNumbers.collectAsState()
    val rules by prefs.recordRules.collectAsState()
    val ignoreRules by prefs.ignoreRules.collectAsState()
    val hiddenFaces by prefs.hiddenFaces.collectAsState()
    val pictures by prefs.pictures.collectAsState()
    val hasRecorder = remember { Recorder.installed(context) }
    if (!state.loaded) {
        GhantiTheme(settings.palette, settings.amoled, settings.darkMode, settings.font) { CardLoadingOverlay(onDismiss = onDismiss) }
        return
    }
    val contact = state.contacts.firstOrNull { it.id == contactId }
    if (contact == null) {
        LaunchedEffect(contactId) { actions.openInContacts(contactId) }
        return
    }
    GhantiTheme(settings.palette, settings.amoled, settings.darkMode, settings.font) {
        CompositionLocalProvider(LocalBlur provides settings.blur) {
            ContactCard(
                contact, usual[contact.id], state.recents, whatsAppNumbers,
                record = RecordChoice(rules, settings.autoRecord).takeIf { hasRecorder },
                hiddenFaces = hiddenFaces,
                actions = actions,
                onDismiss = onDismiss,
                picture = pictures[contact.id],
                elsewhere = state.whatsAppCalls,
                ignoreRules = ignoreRules,
            )
        }
    }
}
