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
import java.time.LocalTime

class TaskCallCompactWidget : GlanceAppWidget() {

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
        val now = LocalTime.now()
        val nextTasks = repository.getNextUpcomingTasksSync(today, now)
        val mainActivityComponent = ComponentName(context, MainActivity::class.java)

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(Color(0xFF1E293B))
                    .cornerRadius(18.dp)
                    .padding(12.dp)
                    .clickable(actionStartActivity(mainActivityComponent))
            ) {
                // Header: App name / Date + Add button
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = "TaskCall",
                            style = TextStyle(
                                color = androidx.glance.unit.ColorProvider(Color(0xFF38BDF8)),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = DateTimeUtils.formatDayOfWeek(today),
                            style = TextStyle(
                                color = androidx.glance.unit.ColorProvider(Color(0xFF94A3B8)),
                                fontSize = 11.sp
                            )
                        )
                    }

                    // Quick Add button
                    Box(
                        modifier = GlanceModifier
                            .size(28.dp)
                            .background(Color(0xFF0284C7))
                            .cornerRadius(14.dp)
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
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.height(8.dp))

                if (nextTasks.isEmpty()) {
                    Box(
                        modifier = GlanceModifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No upcoming tasks\nTap + to add one",
                            style = TextStyle(
                                color = androidx.glance.unit.ColorProvider(Color(0xFF64748B)),
                                fontSize = 12.sp
                            )
                        )
                    }
                } else {
                    for (task in nextTasks.take(2)) {
                        CompactTaskRow(mainActivityComponent = mainActivityComponent, task = task)
                        Spacer(modifier = GlanceModifier.height(6.dp))
                    }
                }
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun CompactTaskRow(mainActivityComponent: ComponentName, task: Task) {
        val priorityColor = when (task.priority) {
            Priority.URGENT -> Color(0xFFEF4444)
            Priority.HIGH -> Color(0xFFF97316)
            Priority.MEDIUM -> Color(0xFF3B82F6)
            Priority.LOW -> Color(0xFF10B981)
        }

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(Color(0xFF334155))
                .cornerRadius(10.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Interactive 1-Tap Toggle Checkbox with generous touch target
            Box(
                modifier = GlanceModifier
                    .size(32.dp)
                    .clickable(
                        actionRunCallback<ToggleTaskActionCallback>(
                            actionParametersOf(ToggleTaskActionCallback.taskIdKey to task.id)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = GlanceModifier
                        .size(18.dp)
                        .background(if (task.isCompleted) Color(0xFF10B981) else Color(0xFF1E293B))
                        .cornerRadius(9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (task.isCompleted) {
                        Text(
                            text = "✓",
                            style = TextStyle(
                                color = androidx.glance.unit.ColorProvider(Color.White),
                                fontSize = 11.sp,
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
                    .height(22.dp)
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
                        color = androidx.glance.unit.ColorProvider(Color.White),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
                Text(
                    text = "${DateTimeUtils.formatTime(task.scheduledTime)} • ${task.category}",
                    style = TextStyle(
                        color = androidx.glance.unit.ColorProvider(Color(0xFF94A3B8)),
                        fontSize = 10.sp
                    )
                )
            }
        }
    }
}
