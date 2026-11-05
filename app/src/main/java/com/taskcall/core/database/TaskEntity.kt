package com.taskcall.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.taskcall.core.model.ChecklistItem
import com.taskcall.core.model.Priority
import com.taskcall.core.model.RecurrenceType
import com.taskcall.core.model.ReminderType
import com.taskcall.core.model.Task
import com.taskcall.core.model.TaskStatus
import java.time.LocalDate
import java.time.LocalTime

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val description: String,
    val scheduledDate: LocalDate,
    val scheduledTime: LocalTime,
    val deadlineDate: LocalDate? = null,
    val deadlineTime: LocalTime? = null,
    val priority: Priority,
    val category: String,
    val reminderEnabled: Boolean,
    val reminderType: ReminderType,
    val recurrence: RecurrenceType,
    val recurrenceCustomDays: List<Int>,
    val checklist: List<ChecklistItem>,
    val status: TaskStatus,
    val createdAt: Long,
    val updatedAt: Long,
    val completedAt: Long? = null,
    val snoozeCount: Int = 0,
    val lastReminderTime: Long? = null,
    val estimatedDurationMinutes: Int? = null,
    val actualDurationMinutes: Int? = null
)

fun TaskEntity.toDomain(): Task = Task(
    id = id,
    title = title,
    description = description,
    scheduledDate = scheduledDate,
    scheduledTime = scheduledTime,
    deadlineDate = deadlineDate,
    deadlineTime = deadlineTime,
    priority = priority,
    category = category,
    reminderEnabled = reminderEnabled,
    reminderType = reminderType,
    recurrence = recurrence,
    recurrenceCustomDays = recurrenceCustomDays,
    checklist = checklist,
    status = status,
    createdAt = createdAt,
    updatedAt = updatedAt,
    completedAt = completedAt,
    snoozeCount = snoozeCount,
    lastReminderTime = lastReminderTime,
    estimatedDurationMinutes = estimatedDurationMinutes,
    actualDurationMinutes = actualDurationMinutes
)

fun Task.toEntity(): TaskEntity = TaskEntity(
    id = id,
    title = title,
    description = description,
    scheduledDate = scheduledDate,
    scheduledTime = scheduledTime,
    deadlineDate = deadlineDate,
    deadlineTime = deadlineTime,
    priority = priority,
    category = category,
    reminderEnabled = reminderEnabled,
    reminderType = reminderType,
    recurrence = recurrence,
    recurrenceCustomDays = recurrenceCustomDays,
    checklist = checklist,
    status = status,
    createdAt = createdAt,
    updatedAt = updatedAt,
    completedAt = completedAt,
    snoozeCount = snoozeCount,
    lastReminderTime = lastReminderTime,
    estimatedDurationMinutes = estimatedDurationMinutes,
    actualDurationMinutes = actualDurationMinutes
)
