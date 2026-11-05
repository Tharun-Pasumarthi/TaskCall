package com.taskcall.core.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.taskcall.MainActivity
import com.taskcall.core.model.Task
import com.taskcall.core.util.PermissionUtils
import com.taskcall.data.repository.TaskRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmSchedulerImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val taskRepository: TaskRepository
) : AlarmScheduler {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    override fun scheduleTaskAlarm(task: Task) {
        if (alarmManager == null || !task.reminderEnabled || task.isCompleted) return

        val triggerEpochMillis = task.scheduledDateTime
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        // Don't schedule if already elapsed in the past (allow 10 seconds leeway)
        if (triggerEpochMillis < System.currentTimeMillis() - 10_000) {
            return
        }

        setAlarm(task.id, triggerEpochMillis)
    }

    override fun cancelTaskAlarm(taskId: Long) {
        if (alarmManager == null) return
        val pendingIntent = createAlarmPendingIntent(taskId)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    override fun snoozeTaskAlarm(taskId: Long, minutes: Int) {
        if (alarmManager == null) return
        val triggerEpochMillis = System.currentTimeMillis() + (minutes * 60 * 1000L)
        setAlarm(taskId, triggerEpochMillis)
    }

    override suspend fun rescheduleAllAlarms() {
        if (alarmManager == null) return
        val activeTasks = taskRepository.getAllActiveRemindersSync()
        val now = System.currentTimeMillis()

        for (task in activeTasks) {
            val triggerEpochMillis = task.scheduledDateTime
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()

            if (triggerEpochMillis >= now) {
                setAlarm(task.id, triggerEpochMillis)
            }
        }
    }

    private fun setAlarm(taskId: Long, triggerEpochMillis: Long) {
        if (alarmManager == null) return

        val pendingIntent = createAlarmPendingIntent(taskId)
        val canExact = PermissionUtils.canScheduleExactAlarms(context)

        try {
            if (canExact) {
                // Best fidelity: AlarmClockInfo displays the clock icon on the lock screen
                val showIntent = Intent(context, MainActivity::class.java).apply {
                    putExtra(MainActivity.EXTRA_NAVIGATE_TO_TASK_ID, taskId)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val showPendingIntent = PendingIntent.getActivity(
                    context,
                    taskId.toInt(),
                    showIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerEpochMillis, showPendingIntent)
                alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
            } else {
                // Fallback for when exact alarm permission is missing
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerEpochMillis,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            // Graceful fallback if exact alarm throws unexpectedly
            try {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerEpochMillis,
                    pendingIntent
                )
            } catch (fallbackException: Exception) {
                fallbackException.printStackTrace()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun createAlarmPendingIntent(taskId: Long): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_REMINDER
            putExtra(AlarmReceiver.EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

