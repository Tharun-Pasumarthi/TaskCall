package com.taskcall.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taskcall.core.alarm.AlarmScheduler
import com.taskcall.core.datastore.UserPreferencesRepository
import com.taskcall.core.model.Task
import com.taskcall.core.model.TaskStatus
import com.taskcall.data.repository.TaskRepository
import com.taskcall.widget.WidgetUpdateHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject

data class HomeUiState(
    val greeting: String = "Welcome",
    val currentDate: LocalDate = LocalDate.now(),
    val totalToday: Int = 0,
    val completedToday: Int = 0,
    val pendingToday: Int = 0,
    val snoozedToday: Int = 0,
    val missedToday: Int = 0,
    val completionProgress: Float = 0f,
    val nextReminderTask: Task? = null,
    val todayTasks: List<Task> = emptyList(),
    val buddyWakePhraseEnabled: Boolean = true,
    val isLoading: Boolean = false
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val alarmScheduler: AlarmScheduler,
    private val preferencesRepository: UserPreferencesRepository,
    private val widgetUpdateHelper: WidgetUpdateHelper
) : ViewModel() {

    private val today = LocalDate.now()

    val uiState: StateFlow<HomeUiState> = combine(
        taskRepository.getTasksForDate(today),
        taskRepository.getActiveTasks(),
        preferencesRepository.userSettingsFlow
    ) { todayTasks, activeTasks, settings ->
        val now = LocalTime.now()
        val total = todayTasks.size
        val completed = todayTasks.count { it.isCompleted }
        val pending = todayTasks.count { !it.isCompleted && it.status != TaskStatus.SNOOZED }
        val snoozed = todayTasks.count { it.status == TaskStatus.SNOOZED }
        val missed = todayTasks.count {
            !it.isCompleted && it.scheduledDate == today && it.scheduledTime.isBefore(now)
        }
        val progress = if (total > 0) completed.toFloat() / total.toFloat() else 0f

        // Next upcoming reminder task across active tasks
        val nextReminder = activeTasks
            .filter { it.reminderEnabled && !it.isCompleted }
            .filter {
                it.scheduledDate > today || (it.scheduledDate == today && it.scheduledTime >= now)
            }
            .minByOrNull { it.scheduledDateTime }

        HomeUiState(
            greeting = getGreeting(),
            currentDate = today,
            totalToday = total,
            completedToday = completed,
            pendingToday = pending,
            snoozedToday = snoozed,
            missedToday = missed,
            completionProgress = progress,
            nextReminderTask = nextReminder,
            todayTasks = todayTasks,
            buddyWakePhraseEnabled = settings.buddyWakePhraseEnabled,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState(isLoading = true)
    )

    fun toggleTaskComplete(task: Task) {
        viewModelScope.launch {
            if (task.isCompleted) {
                // Re-open task: if scheduled time has passed, automatically smart-snooze +15m
                val now = LocalDateTime.now()
                val hasPassed = task.scheduledDateTime.isBefore(now)

                if (hasPassed) {
                    val newDate = LocalDate.now()
                    val newTime = LocalTime.now().plusMinutes(15).withSecond(0).withNano(0)
                    taskRepository.rescheduleTask(task.id, newDate, newTime)
                    val rescheduled = taskRepository.getTaskByIdSync(task.id)
                    if (rescheduled != null && rescheduled.reminderEnabled) {
                        alarmScheduler.scheduleTaskAlarm(rescheduled)
                    }
                } else {
                    val updated = task.copy(
                        status = TaskStatus.UPCOMING,
                        completedAt = null,
                        updatedAt = System.currentTimeMillis()
                    )
                    taskRepository.updateTask(updated)
                    if (updated.reminderEnabled) {
                        alarmScheduler.scheduleTaskAlarm(updated)
                    }
                }
            } else {
                alarmScheduler.cancelTaskAlarm(task.id)
                val nextOccurrence = taskRepository.completeTask(task.id)
                if (nextOccurrence != null && nextOccurrence.reminderEnabled) {
                    alarmScheduler.scheduleTaskAlarm(nextOccurrence)
                }
            }
            widgetUpdateHelper.updateAllWidgets()
        }
    }

    fun createVoiceTask(task: Task, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val id = taskRepository.createTask(task)
            if (task.reminderEnabled) {
                alarmScheduler.scheduleTaskAlarm(task.copy(id = id))
            }
            widgetUpdateHelper.updateAllWidgets()
            onDone()
        }
    }

    private fun getGreeting(): String {
        return when (LocalTime.now().hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Hello"
        }
    }
}

