package com.taskcall.widget

import android.content.ComponentName
import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.taskcall.MainActivity
import com.taskcall.core.model.Priority
import com.taskcall.core.model.Task
import com.taskcall.core.util.DateTimeUtils
import dagger.hilt.android.EntryPointAccessors
import java.time.LocalDate

class TaskCallAgendaWidget : GlanceAppWidget() {

    companion object {
        val actionKey = ActionParameters.Key<String>("action")
        val taskIdKey = ActionParameters.Key<Long>("taskId")
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java
        )
        val repository = entryPoint.taskRepository()

        val today = LocalDate.now()
        val todayTasks = repository.getTasksForDateSync(today)
        val mainActivityComponent = ComponentName(context, MainActivity::class.java)

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(Color(0xFF0F172A))
                    .cornerRadius(18.dp)
                    .padding(14.dp)
            ) {
                // Header
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .clickable(actionStartActivity(mainActivityComponent)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = "Daily Agenda",
                            style = TextStyle(
                                color = androidx.glance.unit.ColorProvider(Color(0xFF38BDF8)),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "${DateTimeUtils.formatDate(today)} • ${todayTasks.count { !it.isCompleted }} pending",
                            style = TextStyle(
                                color = androidx.glance.unit.ColorProvider(Color(0xFF94A3B8)),
                                fontSize = 11.sp
                            )
                        )
                    }

                    // Add Button
                    Box(
                        modifier = GlanceModifier
                            .size(32.dp)
                            .background(Color(0xFF0284C7))
                            .cornerRadius(16.dp)
                            .clickable(
                                actionStartActivity(
                                    mainActivityComponent,
                                    actionParametersOf(actionKey to MainActivity.ACTION_CREATE_TASK)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+",
                            style = TextStyle(
                                color = androidx.glance.unit.ColorProvider(Color.White),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.height(10.dp))

                if (todayTasks.isEmpty()) {
                    Box(
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .clickable(
                                actionStartActivity(
                                    mainActivityComponent,
                                    actionParametersOf(actionKey to MainActivity.ACTION_CREATE_TASK)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No tasks for today\nTap + to schedule a task",
                            style = TextStyle(
                                color = androidx.glance.unit.ColorProvider(Color(0xFF64748B)),
                                fontSize = 13.sp
                            )
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = GlanceModifier.fillMaxSize()
                    ) {
                        items(todayTasks) { task ->
                            AgendaTaskItem(mainActivityComponent = mainActivityComponent, task = task)
                            Spacer(modifier = GlanceModifier.height(6.dp))
                        }
                    }
                }
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun AgendaTaskItem(mainActivityComponent: ComponentName, task: Task) {
        val priorityColor = when (task.priority) {
            Priority.URGENT -> Color(0xFFEF4444)
            Priority.HIGH -> Color(0xFFF97316)
            Priority.MEDIUM -> Color(0xFF3B82F6)
            Priority.LOW -> Color(0xFF10B981)
        }

        val bgColor = if (task.isCompleted) Color(0xFF1E293B).copy(alpha = 0.5f) else Color(0xFF1E293B)
        val titleColor = if (task.isCompleted) Color(0xFF64748B) else Color.White

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(bgColor)
                .cornerRadius(10.dp)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Interactive 1-Tap Toggle Checkbox with generous touch target
            Box(
                modifier = GlanceModifier
                    .size(36.dp)
                    .clickable(
                        actionRunCallback<ToggleTaskActionCallback>(
                            actionParametersOf(ToggleTaskActionCallback.taskIdKey to task.id)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = GlanceModifier
                        .size(20.dp)
                        .background(if (task.isCompleted) Color(0xFF10B981) else Color(0xFF334155))
                        .cornerRadius(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (task.isCompleted) {
                        Text(
                            text = "✓",
                            style = TextStyle(
                                color = androidx.glance.unit.ColorProvider(Color.White),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            Spacer(modifier = GlanceModifier.width(4.dp))

            // Priority stripe
            Box(
                modifier = GlanceModifier
                    .width(3.dp)
                    .height(20.dp)
                    .background(priorityColor)
                    .cornerRadius(2.dp)
            ) {}

            Spacer(modifier = GlanceModifier.width(8.dp))

            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(
                        actionStartActivity(
                            mainActivityComponent,
                            actionParametersOf(taskIdKey to task.id)
                        )
                    )
            ) {
                Text(
                    text = task.title,
                    maxLines = 1,
                    style = TextStyle(
                        color = androidx.glance.unit.ColorProvider(titleColor),
                        fontSize = 13.sp,
                        fontWeight = if (task.isCompleted) FontWeight.Normal else FontWeight.Medium
                    )
                )
                Text(
                    text = "${DateTimeUtils.formatTime(task.scheduledTime)} • ${task.category}${if (task.isCompleted) " • Completed" else ""}",
                    style = TextStyle(
                        color = androidx.glance.unit.ColorProvider(Color(0xFF94A3B8)),
                        fontSize = 11.sp
                    )
                )
            }
        }
    }
}
