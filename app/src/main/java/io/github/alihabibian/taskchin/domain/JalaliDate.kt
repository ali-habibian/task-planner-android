package io.github.alihabibian.taskchin.domain

import java.time.LocalDate

/** A Solar Hijri date used only at the UI boundary. Stored task dates remain Gregorian ISO dates. */
data class JalaliDate(val year: Int, val month: Int, val day: Int) {
    init {
        require(month in 1..12) { "Jalali month must be between 1 and 12" }
        require(day in 1..monthLength(year, month)) { "Invalid Jalali day" }
    }

    fun toGregorian(): LocalDate = jdnToGregorian(jalaliToJdn(year, month, day))

    fun plusMonths(delta: Int): JalaliDate {
        val absoluteMonth = year * 12 + month - 1 + delta
        val targetYear = Math.floorDiv(absoluteMonth, 12)
        val targetMonth = Math.floorMod(absoluteMonth, 12) + 1
        return JalaliDate(targetYear, targetMonth, minOf(day, monthLength(targetYear, targetMonth)))
    }

    override fun toString(): String = "%04d/%02d/%02d".format(year, month, day)

    companion object {
        private val breaks = intArrayOf(
            -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
            1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178,
        )

        fun fromGregorian(date: LocalDate): JalaliDate {
            val jdn = gregorianToJdn(date.year, date.monthValue, date.dayOfMonth)
            val (gy, _, _) = jdnToGregorianParts(jdn)
            var jy = gy - 621
            val cal = jalaliCalendar(jy)
            val firstDay = gregorianToJdn(gy, 3, cal.march)
            var days = jdn - firstDay
            if (days >= 0) {
                if (days <= 185) {
                    val month = 1 + days / 31
                    val day = days % 31 + 1
                    return JalaliDate(jy, month, day)
                }
                days -= 186
            } else {
                jy -= 1
                days += 179
                if (cal.leap == 1) days += 1
            }
            val month = 7 + days / 30
            val day = days % 30 + 1
            return JalaliDate(jy, month, day)
        }

        fun monthLength(year: Int, month: Int): Int = when (month) {
            in 1..6 -> 31
            in 7..11 -> 30
            12 -> if (jalaliCalendar(year).leap == 0) 30 else 29
            else -> throw IllegalArgumentException("Jalali month must be between 1 and 12")
        }

        fun isLeapYear(year: Int): Boolean = jalaliCalendar(year).leap == 0

        private data class JalaliCalendar(val leap: Int, val gy: Int, val march: Int)

        private fun jalaliCalendar(jy: Int): JalaliCalendar {
            require(jy >= breaks.first() && jy < breaks.last()) { "Jalali year is outside the supported range" }
            val gy = jy + 621
            var leapJ = -14
            var jp = breaks.first()
            var jm = 0
            var jump = 0
            for (index in 1 until breaks.size) {
                jm = breaks[index]
                jump = jm - jp
                if (jy < jm) break
                leapJ += div(jump, 33) * 8 + div(mod(jump, 33), 4)
                jp = jm
            }
            var n = jy - jp
            leapJ += div(n, 33) * 8 + div(mod(n, 33) + 3, 4)
            if (mod(jump, 33) == 4 && jump - n == 4) leapJ += 1

            val leapG = div(gy, 4) - div((div(gy, 100) + 1) * 3, 4) - 150
            val march = 20 + leapJ - leapG
            if (jump - n < 6) n = n - jump + div(jump + 4, 33) * 33
            var leap = mod(mod(n + 1, 33) - 1, 4)
            if (leap == -1) leap = 4
            return JalaliCalendar(leap, gy, march)
        }

        private fun jalaliToJdn(jy: Int, jm: Int, jd: Int): Int {
            val cal = jalaliCalendar(jy)
            return gregorianToJdn(cal.gy, 3, cal.march) +
                (jm - 1) * 31 - div(jm, 7) * (jm - 7) + jd - 1
        }

        private fun gregorianToJdn(year: Int, month: Int, day: Int): Int {
            val a = div(14 - month, 12)
            val y = year + 4800 - a
            val m = month + 12 * a - 3
            return day + div(153 * m + 2, 5) + 365 * y + div(y, 4) - div(y, 100) + div(y, 400) - 32045
        }

        private fun jdnToGregorian(jdn: Int): LocalDate {
            val (year, month, day) = jdnToGregorianParts(jdn)
            return LocalDate.of(year, month, day)
        }

        private fun jdnToGregorianParts(jdn: Int): Triple<Int, Int, Int> {
            val a = jdn + 32044
            val b = div(4 * a + 3, 146097)
            val c = a - div(146097 * b, 4)
            val d = div(4 * c + 3, 1461)
            val e = c - div(1461 * d, 4)
            val m = div(5 * e + 2, 153)
            val day = e - div(153 * m + 2, 5) + 1
            val month = m + 3 - 12 * div(m, 10)
            val year = 100 * b + d - 4800 + div(m, 10)
            return Triple(year, month, day)
        }

        private fun div(value: Int, divisor: Int): Int = value / divisor

        private fun mod(value: Int, divisor: Int): Int = value - div(value, divisor) * divisor
    }
}

fun Int.toPersianDigits(): String = toString().map { char ->
    if (char in '0'..'9') ('۰'.code + (char.code - '0'.code)).toChar() else char
}.joinToString("")
