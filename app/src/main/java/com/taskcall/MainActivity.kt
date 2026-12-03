package com.taskcall

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import com.taskcall.core.datastore.UserPreferencesRepository
import com.taskcall.core.datastore.UserSettings
import com.taskcall.core.voice.BuddyVoiceService
import com.taskcall.navigation.Screen
import com.taskcall.navigation.TaskCallNavGraph
import com.taskcall.ui.theme.TaskCallTheme
import com.taskcall.widget.WidgetPinHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    companion object {
        const val ACTION_CREATE_TASK = "com.taskcall.action.CREATE_TASK"
        const val ACTION_VIEW_TASK = "com.taskcall.action.VIEW_TASK"
        const val ACTION_PIN_WIDGET = "com.taskcall.action.PIN_WIDGET"
        const val ACTION_VOICE_ASSISTANT = "com.taskcall.action.VOICE_ASSISTANT"
        const val EXTRA_NAVIGATE_TO_TASK_ID = "extra_navigate_to_task_id"
        const val EXTRA_WIDGET_TYPE = "extra_widget_type"
        const val EXTRA_VOICE_INITIAL_TEXT = "extra_voice_initial_text"
    }

    @Inject
    lateinit var preferencesRepository: UserPreferencesRepository

    private var triggerVoiceAssistant by mutableStateOf(false)
    private var voiceInitialText by mutableStateOf<String?>(null)
    private var currentIntent by mutableStateOf<Intent?>(null)

    private val requestNotificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    private val requestAudioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startBuddyVoiceServiceIfEnabled()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        currentIntent = intent

        checkAndRequestNotificationPermission()
        checkAndRequestAudioPermission()

        setContent {
            val userSettings by preferencesRepository.userSettingsFlow.collectAsStateWithLifecycle(
                initialValue = UserSettings()
            )

            TaskCallTheme(appTheme = userSettings.theme) {
                val navController = rememberNavController()

                LaunchedEffect(currentIntent) {
                    val incoming = currentIntent
                    if (incoming != null) {
                        handleIntent(incoming, navController)
                        currentIntent = null
                    }
                }

                TaskCallNavGraph(
                    navController = navController,
                    openVoiceAssistant = triggerVoiceAssistant,
                    initialVoiceText = voiceInitialText,
                    onVoiceAssistantConsumed = {
                        triggerVoiceAssistant = false
                        voiceInitialText = null
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        currentIntent = intent
    }

    private fun handleIntent(intent: Intent?, navController: androidx.navigation.NavHostController) {
        if (intent == null) return

        if (intent.action == ACTION_VOICE_ASSISTANT) {
            voiceInitialText = intent.getStringExtra(EXTRA_VOICE_INITIAL_TEXT)
            triggerVoiceAssistant = true
            navController.navigate(Screen.Home.route) {
                popUpTo(Screen.Home.route) { inclusive = false }
                launchSingleTop = true
            }
            return
        }

        // Support both direct Intent extras and Glance widget ActionParameters
        val glanceTaskId = intent.getLongExtra("taskId", -1L)
        val directTaskId = intent.getLongExtra(EXTRA_NAVIGATE_TO_TASK_ID, -1L)
        val taskId = if (glanceTaskId != -1L) glanceTaskId else directTaskId

        if (taskId != -1L) {
            navController.navigate(Screen.TaskDetail.createRoute(taskId))
            return
        }

        val glanceAction = intent.getStringExtra("action")
        if (intent.action == ACTION_CREATE_TASK || glanceAction == ACTION_CREATE_TASK) {
            navController.navigate(Screen.TaskCreate.route)
            return
        }

        if (intent.action == ACTION_PIN_WIDGET) {
            val type = intent.getStringExtra(EXTRA_WIDGET_TYPE) ?: "agenda"
            if (type == "compact") {
                WidgetPinHelper.pinCompactWidget(this)
            } else {
                WidgetPinHelper.pinAgendaWidget(this)
            }
        }
    }

    private fun checkAndRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun checkAndRequestAudioPermission() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            startBuddyVoiceServiceIfEnabled()
        } else {
            requestAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun startBuddyVoiceServiceIfEnabled() {
        lifecycleScope.launch {
            val settings = preferencesRepository.userSettingsFlow.first()
            if (settings.buddyWakePhraseEnabled) {
                BuddyVoiceService.start(this@MainActivity)
            }
        }
    }
}
