package io.github.jaswantk917.ghanti.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Event
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.Data
import android.provider.ContactsContract.PhoneLookup
import android.util.Log
import io.github.jaswantk917.ghanti.signals.DeliveryRules
import java.time.MonthDay

/** [photo]: the small one for faces in lists; [fullPhoto]: the contact's own picture at full size, for the call screen */
/** [picture]: what Tring shows when they have no photo, picked on their card (see Picks) */
data class Person(val name: String, val photo: Uri? = null, val fullPhoto: Uri? = null, val contactId: Long? = null, val birthday: MonthDay? = null, val picture: String? = null)

data class PhoneNumber(val number: String, val label: String)

data class Contact(val id: Long, val name: String, val photo: Uri?, val starred: Boolean, val numbers: List<PhoneNumber>, val birthday: MonthDay? = null) {
    /** what a tap calls without asking: the only number, or the one you said to always use, if it still exists */
    fun usualNumber(remembered: String?): PhoneNumber? =
        remembered?.let { r -> numbers.firstOrNull { DeliveryRules.last10(it.number) == DeliveryRules.last10(r) } } ?: numbers.singleOrNull()
}

object Contacts {
    private const val TAG = "Contacts"

    fun lookup(context: Context, number: String): Person? {
        if (number.isBlank()) return null
        return try {
            context.contentResolver.query(
                Uri.withAppendedPath(PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number)),
                arrayOf(PhoneLookup.DISPLAY_NAME, PhoneLookup.PHOTO_THUMBNAIL_URI, PhoneLookup.PHOTO_URI, PhoneLookup._ID), null, null, null,
            )?.use { c ->
                if (!c.moveToFirst()) return@use null
                val id = c.getLong(3)
                Person(c.getString(0), c.getString(1)?.let(Uri::parse), c.getString(2)?.let(Uri::parse), id, birthdays(context, id)[id])
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "no contacts access", e)
            null
        }
    }

    /** each contact's birthday, from Contacts' own events; [only] narrows it to one contact */
    fun birthdays(context: Context, only: Long? = null): Map<Long, MonthDay> = try {
        context.contentResolver.query(
            Data.CONTENT_URI,
            arrayOf(Data.CONTACT_ID, Event.START_DATE),
            "${Data.MIMETYPE} = ? AND ${Event.TYPE} = ?" + if (only != null) " AND ${Data.CONTACT_ID} = ?" else "",
            arrayOf(Event.CONTENT_ITEM_TYPE, Event.TYPE_BIRTHDAY.toString()) + listOfNotNull(only?.toString()),
            null,
        )?.use { c ->
            buildMap { while (c.moveToNext()) Birthdays.parse(c.getString(1))?.let { put(c.getLong(0), it) } }
        }.orEmpty()
    } catch (e: SecurityException) {
        emptyMap()
    }

    fun all(context: Context): List<Contact> = try {
        context.contentResolver.query(
            Phone.CONTENT_URI,
            arrayOf(Phone.CONTACT_ID, Phone.DISPLAY_NAME_PRIMARY, Phone.NUMBER, Phone.TYPE, Phone.LABEL, Phone.PHOTO_THUMBNAIL_URI, Phone.STARRED),
            null, null, "${Phone.DISPLAY_NAME_PRIMARY} COLLATE LOCALIZED ASC",
        )?.use { c ->
            val byId = LinkedHashMap<Long, Contact>()
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val number = c.getString(2) ?: continue
                val label = Phone.getTypeLabel(context.resources, c.getInt(3), c.getString(4)).toString()
                val existing = byId[id]
                if (existing == null) {
                    byId[id] = Contact(id, c.getString(1) ?: number, c.getString(5)?.let(Uri::parse), c.getInt(6) == 1, listOf(PhoneNumber(number, label)))
                } else if (existing.numbers.none { DeliveryRules.last10(it.number) == DeliveryRules.last10(number) }) {
                    byId[id] = existing.copy(numbers = existing.numbers + PhoneNumber(number, label))
                }
            }
            val born = birthdays(context)
            byId.values.map { c -> born[c.id]?.let { c.copy(birthday = it) } ?: c }
        }.orEmpty()
    } catch (e: SecurityException) {
        Log.w(TAG, "no contacts access", e)
        emptyList()
    }

    /** updates the contact's STARRED flag in Android Contacts; returns true if the provider updated the row */
    fun setStarred(context: Context, contactId: Long, starred: Boolean): Boolean = try {
        val values = ContentValues(1).apply {
            put(ContactsContract.Contacts.STARRED, if (starred) 1 else 0)
        }
        val uri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId)
        context.contentResolver.update(uri, values, null, null) > 0
    } catch (e: SecurityException) {
        Log.w(TAG, "no write contacts access", e)
        false
    } catch (e: Exception) {
        Log.w(TAG, "couldn't update starred for $contactId", e)
        false
    }
}
