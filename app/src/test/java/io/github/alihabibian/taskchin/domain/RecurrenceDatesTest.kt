package io.github.alihabibian.taskchin.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class RecurrenceDatesTest {
    @Test
    fun advancesDailyAndWeeklyDates() {
        val date = LocalDate.of(2026, 12, 19)
        assertEquals(date.plusDays(1), RecurrenceDates.next(date, TaskRecurrence.DAILY, RecurrenceDates.GREGORIAN))
        assertEquals(date.plusWeeks(1), RecurrenceDates.next(date, TaskRecurrence.WEEKLY, RecurrenceDates.GREGORIAN))
    }

    @Test
    fun monthlyGregorianRecurrenceClampsAtMonthEnd() {
        assertEquals(
            LocalDate.of(2025, 2, 28),
            RecurrenceDates.next(LocalDate.of(2025, 1, 31), TaskRecurrence.MONTHLY, RecurrenceDates.GREGORIAN),
        )
    }

    @Test
    fun monthlyGregorianRecurrenceKeepsTheOriginalDayAfterClamping() {
        val february = RecurrenceDates.next(
            LocalDate.of(2025, 1, 31),
            TaskRecurrence.MONTHLY,
            RecurrenceDates.GREGORIAN,
            anchorDay = 31,
        )
        val march = RecurrenceDates.next(february, TaskRecurrence.MONTHLY, RecurrenceDates.GREGORIAN, anchorDay = 31)

        assertEquals(LocalDate.of(2025, 2, 28), february)
        assertEquals(LocalDate.of(2025, 3, 31), march)
    }

    @Test
    fun monthlyJalaliRecurrenceUsesJalaliMonths() {
        val date = JalaliDate(1404, 6, 31).toGregorian()
        val next = RecurrenceDates.next(date, TaskRecurrence.MONTHLY, RecurrenceDates.JALALI)

        assertEquals(JalaliDate(1404, 7, 30), JalaliDate.fromGregorian(next))
    }

    @Test
    fun monthlyJalaliRecurrenceKeepsTheOriginalDayAfterClamping() {
        var date = JalaliDate(1404, 6, 31).toGregorian()
        repeat(7) {
            date = RecurrenceDates.next(date, TaskRecurrence.MONTHLY, RecurrenceDates.JALALI, anchorDay = 31)
        }

        assertEquals(JalaliDate(1405, 1, 31), JalaliDate.fromGregorian(date))
    }
}
