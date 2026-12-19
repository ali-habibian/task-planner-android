package io.github.alihabibian.taskchin.domain

import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.min

enum class TaskRecurrence(val storageKey: String) {
    DAILY("daily"),
    WEEKLY("weekly"),
    MONTHLY("monthly");

    companion object {
        fun fromStorage(value: String?): TaskRecurrence? = entries.firstOrNull { it.storageKey == value }
    }
}

object RecurrenceDates {
    const val GREGORIAN = "gregorian"
    const val JALALI = "jalali"

    fun next(
        date: LocalDate,
        recurrence: TaskRecurrence,
        calendar: String,
        anchorDay: Int? = null,
    ): LocalDate = when (recurrence) {
        TaskRecurrence.DAILY -> date.plusDays(1)
        TaskRecurrence.WEEKLY -> date.plusWeeks(1)
        TaskRecurrence.MONTHLY -> if (calendar == JALALI) {
            val current = JalaliDate.fromGregorian(date)
            val nextMonth = JalaliDate(current.year, current.month, 1).plusMonths(1)
            val day = min(anchorDay ?: current.day, JalaliDate.monthLength(nextMonth.year, nextMonth.month))
            JalaliDate(nextMonth.year, nextMonth.month, day).toGregorian()
        } else {
            val nextMonth = YearMonth.from(date).plusMonths(1)
            nextMonth.atDay(min(anchorDay ?: date.dayOfMonth, nextMonth.lengthOfMonth()))
        }
    }
}
