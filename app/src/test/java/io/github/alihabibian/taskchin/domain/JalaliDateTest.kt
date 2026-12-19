package io.github.alihabibian.taskchin.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class JalaliDateTest {
    @Test
    fun convertsNowruzBoundaries() {
        assertEquals(JalaliDate(1403, 1, 1), JalaliDate.fromGregorian(LocalDate.of(2024, 3, 20)))
        assertEquals(JalaliDate(1404, 1, 1), JalaliDate.fromGregorian(LocalDate.of(2025, 3, 21)))
        assertEquals(LocalDate.of(2024, 3, 20), JalaliDate(1403, 1, 1).toGregorian())
    }

    @Test
    fun convertsLeapDayAtEndOfJalaliYear() {
        assertEquals(JalaliDate(1403, 12, 30), JalaliDate.fromGregorian(LocalDate.of(2025, 3, 20)))
        assertEquals(LocalDate.of(2025, 3, 20), JalaliDate(1403, 12, 30).toGregorian())
    }

    @Test
    fun advancesMonthAndClampsDay() {
        assertEquals(JalaliDate(1404, 7, 30), JalaliDate(1404, 6, 31).plusMonths(1))
        assertEquals(JalaliDate(1404, 1, 30), JalaliDate(1403, 12, 30).plusMonths(1))
    }

    @Test
    fun formatsPersianDigits() {
        assertEquals("۱۴۰۴", 1404.toPersianDigits())
    }
}
