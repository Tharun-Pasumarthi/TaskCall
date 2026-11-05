package com.taskcall.domain.usecase

import com.taskcall.core.model.Task
import java.time.Duration
import java.time.LocalDate

data class TaskConflict(
    val task1: Task,
    val task2: Task,
    val minutesApart: Long
)

object ScheduleConflictDetector {

    /**
     * Detects pairs of tasks that are scheduled within [conflictThresholdMinutes] of each other
     * on the specified date.
     */
    fun findConflicts(tasks: List<Task>, date: LocalDate, conflictThresholdMinutes: Long = 30L): List<TaskConflict> {
        val dateTasks = tasks
            .filter { it.scheduledDate == date && !it.isCompleted }
            .sortedBy { it.scheduledTime }

        val conflicts = mutableListOf<TaskConflict>()

        for (i in 0 until dateTasks.size - 1) {
            val current = dateTasks[i]
            val next = dateTasks[i + 1]

            val minutesBetween = Duration.between(current.scheduledTime, next.scheduledTime).abs().toMinutes()
            if (minutesBetween < conflictThresholdMinutes) {
                conflicts.add(
                    TaskConflict(
                        task1 = current,
                        task2 = next,
                        minutesApart = minutesBetween
                    )
                )
            }
        }

        return conflicts
    }
}

