package com.taskcall.feature.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taskcall.core.alarm.AlarmScheduler
import com.taskcall.core.datastore.UserPreferencesRepository
import com.taskcall.core.model.ChecklistItem
import com.taskcall.core.model.Priority
import com.taskcall.core.model.RecurrenceType
import com.taskcall.core.model.ReminderType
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

enum class TaskFilterTab(val label: String) {
    ALL("All"),
    TODAY("Today"),
    UPCOMING("Upcoming"),
    PENDING("Pending"),
    SNOOZED("Snoozed"),
    COMPLETED("Completed"),
    MISSED("Missed")
}

enum class TaskSortOrder(val label: String) {
    DATE_TIME("Time"),
    PRIORITY("Priority"),
    TITLE("Title")
}

data class TaskListUiState(
    val tasks: List<Task> = emptyList(),
    val filteredTasks: List<Task> = emptyList(),
    val selectedTab: TaskFilterTab = TaskFilterTab.ALL,
    val searchQuery: String = "",
    val selectedCategory: String? = null,
    val selectedPriority: Priority? = null,
    val sortOrder: TaskSortOrder = TaskSortOrder.DATE_TIME,
    val availableCategories: List<String> = Task.DEFAULT_CATEGORIES,
    val isLoading: Boolean = false
)

private data class FilterState(
    val tab: TaskFilterTab,
    val query: String,
    val category: String?,
    val priority: Priority?,
    val sort: TaskSortOrder
)

@HiltViewModel
class TaskViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val alarmScheduler: AlarmScheduler,
    private val preferencesRepository: UserPreferencesRepository,
    private val widgetUpdateHelper: WidgetUpdateHelper
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(TaskFilterTab.ALL)
    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow<String?>(null)
    private val _selectedPriority = MutableStateFlow<Priority?>(null)
    private val _sortOrder = MutableStateFlow(TaskSortOrder.DATE_TIME)

    private val filterCriteriaFlow = combine(
        _selectedTab,
        _searchQuery,
        _selectedCategory,
        _selectedPriority
    ) { tab, query, category, priority ->
        Tuple4(tab, query, category, priority)
    }

    private val fullFilterStateFlow = combine(
        filterCriteriaFlow,
        _sortOrder
    ) { criteria, sort ->
        FilterState(
            tab = criteria.first,
            query = criteria.second,
            category = criteria.third,
            priority = criteria.fourth,
            sort = sort
        )
    }

    val listUiState: StateFlow<TaskListUiState> = combine(
        taskRepository.getAllTasks(),
        fullFilterStateFlow
    ) { allTasks, filter ->
        val today = LocalDate.now()
        val now = LocalTime.now()

        // Filter by tab
        val tabFiltered = when (filter.tab) {
            TaskFilterTab.ALL -> allTasks
            TaskFilterTab.TODAY -> allTasks.filter { it.scheduledDate == today }
            TaskFilterTab.UPCOMING -> allTasks.filter {
                !it.isCompleted && (it.scheduledDate > today || (it.scheduledDate == today && it.scheduledTime >= now))
            }
            TaskFilterTab.PENDING -> allTasks.filter { !it.isCompleted }
            TaskFilterTab.SNOOZED -> allTasks.filter { it.status == TaskStatus.SNOOZED }
            TaskFilterTab.COMPLETED -> allTasks.filter { it.isCompleted }
            TaskFilterTab.MISSED -> allTasks.filter {
                !it.isCompleted && (it.scheduledDate < today || (it.scheduledDate == today && it.scheduledTime < now))
            }
        }

        // Filter by search query
        val searchFiltered = if (filter.query.isBlank()) {
            tabFiltered
        } else {
            tabFiltered.filter {
                it.title.contains(filter.query, ignoreCase = true) ||
                it.description.contains(filter.query, ignoreCase = true) ||
                it.category.contains(filter.query, ignoreCase = true)
            }
        }

        // Filter by category
        val categoryFiltered = if (filter.category == null) {
            searchFiltered
        } else {
            searchFiltered.filter { it.category.equals(filter.category, ignoreCase = true) }
        }

        // Filter by priority
        val priorityFiltered = if (filter.priority == null) {
            categoryFiltered
        } else {
            categoryFiltered.filter { it.priority == filter.priority }
        }

        // Sort
        val sorted = when (filter.sort) {
            TaskSortOrder.DATE_TIME -> priorityFiltered.sortedWith(
                compareBy<Task> { it.scheduledDate }.thenBy { it.scheduledTime }
            )
            TaskSortOrder.PRIORITY -> priorityFiltered.sortedByDescending { it.priority.level }
            TaskSortOrder.TITLE -> priorityFiltered.sortedBy { it.title.lowercase() }
        }

        val allCategories = (Task.DEFAULT_CATEGORIES + allTasks.map { it.category }).distinct()

        TaskListUiState(
            tasks = allTasks,
            filteredTasks = sorted,
            selectedTab = filter.tab,
            searchQuery = filter.query,
            selectedCategory = filter.category,
            selectedPriority = filter.priority,
            sortOrder = filter.sort,
            availableCategories = allCategories,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TaskListUiState(isLoading = true)
    )

    fun setFilterTab(tab: TaskFilterTab) {
        _selectedTab.value = tab
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setCategoryFilter(category: String?) {
        _selectedCategory.value = category
    }

    fun setPriorityFilter(priority: Priority?) {
        _selectedPriority.value = priority
    }

    fun setSortOrder(sort: TaskSortOrder) {
        _sortOrder.value = sort
    }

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
                val next = taskRepository.completeTask(task.id)
                if (next != null && next.reminderEnabled) {
                    alarmScheduler.scheduleTaskAlarm(next)
                }
            }
            widgetUpdateHelper.updateAllWidgets()
        }
    }

    suspend fun getTaskById(taskId: Long): Task? {
        return taskRepository.getTaskByIdSync(taskId)
    }

    fun saveTask(task: Task, onSaved: (Long) -> Unit) {
        viewModelScope.launch {
            val savedId = if (task.id == 0L) {
                val id = taskRepository.createTask(task)
                val created = task.copy(id = id)
                if (created.reminderEnabled) {
                    alarmScheduler.scheduleTaskAlarm(created)
                }
                id
            } else {
                taskRepository.updateTask(task)
                alarmScheduler.cancelTaskAlarm(task.id)
                if (task.reminderEnabled && !task.isCompleted) {
                    alarmScheduler.scheduleTaskAlarm(task)
                }
                task.id
            }
            widgetUpdateHelper.updateAllWidgets()
            onSaved(savedId)
        }
    }

    fun deleteTask(taskId: Long, onDeleted: () -> Unit) {
        viewModelScope.launch {
            alarmScheduler.cancelTaskAlarm(taskId)
            taskRepository.deleteTaskById(taskId)
            widgetUpdateHelper.updateAllWidgets()
            onDeleted()
        }
    }

    fun snoozeTask(taskId: Long, minutes: Int, onSnoozed: () -> Unit) {
        viewModelScope.launch {
            val settings = preferencesRepository.userSettingsFlow.stateIn(viewModelScope).value
            val success = taskRepository.snoozeTask(taskId, minutes, settings.maxSnoozeCount)
            if (success) {
                alarmScheduler.snoozeTaskAlarm(taskId, minutes)
            }
            widgetUpdateHelper.updateAllWidgets()
            onSnoozed()
        }
    }

    fun rescheduleTask(taskId: Long, newDate: LocalDate, newTime: LocalTime, onRescheduled: () -> Unit) {
        viewModelScope.launch {
            taskRepository.rescheduleTask(taskId, newDate, newTime)
            val updated = taskRepository.getTaskByIdSync(taskId)
            if (updated != null && updated.reminderEnabled) {
                alarmScheduler.cancelTaskAlarm(taskId)
                alarmScheduler.scheduleTaskAlarm(updated)
            }
            widgetUpdateHelper.updateAllWidgets()
            onRescheduled()
        }
    }

    fun updateChecklist(taskId: Long, checklist: List<ChecklistItem>) {
        viewModelScope.launch {
            taskRepository.updateChecklist(taskId, checklist)
        }
    }
}

private data class Tuple4<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
