package com.taskcall.domain.usecase

import com.taskcall.core.model.Priority
import com.taskcall.core.model.RecurrenceType
import com.taskcall.core.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class RecurrenceCalculatorTest {

    @Test
    fun calculateNextDate_none_returnsNull() {
        val today = LocalDate.of(2026, 11, 5)
        val next = RecurrenceCalculator.calculateNextDate(today, RecurrenceType.NONE)
        assertNull(next)
    }

    @Test
    fun calculateNextDate_daily_returnsNextDay() {
        val today = LocalDate.of(2026, 11, 5) // Thursday
        val next = RecurrenceCalculator.calculateNextDate(today, RecurrenceType.DAILY)
        assertEquals(LocalDate.of(2026, 11, 6), next)
    }

    @Test
    fun calculateNextDate_weekdays_fromFriday_returnsMonday() {
        val friday = LocalDate.of(2026, 11, 6) // Friday
        val next = RecurrenceCalculator.calculateNextDate(friday, RecurrenceType.WEEKDAYS)
        assertEquals(LocalDate.of(2026, 11, 9), next) // Monday
        assertEquals(DayOfWeek.MONDAY, next?.dayOfWeek)
    }

    @Test
    fun calculateNextDate_weekdays_fromMonday_returnsTuesday() {
        val monday = LocalDate.of(2026, 11, 9)
        val next = RecurrenceCalculator.calculateNextDate(monday, RecurrenceType.WEEKDAYS)
        assertEquals(LocalDate.of(2026, 11, 10), next)
    }

    @Test
    fun calculateNextDate_weekly_returnsSameDayNextWeek() {
        val date = LocalDate.of(2026, 11, 5) // Thursday
        val next = RecurrenceCalculator.calculateNextDate(date, RecurrenceType.WEEKLY)
        assertEquals(LocalDate.of(2026, 11, 12), next)
    }

    @Test
    fun calculateNextDate_monthly_returnsSameDayNextMonth() {
        val date = LocalDate.of(2026, 11, 5)
        val next = RecurrenceCalculator.calculateNextDate(date, RecurrenceType.MONTHLY)
        assertEquals(LocalDate.of(2026, 12, 5), next)
    }

    @Test
    fun calculateNextDate_customDays_nextDayThisWeek() {
        val wednesday = LocalDate.of(2026, 11, 4) // Wednesday (val = 3)
        // Custom: Mon(1), Fri(5)
        val next = RecurrenceCalculator.calculateNextDate(wednesday, RecurrenceType.CUSTOM, listOf(1, 5))
        assertEquals(LocalDate.of(2026, 11, 6), next) // Friday (val = 5)
    }

    @Test
    fun calculateNextDate_customDays_wrapAroundToNextWeek() {
        val friday = LocalDate.of(2026, 11, 6) // Friday (val = 5)
        // Custom: Tue(2)
        val next = RecurrenceCalculator.calculateNextDate(friday, RecurrenceType.CUSTOM, listOf(2))
        assertEquals(LocalDate.of(2026, 11, 10), next) // Next Tuesday (val = 2)
    }

    @Test
    fun createNextOccurrence_resetsStatusAndChecklist() {
        val task = Task(
            id = 42L,
            title = "Weekly Team Sync",
            scheduledDate = LocalDate.of(2026, 11, 5),
            scheduledTime = LocalTime.of(10, 0),
            recurrence = RecurrenceType.WEEKLY,
            snoozeCount = 3,
            checklist = listOf(
                com.taskcall.core.model.ChecklistItem(id = "1", text = "Item 1", isDone = true)
            ),
            status = com.taskcall.core.model.TaskStatus.COMPLETED
        )

        val nextTask = RecurrenceCalculator.createNextOccurrence(task)
        assertNotNull(nextTask)
        assertEquals(0L, nextTask!!.id)
        assertEquals(LocalDate.of(2026, 11, 12), nextTask.scheduledDate)
        assertEquals(0, nextTask.snoozeCount)
        assertEquals(com.taskcall.core.model.TaskStatus.UPCOMING, nextTask.status)
        assertEquals(false, nextTask.checklist.first().isDone)
    }
}

