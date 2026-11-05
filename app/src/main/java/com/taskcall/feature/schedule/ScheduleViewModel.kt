package com.taskcall.feature.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taskcall.core.alarm.AlarmScheduler
import com.taskcall.core.model.Task
import com.taskcall.core.model.TaskStatus
import com.taskcall.core.util.DateTimeUtils
import com.taskcall.data.repository.TaskRepository
import com.taskcall.domain.usecase.ScheduleConflictDetector
import com.taskcall.domain.usecase.TaskConflict
import com.taskcall.widget.WidgetUpdateHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

enum class ScheduleViewMode {
    DAILY,
    WEEKLY
}

data class DailyScheduleUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val tasks: List<Task> = emptyList(),
    val conflicts: List<TaskConflict> = emptyList(),
    val isLoading: Boolean = false
)

data class WeeklyScheduleUiState(
    val weekStartDate: LocalDate = DateTimeUtils.getStartOfWeek(LocalDate.now()),
    val tasksByDay: Map<LocalDate, List<Task>> = emptyMap(),
    val totalWeekTasks: Int = 0,
    val completedWeekTasks: Int = 0,
    val isLoading: Boolean = false
)

@HiltViewModel
class ScheduleViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val alarmScheduler: AlarmScheduler,
    private val widgetUpdateHelper: WidgetUpdateHelper
) : ViewModel() {

    private val _viewMode = MutableStateFlow(ScheduleViewMode.DAILY)
    val viewMode: StateFlow<ScheduleViewMode> = _viewMode

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate

    private val _weekStartDate = MutableStateFlow(DateTimeUtils.getStartOfWeek(LocalDate.now()))
    val weekStartDate: StateFlow<LocalDate> = _weekStartDate

    val dailyUiState: StateFlow<DailyScheduleUiState> = _selectedDate.flatMapLatest { date ->
        taskRepository.getTasksForDate(date)
    }.combine(_selectedDate) { tasks, date ->
        val sorted = tasks.sortedBy { it.scheduledTime }
        val conflicts = ScheduleConflictDetector.findConflicts(sorted, date)
        DailyScheduleUiState(
            selectedDate = date,
            tasks = sorted,
            conflicts = conflicts,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DailyScheduleUiState(isLoading = true)
    )

    val weeklyUiState: StateFlow<WeeklyScheduleUiState> = _weekStartDate.flatMapLatest { weekStart ->
        val weekEnd = weekStart.plusDays(6)
        taskRepository.getTasksBetweenDates(weekStart, weekEnd)
    }.combine(_weekStartDate) { tasks, weekStart ->
        val dayMap = (0..6).associate { offset ->
            val day = weekStart.plusDays(offset.toLong())
            day to tasks.filter { it.scheduledDate == day }.sortedBy { it.scheduledTime }
        }
        val total = tasks.size
        val completed = tasks.count { it.isCompleted }

        WeeklyScheduleUiState(
            weekStartDate = weekStart,
            tasksByDay = dayMap,
            totalWeekTasks = total,
            completedWeekTasks = completed,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = WeeklyScheduleUiState(isLoading = true)
    )

    fun setViewMode(mode: ScheduleViewMode) {
        _viewMode.value = mode
    }

    fun setSelectedDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun nextDay() {
        _selectedDate.value = _selectedDate.value.plusDays(1)
    }

    fun prevDay() {
        _selectedDate.value = _selectedDate.value.minusDays(1)
    }

    fun nextWeek() {
        _weekStartDate.value = _weekStartDate.value.plusWeeks(1)
    }

    fun prevWeek() {
        _weekStartDate.value = _weekStartDate.value.minusWeeks(1)
    }

    fun toggleTaskComplete(task: Task) {
        viewModelScope.launch {
            if (task.isCompleted) {
                val updated = task.copy(
                    status = TaskStatus.UPCOMING,
                    completedAt = null,
                    updatedAt = System.currentTimeMillis()
                )
                taskRepository.updateTask(updated)
                if (updated.reminderEnabled) {
                    alarmScheduler.scheduleTaskAlarm(updated)
                }
            } else {
                alarmScheduler.cancelTaskAlarm(task.id)
                val next = taskRepository.completeTask(task.id)
                if (next != null && next.reminderEnabled) {
                    alarmScheduler.scheduleTaskAlarm(next)
                }
            }
            widgetUpdateHelper.updateAllWidgets()
        }
    }
}

