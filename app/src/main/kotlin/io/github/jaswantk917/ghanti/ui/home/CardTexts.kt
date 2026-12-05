package io.github.jaswantk917.ghanti.ui.home

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony.Sms
import io.github.jaswantk917.ghanti.signals.DeliveryRules

/** one of your texts with them, for their card; [mine]: you sent it */
data class CardText(val body: String, val at: Long, val mine: Boolean, val number: String)

/** Your last few texts with someone, from the phone's SMS store (Chitthi's), for their card. */
object CardTexts {
    /** theirs only, by the last 10 digits of the number; newest first; the same text read twice shows once */
    fun pick(texts: List<CardText>, keys: Set<String>, limit: Int): List<CardText> =
        texts.filter { DeliveryRules.last10(it.number) in keys }
            .distinctBy { it.at to it.body }
            .sortedByDescending { it.at }
            .take(limit)

    /** nothing without permission to read texts, or if the store can't be read */
    fun load(context: Context, numbers: List<String>): List<CardText> {
        if (context.checkSelfPermission(Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) return emptyList()
        val keys = numbers.map(DeliveryRules::last10).filter { it.isNotEmpty() }.toSet()
        if (keys.isEmpty()) return emptyList()
        val read = runCatching {
            context.contentResolver.query(
                Sms.CONTENT_URI,
                arrayOf(Sms.ADDRESS, Sms.BODY, Sms.DATE, Sms.TYPE),
                keys.joinToString(" OR ") { "${Sms.ADDRESS} LIKE ?" },
                keys.map { "%$it" }.toTypedArray(),
                "${Sms.DATE} DESC LIMIT 12",
            )?.use { c ->
                buildList {
                    while (c.moveToNext()) {
                        add(CardText(c.getString(1).orEmpty(), c.getLong(2), mine = c.getInt(3) != Sms.MESSAGE_TYPE_INBOX, number = c.getString(0).orEmpty()))
                    }
                }
            }.orEmpty()
        }.getOrDefault(emptyList())
        return pick(read, keys, LIMIT)
    }

    const val LIMIT = 3
}
