package io.github.jaswantk917.ghanti.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import io.github.jaswantk917.ghanti.GhantiApp
import io.github.jaswantk917.ghanti.signals.DeliveryRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The pictures picked on contact cards for people with no photo, found by contact or by any of
 * their numbers: Recents, the keypad and Chitthi only know a number (user 12-04: "doesn't show in
 * other places").
 */
class Pictures(private val byContact: Map<Long, String>, private val byNumber: Map<String, String>) {
    fun of(contactId: Long? = null, number: String? = null): String? =
        contactId?.let(byContact::get) ?: number?.let { DeliveryRules.last10(it) }?.takeIf { it.isNotEmpty() }?.let(byNumber::get)

    companion object {
        val None = Pictures(emptyMap(), emptyMap())

        /** each number of the people given a picture, to that picture */
        fun numbers(context: Context, picks: Map<Long, String>): Map<String, String> {
            if (picks.isEmpty() || context.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return emptyMap()
            val ids = picks.keys.joinToString(",")
            return runCatching {
                context.contentResolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    arrayOf(ContactsContract.CommonDataKinds.Phone.CONTACT_ID, ContactsContract.CommonDataKinds.Phone.NUMBER),
                    "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} IN ($ids)", null, null,
                )?.use { c ->
                    buildMap {
                        while (c.moveToNext()) {
                            val key = picks[c.getLong(0)] ?: continue
                            val number = DeliveryRules.last10(c.getString(1) ?: continue)
                            if (number.isNotEmpty()) put(number, key)
                        }
                    }
                }.orEmpty()
            }.getOrDefault(emptyMap())
        }
    }
}

val LocalPictures = compositionLocalOf { Pictures.None }

/** the pictures picked so far, kept up to date as more are picked */
@Composable
fun rememberPictures(): Pictures {
    if (androidx.compose.ui.platform.LocalInspectionMode.current) return Pictures.None
    val context = LocalContext.current
    val picks by GhantiApp.instance.prefs.pictures.collectAsState()
    return produceState(Pictures(picks, emptyMap()), picks) {
        value = Pictures(picks, withContext(Dispatchers.IO) { Pictures.numbers(context, picks) })
    }.value
}
