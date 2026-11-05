package com.taskcall.data.repository

import com.taskcall.core.database.TaskDao
import com.taskcall.core.database.toDomain
import com.taskcall.core.database.toEntity
import com.taskcall.core.model.ChecklistItem
import com.taskcall.core.model.Task
import com.taskcall.core.model.TaskStatus
import com.taskcall.domain.usecase.RecurrenceCalculator
import com.taskcall.domain.usecase.SnoozeCalculator
import com.taskcall.widget.WidgetUpdateHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepositoryImpl @Inject constructor(
    private val taskDao: TaskDao,
    private val widgetUpdateHelper: WidgetUpdateHelper
) : TaskRepository {

    override fun getAllTasks(): Flow<List<Task>> =
        taskDao.getAllTasks().map { list -> list.map { it.toDomain() } }

    override fun getTaskById(id: Long): Flow<Task?> =
        taskDao.getTaskById(id).map { it?.toDomain() }

    override suspend fun getTaskByIdSync(id: Long): Task? =
        taskDao.getTaskByIdSync(id)?.toDomain()

    override fun getTasksForDate(date: LocalDate): Flow<List<Task>> =
        taskDao.getTasksForDate(date).map { list -> list.map { it.toDomain() } }

    override suspend fun getTasksForDateSync(date: LocalDate): List<Task> =
        taskDao.getTasksForDateSync(date).map { it.toDomain() }

    override fun getTasksBetweenDates(startDate: LocalDate, endDate: LocalDate): Flow<List<Task>> =
        taskDao.getTasksBetweenDates(startDate, endDate).map { list -> list.map { it.toDomain() } }

    override fun getActiveTasks(): Flow<List<Task>> =
        taskDao.getActiveTasks().map { list -> list.map { it.toDomain() } }

    override suspend fun getAllActiveRemindersSync(): List<Task> =
        taskDao.getAllActiveRemindersSync().map { it.toDomain() }

    override suspend fun getNextUpcomingTaskSync(date: LocalDate, time: LocalTime): Task? =
        taskDao.getNextUpcomingTaskSync(date, time)?.toDomain()

    override suspend fun getNextUpcomingTasksSync(date: LocalDate, time: LocalTime): List<Task> =
        taskDao.getNextUpcomingTasksSync(date, time).map { it.toDomain() }

    override fun searchTasks(query: String): Flow<List<Task>> =
        taskDao.searchTasks(query).map { list -> list.map { it.toDomain() } }

    override suspend fun createTask(task: Task): Long {
        val entity = task.copy(
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        ).toEntity()
        val id = taskDao.insertTask(entity)
        widgetUpdateHelper.triggerFastSync()
        return id
    }

    override suspend fun updateTask(task: Task) {
        val updated = task.copy(updatedAt = System.currentTimeMillis()).toEntity()
        taskDao.updateTask(updated)
        widgetUpdateHelper.triggerFastSync()
    }

    override suspend fun deleteTask(task: Task) {
        taskDao.deleteTask(task.toEntity())
        widgetUpdateHelper.triggerFastSync()
    }

    override suspend fun deleteTaskById(id: Long) {
        taskDao.deleteTaskById(id)
        widgetUpdateHelper.triggerFastSync()
    }

    override suspend fun completeTask(taskId: Long): Task? {
        val task = taskDao.getTaskByIdSync(taskId)?.toDomain() ?: return null
        val now = System.currentTimeMillis()
        taskDao.updateTaskStatus(
            id = taskId,
            status = TaskStatus.COMPLETED,
            completedAt = now,
            updatedAt = now
        )

        // Generate next recurring occurrence if defined
        val nextOccurrence = RecurrenceCalculator.createNextOccurrence(task)
        val result = if (nextOccurrence != null) {
            val nextId = taskDao.insertTask(nextOccurrence.toEntity())
            nextOccurrence.copy(id = nextId)
        } else {
            null
        }

        widgetUpdateHelper.triggerFastSync()
        return result
    }

    override suspend fun snoozeTask(taskId: Long, minutes: Int, maxSnoozeCount: Int): Boolean {
        val task = taskDao.getTaskByIdSync(taskId)?.toDomain() ?: return false
        val newSnoozeCount = task.snoozeCount + 1

        val canSnooze = SnoozeCalculator.canSnooze(task.snoozeCount, maxSnoozeCount)
        val now = System.currentTimeMillis()

        val snoozed = if (!canSnooze) {
            // Reached max snooze: keep pending, update lastReminderTime
            taskDao.updateSnooze(
                id = taskId,
                snoozeCount = task.snoozeCount,
                lastReminderTime = now,
                status = TaskStatus.PENDING,
                updatedAt = now
            )
            false
        } else {
            taskDao.updateSnooze(
                id = taskId,
                snoozeCount = newSnoozeCount,
                lastReminderTime = now,
                status = TaskStatus.SNOOZED,
                updatedAt = now
            )
            true
        }

        widgetUpdateHelper.triggerFastSync()
        return snoozed
    }

    override suspend fun dismissTask(taskId: Long) {
        val now = System.currentTimeMillis()
        taskDao.updateTaskStatus(
            id = taskId,
            status = TaskStatus.PENDING,
            completedAt = null,
            updatedAt = now
        )
        widgetUpdateHelper.triggerFastSync()
    }

    override suspend fun rescheduleTask(taskId: Long, newDate: LocalDate, newTime: LocalTime) {
        val now = System.currentTimeMillis()
        taskDao.rescheduleTask(
            id = taskId,
            newDate = newDate,
            newTime = newTime,
            status = TaskStatus.UPCOMING,
            updatedAt = now
        )
        widgetUpdateHelper.triggerFastSync()
    }

    override suspend fun updateChecklist(taskId: Long, checklist: List<ChecklistItem>) {
        val task = taskDao.getTaskByIdSync(taskId)?.toDomain() ?: return
        val updated = task.copy(checklist = checklist, updatedAt = System.currentTimeMillis())
        taskDao.updateTask(updated.toEntity())
        widgetUpdateHelper.triggerFastSync()
    }
}
