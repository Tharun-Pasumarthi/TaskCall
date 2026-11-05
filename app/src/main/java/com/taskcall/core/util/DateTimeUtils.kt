package com.taskcall.core.util

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

object DateTimeUtils {

    private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.getDefault())
    private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    private val dayOfWeekFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())

    fun formatTime(time: LocalTime): String = time.format(timeFormatter)

    fun formatDate(date: LocalDate): String = date.format(dateFormatter)

    fun formatDayOfWeek(date: LocalDate): String = date.format(dayOfWeekFormatter)

    fun formatRelativeDate(date: LocalDate): String {
        val today = LocalDate.now()
        return when {
            date.isEqual(today) -> "Today"
            date.isEqual(today.plusDays(1)) -> "Tomorrow"
            date.isEqual(today.minusDays(1)) -> "Yesterday"
            else -> formatDayOfWeek(date)
        }
    }

    fun formatTimeRemaining(scheduledDateTime: LocalDateTime): String {
        val now = LocalDateTime.now()
        val duration = Duration.between(now, scheduledDateTime)
        val isPast = duration.isNegative
        val absDuration = duration.abs()

        val minutes = absDuration.toMinutes()
        val hours = absDuration.toHours()
        val days = absDuration.toDays()

        val timeString = when {
            days > 0 -> "$days ${if (days == 1L) "day" else "days"}"
            hours > 0 -> "$hours ${if (hours == 1L) "hr" else "hrs"}"
            minutes > 0 -> "$minutes min"
            else -> "Just now"
        }

        return if (isPast) "$timeString ago" else "in $timeString"
    }

    fun getStartOfWeek(date: LocalDate): LocalDate {
        var d = date
        while (d.dayOfWeek.value != 1) { // 1 = Monday
            d = d.minusDays(1)
        }
        return d
    }
}

