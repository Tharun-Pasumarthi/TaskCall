package com.taskcall.feature.tasks

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.taskcall.core.model.ChecklistItem
import com.taskcall.core.model.Priority
import com.taskcall.core.model.RecurrenceType
import com.taskcall.core.model.ReminderType
import com.taskcall.core.model.Task
import com.taskcall.core.util.DateTimeUtils
import com.taskcall.domain.usecase.TaskDurationAdvisor
import com.taskcall.ui.theme.PriorityHigh
import com.taskcall.ui.theme.PriorityLow
import com.taskcall.ui.theme.PriorityMedium
import com.taskcall.ui.theme.PriorityUrgent
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskCreateEditScreen(
    taskId: Long = 0L,
    onNavigateBack: () -> Unit,
    viewModel: TaskViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val isEditMode = taskId > 0L

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var scheduledDate by remember { mutableStateOf(LocalDate.now()) }
    var scheduledTime by remember { mutableStateOf(LocalTime.now().plusMinutes(15).withSecond(0).withNano(0)) }

    var hasDeadline by remember { mutableStateOf(false) }
    var deadlineDate by remember { mutableStateOf<LocalDate?>(null) }
    var deadlineTime by remember { mutableStateOf<LocalTime?>(null) }

    var priority by remember { mutableStateOf(Priority.MEDIUM) }
    var category by remember { mutableStateOf(Task.DEFAULT_CATEGORY) }
    var reminderEnabled by remember { mutableStateOf(true) }
    var reminderType by remember { mutableStateOf(ReminderType.CALL_STYLE) }
    var recurrence by remember { mutableStateOf(RecurrenceType.NONE) }
    var estimatedDurationMinutes by remember { mutableStateOf<Int?>(30) }
    val customDays = remember { mutableStateListOf<Int>() }
    val checklist = remember { mutableStateListOf<ChecklistItem>() }

    var titleError by remember { mutableStateOf<String?>(null) }
    var showCustomCategoryDialog by remember { mutableStateOf(false) }
    var customCategoryText by remember { mutableStateOf("") }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var newChecklistText by remember { mutableStateOf("") }

    // Load existing task if in edit mode
    LaunchedEffect(taskId) {
        if (isEditMode) {
            val existing = viewModel.getTaskById(taskId)
            if (existing != null) {
                title = existing.title
                description = existing.description
                scheduledDate = existing.scheduledDate
                scheduledTime = existing.scheduledTime
                hasDeadline = existing.deadlineDate != null
                deadlineDate = existing.deadlineDate
                deadlineTime = existing.deadlineTime
                priority = existing.priority
                category = existing.category
                reminderEnabled = existing.reminderEnabled
                reminderType = existing.reminderType
                recurrence = existing.recurrence
                estimatedDurationMinutes = existing.estimatedDurationMinutes ?: 30
                customDays.clear()
                customDays.addAll(existing.recurrenceCustomDays)
                checklist.clear()
                checklist.addAll(existing.checklist)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditMode) "Edit Task" else "Create Task") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isEditMode) {
                        IconButton(onClick = { showDeleteConfirmDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete Task",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (title.isBlank()) {
                                titleError = "Task title is required"
                                return@Button
                            }
                            val taskToSave = Task(
                                id = taskId,
                                title = title.trim(),
                                description = description.trim(),
                                scheduledDate = scheduledDate,
                                scheduledTime = scheduledTime,
                                deadlineDate = if (hasDeadline) deadlineDate else null,
                                deadlineTime = if (hasDeadline) deadlineTime else null,
                                priority = priority,
                                category = category,
                                reminderEnabled = reminderEnabled,
                                reminderType = reminderType,
                                recurrence = recurrence,
                                recurrenceCustomDays = customDays.toList(),
                                checklist = checklist.toList(),
                                estimatedDurationMinutes = estimatedDurationMinutes
                            )
                            viewModel.saveTask(taskToSave) {
                                onNavigateBack()
                            }
                        },
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text("Save")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Title Input
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    if (it.isNotBlank()) titleError = null
                },
                label = { Text("Task Title *") },
                placeholder = { Text("e.g., Client conference call") },
                isError = titleError != null,
                supportingText = titleError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Description Input
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description & Notes (Optional)") },
                placeholder = { Text("Add instructions, talking points, location...") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(12.dp)
            )

            // Scheduled Date & Time Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Schedule Time",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Date picker button
                        OutlinedButton(
                            onClick = {
                                DatePickerDialog(
                                    context,
                                    { _, year, month, dayOfMonth ->
                                        scheduledDate = LocalDate.of(year, month + 1, dayOfMonth)
                                    },
                                    scheduledDate.year,
                                    scheduledDate.monthValue - 1,
                                    scheduledDate.dayOfMonth
                                ).show()
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(imageVector = Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(DateTimeUtils.formatDate(scheduledDate))
                        }

                        // Time picker button
                        OutlinedButton(
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, hourOfDay, minute ->
                                        scheduledTime = LocalTime.of(hourOfDay, minute)
                                    },
                                    scheduledTime.hour,
                                    scheduledTime.minute,
                                    false
                                ).show()
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(DateTimeUtils.formatTime(scheduledTime))
                        }
                    }
                }
            }

            // Deadline Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Set Hard Deadline",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Switch(
                            checked = hasDeadline,
                            onCheckedChange = {
                                hasDeadline = it
                                if (it && deadlineDate == null) {
                                    deadlineDate = scheduledDate
                                    deadlineTime = scheduledTime.plusHours(1)
                                }
                            }
                        )
                    }

                    if (hasDeadline) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val currentD = deadlineDate ?: scheduledDate
                                    DatePickerDialog(
                                        context,
                                        { _, year, month, dayOfMonth ->
                                            deadlineDate = LocalDate.of(year, month + 1, dayOfMonth)
                                        },
                                        currentD.year,
                                        currentD.monthValue - 1,
                                        currentD.dayOfMonth
                                    ).show()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(deadlineDate?.let { DateTimeUtils.formatDate(it) } ?: "Select Date")
                            }

                            OutlinedButton(
                                onClick = {
                                    val currentT = deadlineTime ?: scheduledTime
                                    TimePickerDialog(
                                        context,
                                        { _, hourOfDay, minute ->
                                            deadlineTime = LocalTime.of(hourOfDay, minute)
                                        },
                                        currentT.hour,
                                        currentT.minute,
                                        false
                                    ).show()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(deadlineTime?.let { DateTimeUtils.formatTime(it) } ?: "Select Time")
                            }
                        }
                    }
                }
            }

            // Task Duration Intelligence Section
            val scheduledStart = LocalDateTime.of(scheduledDate, scheduledTime)
            val deadlineStart = if (hasDeadline && deadlineDate != null && deadlineTime != null) {
                LocalDateTime.of(deadlineDate, deadlineTime)
            } else null
            val durationWarning = remember(scheduledStart, deadlineStart, estimatedDurationMinutes) {
                if (estimatedDurationMinutes != null) {
                    TaskDurationAdvisor.evaluateDurationConflict(
                        scheduledStart = scheduledStart,
                        durationMinutes = estimatedDurationMinutes!!,
                        deadline = deadlineStart,
                        otherTasks = emptyList()
                    )
                } else null
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Estimated Duration",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (estimatedDurationMinutes != null) "${estimatedDurationMinutes} mins" else "Not set",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Duration quick selection chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(15, 30, 45, 60, 90).forEach { mins ->
                            FilterChip(
                                selected = estimatedDurationMinutes == mins,
                                onClick = { estimatedDurationMinutes = mins },
                                label = { Text("${mins}m") }
                            )
                        }
                    }

                    // Duration Intelligence Conflict Warning
                    durationWarning?.let { warning ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFFEF3C7), RoundedCornerShape(10.dp))
                                .border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(10.dp))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "⚠️ ${warning.warningMessage}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF92400E),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Priority Selection
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Priority",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Priority.entries.forEach { p ->
                            val isSelected = priority == p
                            val priorityColor = when (p) {
                                Priority.LOW -> PriorityLow
                                Priority.MEDIUM -> PriorityMedium
                                Priority.HIGH -> PriorityHigh
                                Priority.URGENT -> PriorityUrgent
                            }

                            FilterChip(
                                selected = isSelected,
                                onClick = { priority = p },
                                label = { Text(p.label) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(priorityColor)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = priorityColor.copy(alpha = 0.2f),
                                    selectedLabelColor = priorityColor
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Category Selection
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Task.DEFAULT_CATEGORIES.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat) }
                            )
                        }

                        // Custom category chip
                        if (category !in Task.DEFAULT_CATEGORIES && category.isNotBlank()) {
                            FilterChip(
                                selected = true,
                                onClick = { showCustomCategoryDialog = true },
                                label = { Text(category) }
                            )
                        }

                        // Add custom category button
                        OutlinedButton(
                            onClick = { showCustomCategoryDialog = true },
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("+ Custom")
                        }
                    }
                }
            }

            // Reminder Settings & Style
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Reminder Alert",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Alert when it's time for this task",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { reminderEnabled = it }
                        )
                    }

                    if (reminderEnabled) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Reminder Style",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ReminderType.entries.forEach { type ->
                                FilterChip(
                                    selected = reminderType == type,
                                    onClick = { reminderType = type },
                                    label = { Text(type.label) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Recurrence Settings
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Repeat",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RecurrenceType.entries.forEach { rec ->
                            FilterChip(
                                selected = recurrence == rec,
                                onClick = { recurrence = rec },
                                label = { Text(rec.label) }
                            )
                        }
                    }

                    // If custom days
                    if (recurrence == RecurrenceType.CUSTOM) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Select Days:",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        val daysOfWeek = listOf("Mon" to 1, "Tue" to 2, "Wed" to 3, "Thu" to 4, "Fri" to 5, "Sat" to 6, "Sun" to 7)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            daysOfWeek.forEach { (name, dayNum) ->
                                val isDaySelected = customDays.contains(dayNum)
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(if (isDaySelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable {
                                            if (isDaySelected) customDays.remove(dayNum) else customDays.add(dayNum)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = name.take(1),
                                        color = if (isDaySelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Checklist Editor
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Checklist (${checklist.count { it.isDone }}/${checklist.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // Existing checklist items
                    checklist.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = item.isDone,
                                onCheckedChange = { checked ->
                                    checklist[index] = item.copy(isDone = checked)
                                }
                            )
                            Text(
                                text = item.text,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { checklist.removeAt(index) }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Remove",
                                    tint = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }

                    // Add new checklist item input
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newChecklistText,
                            onValueChange = { newChecklistText = it },
                            placeholder = { Text("Add subtask or checklist item...") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                if (newChecklistText.isNotBlank()) {
                                    checklist.add(ChecklistItem(text = newChecklistText.trim()))
                                    newChecklistText = ""
                                }
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = "Add Item")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }

    // Custom Category Dialog
    if (showCustomCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showCustomCategoryDialog = false },
            title = { Text("New Category") },
            text = {
                OutlinedTextField(
                    value = customCategoryText,
                    onValueChange = { customCategoryText = it },
                    placeholder = { Text("Category name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (customCategoryText.isNotBlank()) {
                            category = customCategoryText.trim()
                            showCustomCategoryDialog = false
                            customCategoryText = ""
                        }
                    }
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomCategoryDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Delete Confirmation Dialog
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Delete Task?") },
            text = { Text("Are you sure you want to delete \"$title\"? Any upcoming reminders will be cancelled.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        viewModel.deleteTask(taskId) {
                            onNavigateBack()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

