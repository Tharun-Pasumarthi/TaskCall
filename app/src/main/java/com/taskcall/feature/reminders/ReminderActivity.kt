package com.taskcall.feature.reminders

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taskcall.MainActivity
import com.taskcall.ui.theme.TaskCallTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ReminderActivity : ComponentActivity() {

    companion object {
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_IS_PREVIEW = "extra_is_preview"
    }

    private val viewModel: ReminderViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupLockscreenFlags()

        val isPreview = intent.getBooleanExtra(EXTRA_IS_PREVIEW, false)
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)

        if (taskId == -1L && !isPreview) {
            finish()
            return
        }

        if (isPreview || taskId == -99L) {
            viewModel.loadPreview()
        } else {
            viewModel.loadTask(taskId)
        }

        setContent {
            TaskCallTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                when (val state = uiState) {
                    is ReminderUiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    is ReminderUiState.Success -> {
                        ReminderScreen(
                            task = state.task,
                            userSettings = state.settings,
                            isPreview = state.isPreview,
                            onAnswer = {
                                viewModel.answerTask(state.task.id)
                                if (!state.isPreview) {
                                    val mainIntent = Intent(this@ReminderActivity, MainActivity::class.java).apply {
                                        putExtra(MainActivity.EXTRA_NAVIGATE_TO_TASK_ID, state.task.id)
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                    }
                                    startActivity(mainIntent)
                                }
                                finish()
                            },
                            onComplete = {
                                viewModel.completeTask(state.task.id) {
                                    finish()
                                }
                            },
                            onSnooze = { minutes ->
                                viewModel.snoozeTask(state.task.id, minutes) {
                                    finish()
                                }
                            },
                            onDismiss = {
                                viewModel.dismissTask(state.task.id) {
                                    finish()
                                }
                            }
                        )
                    }
                    is ReminderUiState.Closed -> {
                        finish()
                    }
                }
            }
        }
    }

    private fun setupLockscreenFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            keyguardManager?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}
