package com.taskcall.core.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.taskcall.core.model.TaskStatus
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalTime

@Dao
interface TaskDao {

    @Query("SELECT * FROM tasks ORDER BY scheduledDate ASC, scheduledTime ASC")
    fun getAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    fun getTaskById(id: Long): Flow<TaskEntity?>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskByIdSync(id: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE scheduledDate = :date ORDER BY scheduledTime ASC")
    fun getTasksForDate(date: LocalDate): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE scheduledDate = :date ORDER BY scheduledTime ASC")
    suspend fun getTasksForDateSync(date: LocalDate): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE scheduledDate BETWEEN :startDate AND :endDate ORDER BY scheduledDate ASC, scheduledTime ASC")
    fun getTasksBetweenDates(startDate: LocalDate, endDate: LocalDate): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE status != 'COMPLETED' ORDER BY scheduledDate ASC, scheduledTime ASC")
    fun getActiveTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE status != 'COMPLETED' AND reminderEnabled = 1")
    suspend fun getAllActiveRemindersSync(): List<TaskEntity>

    @Query("""
        SELECT * FROM tasks 
        WHERE status != 'COMPLETED' 
          AND (scheduledDate > :currentDate OR (scheduledDate = :currentDate AND scheduledTime >= :currentTime))
        ORDER BY scheduledDate ASC, scheduledTime ASC 
        LIMIT 1
    """)
    suspend fun getNextUpcomingTaskSync(currentDate: LocalDate, currentTime: LocalTime): TaskEntity?

    @Query("""
        SELECT * FROM tasks 
        WHERE status != 'COMPLETED' 
          AND (scheduledDate > :currentDate OR (scheduledDate = :currentDate AND scheduledTime >= :currentTime))
        ORDER BY scheduledDate ASC, scheduledTime ASC 
        LIMIT 3
    """)
    suspend fun getNextUpcomingTasksSync(currentDate: LocalDate, currentTime: LocalTime): List<TaskEntity>

    @Query("""
        SELECT * FROM tasks 
        WHERE title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%'
        ORDER BY scheduledDate ASC, scheduledTime ASC
    """)
    fun searchTasks(query: String): Flow<List<TaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Long)

    @Query("UPDATE tasks SET status = :status, completedAt = :completedAt, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateTaskStatus(id: Long, status: TaskStatus, completedAt: Long?, updatedAt: Long)

    @Query("UPDATE tasks SET snoozeCount = :snoozeCount, lastReminderTime = :lastReminderTime, status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateSnooze(id: Long, snoozeCount: Int, lastReminderTime: Long, status: TaskStatus, updatedAt: Long)

    @Query("UPDATE tasks SET scheduledDate = :newDate, scheduledTime = :newTime, status = :status, snoozeCount = 0, updatedAt = :updatedAt WHERE id = :id")
    suspend fun rescheduleTask(id: Long, newDate: LocalDate, newTime: LocalTime, status: TaskStatus, updatedAt: Long)
}

