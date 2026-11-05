package com.taskcall.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class TaskModelTest {

    @Test
    fun scheduledDateTime_combinesDateAndTimeCorrectly() {
        val date = LocalDate.of(2026, 11, 5)
        val time = LocalTime.of(15, 30)
        val task = Task(
            title = "Conference Call",
            scheduledDate = date,
            scheduledTime = time
        )

        assertEquals(LocalDateTime.of(2026, 11, 5, 15, 30), task.scheduledDateTime)
    }

    @Test
    fun isCompleted_reflectsStatus() {
        val pendingTask = Task(
            title = "Pending Task",
            scheduledDate = LocalDate.now(),
            scheduledTime = LocalTime.now(),
            status = TaskStatus.UPCOMING
        )
        assertFalse(pendingTask.isCompleted)

        val completedTask = pendingTask.copy(status = TaskStatus.COMPLETED)
        assertTrue(completedTask.isCompleted)
    }

    @Test
    fun priority_levels_orderedProperly() {
        assertTrue(Priority.URGENT.level > Priority.HIGH.level)
        assertTrue(Priority.HIGH.level > Priority.MEDIUM.level)
        assertTrue(Priority.MEDIUM.level > Priority.LOW.level)
    }
}

