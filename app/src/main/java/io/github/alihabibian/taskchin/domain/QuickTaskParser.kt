package io.github.alihabibian.taskchin.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

data class QuickTaskParseResult(
    val title: String,
    val dueDate: LocalDate?,
    val dueTime: LocalTime?,
    val hasDateToken: Boolean,
    val hasTimeToken: Boolean,
)

/** Small deterministic parser for the date and time phrases shown in the quick-capture UI. */
object QuickTaskParser {
    private const val WORD_START = "(?<![\\p{L}\\p{N}_])"
    private const val WORD_END = "(?![\\p{L}\\p{N}_])"
    private const val FLEX_SPACE = "[\\s\\u200c]+"

    private val englishDatePattern = Regex(
        "$WORD_START(?:(next)\\s+)?(today|tomorrow|monday|mon|tuesday|tue|tues|wednesday|wed|thursday|thu|thur|thurs|friday|fri|saturday|sat|sunday|sun)$WORD_END",
        RegexOption.IGNORE_CASE,
    )
    private val persianDatePattern = Regex(
        "$WORD_START(?:(هفته${FLEX_SPACE}(?:بعد|آینده)${FLEX_SPACE}))?(امروز|فردا|شنبه|یکشنبه|یک${FLEX_SPACE}شنبه|دوشنبه|دو${FLEX_SPACE}شنبه|سه${FLEX_SPACE}شنبه|سه‌شنبه|چهارشنبه|چهار${FLEX_SPACE}شنبه|پنجشنبه|پنج${FLEX_SPACE}شنبه|پنج‌شنبه|جمعه)$WORD_END",
    )
    private val noDatePattern = Regex(
        "$WORD_START(?:no\\s+date|بدون${FLEX_SPACE}تاریخ)$WORD_END",
        RegexOption.IGNORE_CASE,
    )

    private val englishPeriodTimePattern = Regex(
        "$WORD_START(?:at\\s+)?(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)$WORD_END",
        RegexOption.IGNORE_CASE,
    )
    private val englishExplicitTimePattern = Regex(
        "${WORD_START}at\\s+(\\d{1,2})(?::(\\d{2}))?$WORD_END",
        RegexOption.IGNORE_CASE,
    )
    private val persianPeriodTimePattern = Regex(
        "$WORD_START(?:ساعت[\\s\\u200c]*)?(\\d{1,2})(?::(\\d{2}))?[\\s\\u200c]*(صبح|ظهر|عصر|شب)$WORD_END",
    )
    private val persianExplicitTimePattern = Regex(
        "${WORD_START}ساعت[\\s\\u200c]*(\\d{1,2})(?::(\\d{2}))?$WORD_END",
    )

    private data class DateCandidate(
        val start: Int,
        val end: Int,
        val date: LocalDate?,
    )

    private data class TimeCandidate(
        val start: Int,
        val end: Int,
        val time: LocalTime,
    )

    fun parse(input: String, today: LocalDate): QuickTaskParseResult? {
        if (input.isBlank()) return null

        // Digit normalization preserves string length, so matches can safely trim the original text.
        val normalized = normalizeDigits(input)
        val dateCandidates = buildList {
            englishDatePattern.findAll(normalized).forEach { match ->
                val token = match.groupValues[2].lowercase()
                val strictNext = match.groupValues[1].isNotBlank()
                add(DateCandidate(match.range.first, match.range.last + 1, resolveEnglishDate(token, strictNext, today)))
            }
            persianDatePattern.findAll(normalized).forEach { match ->
                val token = match.groupValues[2].replace(Regex("[\\s\\u200c]+"), "")
                val strictNext = match.groupValues[1].isNotBlank()
                add(DateCandidate(match.range.first, match.range.last + 1, resolvePersianDate(token, strictNext, today)))
            }
            noDatePattern.findAll(normalized).forEach { match ->
                add(DateCandidate(match.range.first, match.range.last + 1, null))
            }
        }

        // Conflicting date phrases are left in the title instead of guessing which one was intended.
        val dateCandidate = dateCandidates.singleOrNull()
        if (dateCandidates.size > 1) return null

        val timeCandidates = findTimeCandidates(normalized)
            .sortedByDescending { it.end - it.start }
            .fold(mutableListOf<TimeCandidate>()) { distinct, candidate ->
                if (distinct.none { candidate.start < it.end && it.start < candidate.end }) distinct += candidate
                distinct
            }
        val timeCandidate = timeCandidates.singleOrNull()

        if (dateCandidate == null && timeCandidate == null) return null

        val title = buildString {
            append(input)
            listOfNotNull(dateCandidate?.let { it.start to it.end }, timeCandidate?.let { it.start to it.end })
                .sortedByDescending { it.first }
                .forEach { (start, end) -> delete(start, end) }
        }.replace(Regex("\\s+"), " ").trim { char ->
            char.isWhitespace() || char in charArrayOf(',', '،', '.', '؛', ':', '-', '–', '|')
        }

        return QuickTaskParseResult(
            title = title,
            dueDate = dateCandidate?.date,
            dueTime = timeCandidate?.time,
            hasDateToken = dateCandidate != null,
            hasTimeToken = timeCandidate != null,
        )
    }

    private fun findTimeCandidates(text: String): List<TimeCandidate> = buildList {
        englishPeriodTimePattern.findAll(text).forEach { match ->
            parseEnglishTime(match.groupValues[1], match.groupValues[2], match.groupValues[3])?.let { time ->
                add(TimeCandidate(match.range.first, match.range.last + 1, time))
            }
        }
        englishExplicitTimePattern.findAll(text).forEach { match ->
            parse24HourTime(match.groupValues[1], match.groupValues[2])?.let { time ->
                add(TimeCandidate(match.range.first, match.range.last + 1, time))
            }
        }
        persianPeriodTimePattern.findAll(text).forEach { match ->
            parsePersianTime(match.groupValues[1], match.groupValues[2], match.groupValues[3])?.let { time ->
                add(TimeCandidate(match.range.first, match.range.last + 1, time))
            }
        }
        persianExplicitTimePattern.findAll(text).forEach { match ->
            parse24HourTime(match.groupValues[1], match.groupValues[2])?.let { time ->
                add(TimeCandidate(match.range.first, match.range.last + 1, time))
            }
        }
    }

    private fun resolveEnglishDate(token: String, strictNext: Boolean, today: LocalDate): LocalDate? = when (token) {
        "today" -> today
        "tomorrow" -> today.plusDays(1)
        else -> englishWeekday(token)?.let { weekdayDate(it, strictNext, today) }
    }

    private fun resolvePersianDate(token: String, strictNext: Boolean, today: LocalDate): LocalDate? = when (token) {
        "امروز" -> today
        "فردا" -> today.plusDays(1)
        "شنبه" -> weekdayDate(DayOfWeek.SATURDAY, strictNext, today)
        "یکشنبه" -> weekdayDate(DayOfWeek.SUNDAY, strictNext, today)
        "دوشنبه" -> weekdayDate(DayOfWeek.MONDAY, strictNext, today)
        "سهشنبه" -> weekdayDate(DayOfWeek.TUESDAY, strictNext, today)
        "چهارشنبه" -> weekdayDate(DayOfWeek.WEDNESDAY, strictNext, today)
        "پنجشنبه" -> weekdayDate(DayOfWeek.THURSDAY, strictNext, today)
        "جمعه" -> weekdayDate(DayOfWeek.FRIDAY, strictNext, today)
        else -> null
    }

    private fun englishWeekday(token: String): DayOfWeek? = when (token) {
        "monday", "mon" -> DayOfWeek.MONDAY
        "tuesday", "tue", "tues" -> DayOfWeek.TUESDAY
        "wednesday", "wed" -> DayOfWeek.WEDNESDAY
        "thursday", "thu", "thur", "thurs" -> DayOfWeek.THURSDAY
        "friday", "fri" -> DayOfWeek.FRIDAY
        "saturday", "sat" -> DayOfWeek.SATURDAY
        "sunday", "sun" -> DayOfWeek.SUNDAY
        else -> null
    }

    private fun weekdayDate(weekday: DayOfWeek, strictNext: Boolean, today: LocalDate): LocalDate {
        var daysUntil = (weekday.value - today.dayOfWeek.value + 7) % 7
        if (strictNext && daysUntil == 0) daysUntil = 7
        return today.plus(daysUntil.toLong(), ChronoUnit.DAYS)
    }

    private fun parseEnglishTime(hourText: String, minuteText: String, periodText: String): LocalTime? {
        val hour = hourText.toIntOrNull() ?: return null
        val minute = minuteText.ifBlank { "0" }.toIntOrNull() ?: return null
        if (hour !in 1..12 || minute !in 0..59) return null
        val normalizedHour = when {
            periodText.equals("am", ignoreCase = true) -> hour % 12
            else -> hour % 12 + 12
        }
        return LocalTime.of(normalizedHour, minute)
    }

    private fun parsePersianTime(hourText: String, minuteText: String, period: String): LocalTime? {
        val hour = hourText.toIntOrNull() ?: return null
        val minute = minuteText.ifBlank { "0" }.toIntOrNull() ?: return null
        if (hour !in 1..12 || minute !in 0..59) return null
        val normalizedHour = when (period) {
            "صبح" -> hour % 12
            "ظهر" -> if (hour == 12) 12 else hour + 12
            "عصر" -> if (hour == 12) 12 else hour + 12
            "شب" -> if (hour == 12) 0 else hour + 12
            else -> return null
        }
        return LocalTime.of(normalizedHour, minute)
    }

    private fun parse24HourTime(hourText: String, minuteText: String): LocalTime? {
        val hour = hourText.toIntOrNull() ?: return null
        val minute = minuteText.ifBlank { "0" }.toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return LocalTime.of(hour, minute)
    }

    private fun normalizeDigits(value: String): String = value.map { char ->
        when (char) {
            in '۰'..'۹' -> ('0'.code + char.code - '۰'.code).toChar()
            in '٠'..'٩' -> ('0'.code + char.code - '٠'.code).toChar()
            else -> char
        }
    }.joinToString("")
}
