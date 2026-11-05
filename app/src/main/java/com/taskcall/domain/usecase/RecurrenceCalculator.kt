package com.taskcall.domain.usecase

import com.taskcall.core.model.RecurrenceType
import com.taskcall.core.model.Task
import java.time.DayOfWeek
import java.time.LocalDate

object RecurrenceCalculator {

    /**
     * Calculates the next occurrence date for a recurring task based on its current scheduled date.
     * Returns null if the task does not repeat or if no future valid date can be determined.
     */
    fun calculateNextDate(
        currentDate: LocalDate,
        recurrenceType: RecurrenceType,
        customDays: List<Int> = emptyList()
    ): LocalDate? {
        return when (recurrenceType) {
            RecurrenceType.NONE -> null
            RecurrenceType.DAILY -> currentDate.plusDays(1)
            RecurrenceType.WEEKDAYS -> calculateNextWeekday(currentDate)
            RecurrenceType.WEEKLY -> currentDate.plusWeeks(1)
            RecurrenceType.MONTHLY -> currentDate.plusMonths(1)
            RecurrenceType.CUSTOM -> calculateNextCustomDay(currentDate, customDays)
        }
    }

    private fun calculateNextWeekday(date: LocalDate): LocalDate {
        var next = date.plusDays(1)
        while (next.dayOfWeek == DayOfWeek.SATURDAY || next.dayOfWeek == DayOfWeek.SUNDAY) {
            next = next.plusDays(1)
        }
        return next
    }

    private fun calculateNextCustomDay(date: LocalDate, customDays: List<Int>): LocalDate? {
        if (customDays.isEmpty()) return null
        val sortedDays = customDays.sorted()

        // Check if there is another day this week after today
        val currentDayValue = date.dayOfWeek.value
        for (day in sortedDays) {
            if (day > currentDayValue) {
                val daysToAdd = day - currentDayValue
                return date.plusDays(daysToAdd.toLong())
            }
        }

        // Otherwise wrap around to next week's first selected day
        val firstDay = sortedDays.first()
        val daysUntilEndOfWeek = 7 - currentDayValue
        val totalDays = daysUntilEndOfWeek + firstDay
        return date.plusDays(totalDays.toLong())
    }

    /**
     * Creates a new Task instance for the next recurring occurrence with reset status and snooze.
     */
    fun createNextOccurrence(task: Task): Task? {
        val nextDate = calculateNextDate(
            currentDate = task.scheduledDate,
            recurrenceType = task.recurrence,
            customDays = task.recurrenceCustomDays
        ) ?: return null

        val deadlineDate = if (task.deadlineDate != null) {
            val daysDiff = java.time.temporal.ChronoUnit.DAYS.between(task.scheduledDate, task.deadlineDate)
            nextDate.plusDays(daysDiff)
        } else null

        // Reset checklist items to unchecked for next occurrence
        val resetChecklist = task.checklist.map { it.copy(isDone = false) }

        return task.copy(
            id = 0L, // fresh task ID to be inserted
            scheduledDate = nextDate,
            deadlineDate = deadlineDate,
            checklist = resetChecklist,
            status = com.taskcall.core.model.TaskStatus.UPCOMING,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
            completedAt = null,
            snoozeCount = 0,
            lastReminderTime = null
        )
    }
}

