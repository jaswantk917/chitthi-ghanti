package io.github.jaswantk917.ghanti.data

import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract.Data
import android.provider.ContactsContract.PhoneLookup
import io.github.jaswantk917.ghanti.signals.DeliveryRules

/**
 * WhatsApp for a contact, the way the Contacts app reaches it: WhatsApp adds a "Message" and a
 * "Voice call" row to each contact of yours who is on it, and opening one of those rows goes
 * straight to the chat or starts the call. Not an official WhatsApp feature: when the rows are
 * missing (they're not on WhatsApp, or it doesn't sync contacts) there's simply no WhatsApp here.
 */
object WhatsApp {
    const val CHAT = "vnd.android.cursor.item/vnd.com.whatsapp.profile"
    const val VOICE = "vnd.android.cursor.item/vnd.com.whatsapp.voip.call"

    /** one of WhatsApp's rows: [jid] is like "919876543210@s.whatsapp.net" */
    data class Row(val id: Long, val mimeType: String, val jid: String)

    /** WhatsApp's way to reach [contactId]: their chat and their call, for [number] if they have several */
    class Reach(val chat: Row?, val voice: Row?)

    fun forContact(context: Context, contactId: Long, number: String? = null): Reach? {
        val rows = try {
            context.contentResolver.query(
                Data.CONTENT_URI,
                arrayOf(Data._ID, Data.MIMETYPE, Data.DATA1),
                "${Data.CONTACT_ID} = ? AND ${Data.MIMETYPE} IN (?, ?)",
                arrayOf(contactId.toString(), CHAT, VOICE),
                null,
            )?.use { c -> buildList { while (c.moveToNext()) add(Row(c.getLong(0), c.getString(1), c.getString(2).orEmpty())) } }.orEmpty()
        } catch (e: SecurityException) {
            emptyList()
        }
        return pick(rows, number)
    }

    fun forNumber(context: Context, number: String): Reach? {
        if (number.isBlank()) return null
        val id = try {
            context.contentResolver.query(
                Uri.withAppendedPath(PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number)), arrayOf(PhoneLookup._ID), null, null, null,
            )?.use { c -> if (c.moveToFirst()) c.getLong(0) else null }
        } catch (e: SecurityException) {
            null
        } ?: return null
        return forContact(context, id, number)
    }

    /** the rows for [number] when they match it, else the contact's first; null with none at all */
    fun pick(rows: List<Row>, number: String?): Reach? {
        if (rows.isEmpty()) return null
        val want = number?.let(DeliveryRules::last10)?.takeIf { it.length == 10 }
        val theirs = want?.let { w -> rows.filter { DeliveryRules.last10(it.jid.substringBefore('@')) == w } }?.takeIf { it.isNotEmpty() } ?: rows
        return Reach(theirs.firstOrNull { it.mimeType == CHAT }, theirs.firstOrNull { it.mimeType == VOICE })
            .takeIf { it.chat != null || it.voice != null }
    }

    /**
     * Whether a quick-tap call to [number] should try WhatsApp voice first.
     * Always returns false for USSD/MMI codes and short/emergency numbers (< 7 digits).
     */
    fun shouldPreferCall(number: String, whatsAppMode: Boolean, whatsAppNumbers: Set<String>): Boolean {
        val trimmed = number.trim()
        if (trimmed.isEmpty() || trimmed.startsWith("*") || trimmed.startsWith("#")) return false
        val digits = trimmed.filter(Char::isDigit)
        if (digits.length < 7) return false
        return whatsAppMode || DeliveryRules.last10(trimmed) in whatsAppNumbers
    }

    /** Formats [number] as international digits for wa.me links (assumes India +91 for bare 10-digit numbers). */
    fun waDigits(number: String, defaultCountryCode: String = "91"): String {
        val trimmed = number.trim()
        val hasPlus = trimmed.startsWith("+")
        val digits = trimmed.filter(Char::isDigit)
        if (digits.isEmpty()) return ""
        return when {
            hasPlus -> digits
            digits.length == 11 && digits.startsWith("0") -> defaultCountryCode + digits.drop(1)
            digits.length == 10 -> defaultCountryCode + digits
            else -> digits
        }
    }

    /** Opens a WhatsApp chat for [number] via synced contact row when present, falling back to a wa.me deep link. */
    fun openChat(context: Context, number: String): Boolean {
        forNumber(context, number)?.chat?.let { if (open(context, it)) return true }
        val digits = waDigits(number)
        if (digits.length < 7) return false
        return try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            true
        } catch (e: ActivityNotFoundException) {
            false
        }
    }

    /** false when WhatsApp couldn't open it (gone since, or the row went stale) */
    fun open(context: Context, row: Row?): Boolean {
        row ?: return false
        return try {
            if (row.mimeType == VOICE) WhatsAppCalls.record(context, row.jid.substringBefore('@'))
            context.startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(ContentUris.withAppendedId(Data.CONTENT_URI, row.id), row.mimeType)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            true
        } catch (e: ActivityNotFoundException) {
            false
        } catch (e: SecurityException) {
            false
        }
    }
}
