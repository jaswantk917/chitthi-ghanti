package io.github.jaswantk917.sheet

import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * Saving a number: as a new contact, or added to someone already saved. Contacts' own "new or
 * existing" screen goes straight to a new contact on the Pixel 9 (user, 2026-11-28), so Tring asks.
 */
object SaveNumber {
    fun newContact(number: String): Intent = Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI)
        .putExtra(ContactsContract.Intents.Insert.PHONE, number)
        .putExtra(FINISH_ON_SAVE, true)

    /** [contact] as the contact picker returns it: their edit page opens with the number already added */
    fun addTo(contact: Uri, number: String): Intent = Intent(Intent.ACTION_EDIT)
        .setDataAndType(contact, ContactsContract.Contacts.CONTENT_ITEM_TYPE)
        .putExtra(ContactsContract.Intents.Insert.PHONE, number)
        .putExtra(FINISH_ON_SAVE, true)

    // back to Tring once it's saved, not on to the contact's page
    private const val FINISH_ON_SAVE = "finishActivityOnSaveCompleted"
}

/**
 * Asks how to save [number] while it isn't null. It stays on the screen when closed, so the
 * contact picker's answer still lands here.
 */
@Composable
fun SaveNumberChoice(number: String?, onTap: () -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    var adding by rememberSaveable { mutableStateOf<String?>(null) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickContact()) { contact ->
        val waiting = adding
        adding = null
        if (contact != null && waiting != null) context.startActivity(SaveNumber.addTo(contact, waiting))
    }
    if (number == null) return
    SaveNumberSheet(
        number,
        onNew = { onTap(); onClose(); context.startActivity(SaveNumber.newContact(number)) },
        onExisting = { onTap(); onClose(); adding = number; pick.launch(null) },
        onDismiss = onClose,
    )
}

@Composable
private fun SaveNumberSheet(number: String, onNew: () -> Unit, onExisting: () -> Unit, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 24.dp)) {
            Text("Save number", style = MaterialTheme.typography.headlineMediumEmphasized)
            Spacer(Modifier.height(6.dp))
            Text(number, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Choice(Icons.Rounded.PersonAdd, "New contact", RoundedCornerShape(20.dp, 20.dp, 4.dp, 4.dp), onNew)
                Choice(Icons.Rounded.PersonSearch, "Add to a contact", RoundedCornerShape(4.dp, 4.dp, 20.dp, 20.dp), onExisting)
            }
        }
    }
}

@Composable
private fun Choice(icon: ImageVector, title: String, shape: RoundedCornerShape, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(shape).background(scheme.surfaceContainerHigh).clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = scheme.primary)
        Spacer(Modifier.width(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
}
