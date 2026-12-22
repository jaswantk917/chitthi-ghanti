package io.github.jaswantk917.ghanti.data

import io.github.jaswantk917.ghanti.signals.DeliveryRules
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

/**
 * Per-person rule to silence incoming calls from someone you know, without blocking them:
 * either always, or on a recurring day/time schedule (including overnight windows).
 */
sealed interface IgnoreRule {
    data object Always : IgnoreRule

    /**
     * Silence calls on [days] (non-empty). When [allDay] is true, the entire day is silenced.
     * When [allDay] is false, [startMin] and [endMin] are minutes from midnight (0..1439).
     * Overnight windows ([startMin] > [endMin], e.g. 22:00 -> 08:00) start on each day in [days]
     * at [startMin] and continue until [endMin] the next morning.
     */
    data class Schedule(
        val days: Set<DayOfWeek>,
        val allDay: Boolean = false,
        val startMin: Int = 22 * 60,
        val endMin: Int = 8 * 60,
    ) : IgnoreRule {
        init {
            require(days.isNotEmpty()) { "Schedule needs at least one day" }
        }
    }

    fun isActive(now: Long, zone: ZoneId = ZoneId.systemDefault()): Boolean = when (this) {
        Always -> true
        is Schedule -> {
            val zdt = Instant.ofEpochMilli(now).atZone(zone)
            val today = zdt.dayOfWeek
            if (allDay || startMin == endMin) {
                today in days
            } else {
                val nowMin = zdt.hour * 60 + zdt.minute
                if (startMin < endMin) {
                    today in days && nowMin in startMin until endMin
                } else {
                    (today in days && nowMin >= startMin) || (today.minus(1) in days && nowMin < endMin)
                }
            }
        }
    }
}

/** Ready-made one-tap schedules for the most common ways people quiet a contact. */
data class IgnorePreset(val label: String, val schedule: IgnoreRule.Schedule)

object IgnoreRules {
    val EVERY_DAY: Set<DayOfWeek> = DayOfWeek.entries.toSet()
    val WEEKDAYS: Set<DayOfWeek> = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
    val WEEKENDS: Set<DayOfWeek> = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

    val presets: List<IgnorePreset> = listOf(
        IgnorePreset("At night", IgnoreRule.Schedule(EVERY_DAY, allDay = false, startMin = 22 * 60, endMin = 8 * 60)),
        IgnorePreset("Work hours", IgnoreRule.Schedule(WEEKDAYS, allDay = false, startMin = 9 * 60, endMin = 18 * 60)),
        IgnorePreset("After work", IgnoreRule.Schedule(WEEKDAYS, allDay = false, startMin = 18 * 60, endMin = 9 * 60)),
        IgnorePreset("Weekends", IgnoreRule.Schedule(WEEKENDS, allDay = true)),
    )

    fun ruleFor(rules: Map<String, IgnoreRule>, numbers: List<String>): IgnoreRule? =
        numbers.firstNotNullOfOrNull { rules[DeliveryRules.last10(it)] }

    fun isIgnored(rules: Map<String, IgnoreRule>, number: String, now: Long, zone: ZoneId = ZoneId.systemDefault()): Boolean {
        if (number.isBlank()) return false
        val rule = rules[DeliveryRules.last10(number)] ?: return false
        return rule.isActive(now, zone)
    }

    fun encode(rule: IgnoreRule): String = when (rule) {
        IgnoreRule.Always -> "ALWAYS"
        is IgnoreRule.Schedule -> {
            val d = rule.days.map { it.value }.sorted().joinToString(",")
            "SCHED|$d|${if (rule.allDay) 1 else 0}|${rule.startMin}|${rule.endMin}"
        }
    }

    fun decode(raw: String?): IgnoreRule? {
        if (raw.isNullOrBlank()) return null
        if (raw == "ALWAYS") return IgnoreRule.Always
        val parts = raw.split('|')
        if (parts.size != 5 || parts[0] != "SCHED") return null
        val days = parts[1].split(',').mapNotNull { it.toIntOrNull()?.takeIf { v -> v in 1..7 }?.let(DayOfWeek::of) }.toSet()
        if (days.isEmpty()) return null
        val allDay = parts[2] == "1"
        val start = parts[3].toIntOrNull()?.coerceIn(0, 1439) ?: return null
        val end = parts[4].toIntOrNull()?.coerceIn(0, 1439) ?: return null
        return IgnoreRule.Schedule(days, allDay, start, end)
    }

    /** Plain-English summary shown on the contact card, matching Ghanti's calm wording. */
    fun summary(rule: IgnoreRule?): String = when (rule) {
        null -> "Their calls ring as usual"
        IgnoreRule.Always -> "Always rings without a sound"
        is IgnoreRule.Schedule -> {
            val daysText = formatDays(rule.days)
            if (rule.allDay || rule.startMin == rule.endMin) {
                "$daysText · all day"
            } else {
                "$daysText · ${formatMin(rule.startMin)} – ${formatMin(rule.endMin)}"
            }
        }
    }

    /** Short badge label shown under the contact's name when they are actively ignored right now. */
    fun activeBadge(rule: IgnoreRule): String = when (rule) {
        IgnoreRule.Always -> "Calls ignored"
        is IgnoreRule.Schedule -> if (rule.allDay || rule.startMin == rule.endMin) {
            "Ignored today"
        } else {
            "Ignored until ${formatMin(rule.endMin)}"
        }
    }

    fun formatDays(days: Set<DayOfWeek>): String = when (days) {
        EVERY_DAY -> "Every day"
        WEEKDAYS -> "Weekdays"
        WEEKENDS -> "Weekends"
        else -> days.sortedBy { it.value }.joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.ENGLISH) }
    }

    fun formatMin(minutes: Int): String {
        val m = minutes.coerceIn(0, 1439)
        val h24 = m / 60
        val min = m % 60
        val amPm = if (h24 < 12) "am" else "pm"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return if (min == 0) "$h12 $amPm" else "$h12:%02d $amPm".format(Locale.ENGLISH, min)
    }
}
