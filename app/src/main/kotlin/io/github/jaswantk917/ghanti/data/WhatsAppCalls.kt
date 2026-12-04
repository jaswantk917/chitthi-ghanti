package io.github.jaswantk917.ghanti.data

import android.content.Context
import io.github.jaswantk917.ghanti.signals.DeliveryRules

/**
 * The WhatsApp calls Tring started. WhatsApp keeps its own calls to itself and they never reach the
 * phone's call log, so without these, someone you now call on WhatsApp would slowly drop out of the
 * faces above Recents, and their card's history would stop.
 */
object WhatsAppCalls {
    private const val KEEP_DAYS = 90L
    private const val DAY_MS = 24 * 60 * 60_000L

    private fun prefs(context: Context) = context.getSharedPreferences("ghanti_whatsapp_calls", Context.MODE_PRIVATE)

    fun record(context: Context, number: String, at: Long = System.currentTimeMillis()) {
        val key = DeliveryRules.last10(number).takeIf { it.isNotEmpty() } ?: return
        val kept = prefs(context).getStringSet("calls", null).orEmpty().filter { fresh(it, at) }.toSet()
        prefs(context).edit().putStringSet("calls", kept + "$key:$at").apply()
    }

    /** as calls you made, each marked as WhatsApp's */
    fun all(context: Context, now: Long = System.currentTimeMillis()): List<CallEntry> =
        prefs(context).getStringSet("calls", null).orEmpty().filter { fresh(it, now) }.mapNotNull(::entry).sortedByDescending { it.date }

    internal fun entry(saved: String): CallEntry? {
        val number = saved.substringBefore(':')
        val at = saved.substringAfter(':').toLongOrNull() ?: return null
        return CallEntry(-at, number, null, Kind.Outgoing, at, 0, false, whatsApp = true)
    }

    private fun fresh(saved: String, now: Long) = saved.substringAfter(':').toLongOrNull()?.let { now - it <= KEEP_DAYS * DAY_MS } == true
}
