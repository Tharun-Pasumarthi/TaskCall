package com.taskcall.domain.usecase

import com.taskcall.core.model.Priority
import com.taskcall.core.model.Task
import com.taskcall.core.model.TaskStatus
import java.time.Duration
import java.time.LocalDateTime

enum class DynamicUrgencyLevel {
    GENTLE_PRE_NOTIFICATION,   // 15-30 mins before task
    NORMAL_CALL,              // At scheduled time
    ESCALATED_CALL,           // When snoozed >= 2 times
    URGENT_DEADLINE_ALERT,    // Within 15 mins of hard deadline
    COMPLETED_STOPPED         // Task done: cancel all
}

object DynamicUrgencyEngine {

    /**
     * Determines the progressive urgency level based on current schedule,
     * snooze history, and deadline proximity.
     */
    fun evaluateUrgency(
        task: Task,
        now: LocalDateTime = LocalDateTime.now(),
        escalationEnabled: Boolean = true
    ): DynamicUrgencyLevel {
        if (task.status == TaskStatus.COMPLETED) {
            return DynamicUrgencyLevel.COMPLETED_STOPPED
        }

        if (!escalationEnabled) {
            return DynamicUrgencyLevel.NORMAL_CALL
        }

        // 1. Approaching hard deadline: Urgent alert
        val deadline = task.deadlineDateTime
        if (deadline != null && deadline.isAfter(now)) {
            val minutesToDeadline = Duration.between(now, deadline).toMinutes()
            if (minutesToDeadline in 0..15) {
                return DynamicUrgencyLevel.URGENT_DEADLINE_ALERT
            }
        }

        // 2. Repeated snooze: Escalated call
        if (task.snoozeCount >= 2 || task.priority == Priority.URGENT) {
            return DynamicUrgencyLevel.ESCALATED_CALL
        }

        // 3. Pre-reminder: Before task time
        val scheduled = task.scheduledDateTime
        if (scheduled.isAfter(now)) {
            val minutesUntilStart = Duration.between(now, scheduled).toMinutes()
            if (minutesUntilStart in 1..30) {
                return DynamicUrgencyLevel.GENTLE_PRE_NOTIFICATION
            }
        }

        // 4. Default at task time
        return DynamicUrgencyLevel.NORMAL_CALL
    }
}

