package io.github.jaswantk917.ghanti

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentUris
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import io.github.jaswantk917.ghanti.data.Contacts
import io.github.jaswantk917.ghanti.data.IgnoreRule
import io.github.jaswantk917.ghanti.data.Recents
import io.github.jaswantk917.ghanti.data.RecordRule
import io.github.jaswantk917.ghanti.data.WhatsApp
import io.github.jaswantk917.ghanti.ui.home.ContactCardActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * What a contact card does when it's shown away from Ghanti's own screen (in Chitthi): the same as there, with
 * [onLeave] closing the card whenever a tap takes you somewhere else.
 */
open class CardActions(
    private val activity: ComponentActivity,
    private val onLeave: () -> Unit,
    private val onNeedWriteContacts: ((Long, Boolean) -> Unit)? = null,
) : ContactCardActions {
    private val prefs get() = GhantiApp.instance.prefs

    override fun phoneCall(number: String) {
        val tel = Uri.fromParts("tel", number, null)
        val placed = activity.checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED &&
            runCatching { activity.getSystemService(TelecomManager::class.java).placeCall(tel, Bundle()) }.isSuccess
        // without the permission, the phone app's keypad with the number on it, one tap from calling
        if (!placed) activity.startActivity(Intent(Intent.ACTION_DIAL, tel))
    }

    override fun message(number: String) {
        onLeave()
        activity.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$number")))
    }

    override fun copy(number: String) {
        activity.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("number", number))
        // 13+ shows its own copied chip
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) Toast.makeText(activity, "Copied", Toast.LENGTH_SHORT).show()
    }

    override fun whatsApp(row: WhatsApp.Row) {
        if (!WhatsApp.open(activity, row)) Toast.makeText(activity, "WhatsApp couldn't open it", Toast.LENGTH_SHORT).show()
    }

    override fun openInContacts(id: Long) {
        onLeave()
        activity.startActivity(Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, id)))
    }

    override fun setCallOnWhatsApp(numbers: List<String>, on: Boolean) = prefs.setCallOnWhatsApp(numbers, on)
    override fun setRecordRule(numbers: List<String>, rule: RecordRule?) = prefs.setRecordRule(numbers, rule)
    override fun setIgnoreRule(numbers: List<String>, rule: IgnoreRule?) = prefs.setIgnoreRule(numbers, rule)
    override fun hideFace(number: String, hidden: Boolean) = prefs.setFaceHidden(number, hidden)
    override fun setPicture(contactId: Long, key: String?) = prefs.setPicture(contactId, key)
    override fun setStarred(contactId: Long, starred: Boolean) {
        if (activity.checkSelfPermission(Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
            activity.lifecycleScope.launch {
                val ok = withContext(Dispatchers.IO) { Contacts.setStarred(activity, contactId, starred) }
                if (!ok) Toast.makeText(activity, "Couldn't update favourites", Toast.LENGTH_SHORT).show()
            }
        } else {
            onNeedWriteContacts?.invoke(contactId, starred)
                ?: Toast.makeText(activity, "Allow contacts access to edit favourites", Toast.LENGTH_SHORT).show()
        }
    }
    override fun deleteCall(callId: Long) {
        if (activity.checkSelfPermission(Manifest.permission.WRITE_CALL_LOG) == PackageManager.PERMISSION_GRANTED) {
            activity.lifecycleScope.launch(Dispatchers.IO) { runCatching { Recents.delete(activity, listOf(callId)) } }
        }
    }
}
