package com.taskcall.data.repository

import com.taskcall.core.model.ChecklistItem
import com.taskcall.core.model.Task
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalTime

interface TaskRepository {
    fun getAllTasks(): Flow<List<Task>>
    fun getTaskById(id: Long): Flow<Task?>
    suspend fun getTaskByIdSync(id: Long): Task?
    fun getTasksForDate(date: LocalDate): Flow<List<Task>>
    suspend fun getTasksForDateSync(date: LocalDate): List<Task>
    fun getTasksBetweenDates(startDate: LocalDate, endDate: LocalDate): Flow<List<Task>>
    fun getActiveTasks(): Flow<List<Task>>
    suspend fun getAllActiveRemindersSync(): List<Task>
    suspend fun getNextUpcomingTaskSync(date: LocalDate, time: LocalTime): Task?
    suspend fun getNextUpcomingTasksSync(date: LocalDate, time: LocalTime): List<Task>
    fun searchTasks(query: String): Flow<List<Task>>

    suspend fun createTask(task: Task): Long
    suspend fun updateTask(task: Task)
    suspend fun deleteTask(task: Task)
    suspend fun deleteTaskById(id: Long)
    suspend fun completeTask(taskId: Long): Task?
    suspend fun snoozeTask(taskId: Long, minutes: Int, maxSnoozeCount: Int): Boolean
    suspend fun dismissTask(taskId: Long)
    suspend fun rescheduleTask(taskId: Long, newDate: LocalDate, newTime: LocalTime)
    suspend fun updateChecklist(taskId: Long, checklist: List<ChecklistItem>)
}

