package com.taskcall.domain.usecase

import com.taskcall.core.model.Task
import java.time.Duration
import java.time.LocalDateTime

data class DurationWarning(
    val hasConflict: Boolean,
    val suggestedDurationMinutes: Int,
    val availableMinutes: Long,
    val warningMessage: String
)

object TaskDurationAdvisor {

    /**
     * Analyzes previous tasks in the same category or with similar title to suggest a realistic duration.
     */
    fun suggestRealisticDuration(
        currentTitle: String,
        category: String,
        history: List<Task>
    ): Int {
        val completed = history.filter { it.isCompleted && (it.actualDurationMinutes != null || it.estimatedDurationMinutes != null) }

        // 1. Try matching by title keyword
        val titleWords = currentTitle.lowercase().split(" ").filter { it.length > 3 }
        val matchingByTitle = completed.filter { past ->
            val pastLower = past.title.lowercase()
            titleWords.any { word -> pastLower.contains(word) }
        }

        if (matchingByTitle.isNotEmpty()) {
            val avg = matchingByTitle.mapNotNull { it.actualDurationMinutes ?: it.estimatedDurationMinutes }.average()
            if (!avg.isNaN() && avg > 0) return avg.toInt()
        }

        // 2. Try matching by category
        val matchingByCategory = completed.filter { it.category.equals(category, ignoreCase = true) }
        if (matchingByCategory.isNotEmpty()) {
            val avg = matchingByCategory.mapNotNull { it.actualDurationMinutes ?: it.estimatedDurationMinutes }.average()
            if (!avg.isNaN() && avg > 0) return avg.toInt()
        }

        // Default heuristic based on category
        return when (category.lowercase()) {
            "study" -> 60
            "work" -> 45
            "health" -> 30
            "shopping" -> 30
            else -> 30
        }
    }

    /**
     * Checks if the scheduled duration will exceed the available time before a hard deadline
     * or before the next overlapping task starts.
     */
    fun evaluateDurationConflict(
        scheduledStart: LocalDateTime,
        durationMinutes: Int,
        deadline: LocalDateTime?,
        otherTasks: List<Task>
    ): DurationWarning? {
        val plannedEnd = scheduledStart.plusMinutes(durationMinutes.toLong())

        // 1. Check against hard deadline
        if (deadline != null && deadline.isAfter(scheduledStart)) {
            val minutesUntilDeadline = Duration.between(scheduledStart, deadline).toMinutes()
            if (durationMinutes > minutesUntilDeadline) {
                return DurationWarning(
                    hasConflict = true,
                    suggestedDurationMinutes = durationMinutes,
                    availableMinutes = minutesUntilDeadline,
                    warningMessage = "Task estimated at ${durationMinutes}m, but only ${minutesUntilDeadline}m available before deadline!"
                )
            }
        }

        // 2. Check against next scheduled task
        val nextTask = otherTasks
            .filter { !it.isCompleted && it.scheduledDateTime.isAfter(scheduledStart) }
            .minByOrNull { it.scheduledDateTime }

        if (nextTask != null) {
            val minutesUntilNext = Duration.between(scheduledStart, nextTask.scheduledDateTime).toMinutes()
            if (durationMinutes > minutesUntilNext) {
                return DurationWarning(
                    hasConflict = true,
                    suggestedDurationMinutes = durationMinutes,
                    availableMinutes = minutesUntilNext,
                    warningMessage = "Task takes ${durationMinutes}m, but next task (\"${nextTask.title}\") starts in ${minutesUntilNext}m!"
                )
            }
        }

        return null
    }
}

