package com.taskcall.domain.usecase

import com.taskcall.core.model.Priority
import com.taskcall.core.model.Task
import com.taskcall.core.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class ScheduleConflictDetectorTest {

    @Test
    fun findConflicts_overlappingTasks_detected() {
        val today = LocalDate.of(2026, 11, 5)

        val task1 = Task(
            id = 1L,
            title = "Task 1",
            scheduledDate = today,
            scheduledTime = LocalTime.of(14, 0),
            priority = Priority.HIGH
        )

        val task2 = Task(
            id = 2L,
            title = "Task 2",
            scheduledDate = today,
            scheduledTime = LocalTime.of(14, 15), // 15 mins apart (< 30m default threshold)
            priority = Priority.MEDIUM
        )

        val task3 = Task(
            id = 3L,
            title = "Task 3",
            scheduledDate = today,
            scheduledTime = LocalTime.of(16, 0), // 1 hour 45 mins later (no conflict)
            priority = Priority.LOW
        )

        val conflicts = ScheduleConflictDetector.findConflicts(listOf(task1, task2, task3), today)
        assertEquals(1, conflicts.size)
        assertEquals(1L, conflicts[0].task1.id)
        assertEquals(2L, conflicts[0].task2.id)
        assertEquals(15L, conflicts[0].minutesApart)
    }

    @Test
    fun findConflicts_completedTasksIgnored() {
        val today = LocalDate.of(2026, 11, 5)

        val task1 = Task(
            id = 1L,
            title = "Task 1",
            scheduledDate = today,
            scheduledTime = LocalTime.of(14, 0),
            status = TaskStatus.COMPLETED
        )

        val task2 = Task(
            id = 2L,
            title = "Task 2",
            scheduledDate = today,
            scheduledTime = LocalTime.of(14, 10),
            status = TaskStatus.UPCOMING
        )

        val conflicts = ScheduleConflictDetector.findConflicts(listOf(task1, task2), today)
        assertEquals(0, conflicts.size)
    }
}

