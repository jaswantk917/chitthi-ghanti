package io.github.jaswantk917.ghanti.data

import java.time.LocalDate
import java.time.MonthDay

object Birthdays {
    private val FULL = Regex("""^(\d{4})-?(\d{2})-?(\d{2})""")
    private val NO_YEAR = Regex("""^--(\d{2})-?(\d{2})""")

    /**
     * A birthday as Contacts saves it: "1990-05-12", "--05-12" when the year was left out, sometimes
     * "19900512" or with a time after it. Null for anything else.
     */
    fun parse(saved: String?): MonthDay? {
        val s = saved?.trim() ?: return null
        val (month, day) = NO_YEAR.find(s)?.destructured?.let { (m, d) -> m to d }
            ?: FULL.find(s)?.destructured?.let { (_, m, d) -> m to d }
            ?: return null
        return runCatching { MonthDay.of(month.toInt(), day.toInt()) }.getOrNull()
    }

    /** 29 February is kept on 28 February in a year without one */
    fun isToday(birthday: MonthDay?, today: LocalDate): Boolean {
        if (birthday == null) return false
        if (birthday == MonthDay.of(2, 29) && !today.isLeapYear) return today.monthValue == 2 && today.dayOfMonth == 28
        return MonthDay.from(today) == birthday
    }
}
