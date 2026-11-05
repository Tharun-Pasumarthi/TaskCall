package com.taskcall.domain.usecase

import com.taskcall.core.model.Priority
import com.taskcall.core.model.Task
import com.taskcall.core.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class DynamicUrgencyEngineTest {

    @Test
    fun evaluateUrgency_completedTask_returnsCompletedStopped() {
        val task = Task(
            title = "Sample Task",
            scheduledDate = LocalDate.now(),
            scheduledTime = LocalTime.now(),
            status = TaskStatus.COMPLETED
        )

        val urgency = DynamicUrgencyEngine.evaluateUrgency(task)
        assertEquals(DynamicUrgencyLevel.COMPLETED_STOPPED, urgency)
    }

    @Test
    fun evaluateUrgency_snoozedTwice_returnsEscalatedCall() {
        val now = LocalDateTime.now()
        val task = Task(
            title = "Overdue Task",
            scheduledDate = now.toLocalDate(),
            scheduledTime = now.toLocalTime(),
            snoozeCount = 2,
            status = TaskStatus.SNOOZED
        )

        val urgency = DynamicUrgencyEngine.evaluateUrgency(task, now = now)
        assertEquals(DynamicUrgencyLevel.ESCALATED_CALL, urgency)
    }

    @Test
    fun evaluateUrgency_deadlineWithin15Minutes_returnsUrgentDeadlineAlert() {
        val now = LocalDateTime.now()
        val task = Task(
            title = "Critical Project",
            scheduledDate = now.toLocalDate(),
            scheduledTime = now.toLocalTime().minusMinutes(30),
            deadlineDate = now.toLocalDate(),
            deadlineTime = now.toLocalTime().plusMinutes(10),
            priority = Priority.HIGH
        )

        val urgency = DynamicUrgencyEngine.evaluateUrgency(task, now = now)
        assertEquals(DynamicUrgencyLevel.URGENT_DEADLINE_ALERT, urgency)
    }

    @Test
    fun evaluateUrgency_taskScheduledSoon_returnsGentlePreNotification() {
        val now = LocalDateTime.now()
        val task = Task(
            title = "Upcoming Meeting",
            scheduledDate = now.toLocalDate(),
            scheduledTime = now.toLocalTime().plusMinutes(20)
        )

        val urgency = DynamicUrgencyEngine.evaluateUrgency(task, now = now)
        assertEquals(DynamicUrgencyLevel.GENTLE_PRE_NOTIFICATION, urgency)
    }
}

