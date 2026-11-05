package com.taskcall.core.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

data class Task(
    val id: Long = 0L,
    val title: String,
    val description: String = "",
    val scheduledDate: LocalDate,
    val scheduledTime: LocalTime,
    val deadlineDate: LocalDate? = null,
    val deadlineTime: LocalTime? = null,
    val priority: Priority = Priority.MEDIUM,
    val category: String = DEFAULT_CATEGORY,
    val reminderEnabled: Boolean = true,
    val reminderType: ReminderType = ReminderType.CALL_STYLE,
    val recurrence: RecurrenceType = RecurrenceType.NONE,
    val recurrenceCustomDays: List<Int> = emptyList(), // 1=Mon .. 7=Sun
    val checklist: List<ChecklistItem> = emptyList(),
    val status: TaskStatus = TaskStatus.UPCOMING,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val snoozeCount: Int = 0,
    val lastReminderTime: Long? = null,
    val estimatedDurationMinutes: Int? = null,
    val actualDurationMinutes: Int? = null
) {
    val scheduledDateTime: LocalDateTime
        get() = LocalDateTime.of(scheduledDate, scheduledTime)

    val deadlineDateTime: LocalDateTime?
        get() = if (deadlineDate != null && deadlineTime != null) {
            LocalDateTime.of(deadlineDate, deadlineTime)
        } else null

    val scheduledEpochMillis: Long
        get() = scheduledDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    val isCompleted: Boolean
        get() = status == TaskStatus.COMPLETED

    companion object {
        const val DEFAULT_CATEGORY = "Personal"

        val DEFAULT_CATEGORIES = listOf(
            "Personal",
            "Work",
            "Study",
            "Health",
            "Shopping",
            "Other"
        )
    }
}

