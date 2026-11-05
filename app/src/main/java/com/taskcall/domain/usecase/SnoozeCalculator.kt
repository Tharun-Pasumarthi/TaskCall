package com.taskcall.domain.usecase

import java.time.LocalDateTime

object SnoozeCalculator {

    val SNOOZE_OPTIONS_MINUTES = listOf(5, 10, 15, 30)

    /**
     * Determines whether a task can be snoozed further, based on maxSnoozeCount.
     * If maxSnoozeCount <= 0, snooze is unlimited.
     */
    fun canSnooze(currentSnoozeCount: Int, maxSnoozeCount: Int): Boolean {
        if (maxSnoozeCount <= 0) return true
        return currentSnoozeCount < maxSnoozeCount
    }

    /**
     * Calculates the trigger time for a snooze interval in minutes.
     */
    fun calculateSnoozeTime(fromTime: LocalDateTime, minutes: Int): LocalDateTime {
        val validMinutes = if (minutes in SNOOZE_OPTIONS_MINUTES) minutes else 10
        return fromTime.plusMinutes(validMinutes.toLong())
    }

    /**
     * Validates that requested snooze minutes is one of the supported intervals (defaulting to 10 if invalid).
     */
    fun sanitizeSnoozeMinutes(requestedMinutes: Int): Int {
        return if (requestedMinutes in SNOOZE_OPTIONS_MINUTES) requestedMinutes else 10
    }
}

