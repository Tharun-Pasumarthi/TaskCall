package com.taskcall.core.voice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.taskcall.MainActivity
import com.taskcall.R
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale

@AndroidEntryPoint
class BuddyVoiceService : Service() {

    companion object {
        const val CHANNEL_ID = "taskcall_buddy_channel"
        const val ALERT_CHANNEL_ID = "taskcall_buddy_alert_channel"
        const val NOTIFICATION_ID = 2001
        const val ALERT_NOTIFICATION_ID = 2002

        const val ACTION_START_LISTENING = "com.taskcall.action.START_BUDDY"
        const val ACTION_STOP_LISTENING = "com.taskcall.action.STOP_BUDDY"
        const val ACTION_PAUSE_LISTENING = "com.taskcall.action.PAUSE_BUDDY"
        const val ACTION_RESUME_LISTENING = "com.taskcall.action.RESUME_BUDDY"

        fun start(context: Context) {
            val intent = Intent(context, BuddyVoiceService::class.java).apply {
                action = ACTION_START_LISTENING
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, BuddyVoiceService::class.java).apply {
                action = ACTION_STOP_LISTENING
            }
            try {
                context.stopService(intent)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        fun pause(context: Context) {
            val intent = Intent(context, BuddyVoiceService::class.java).apply {
                action = ACTION_PAUSE_LISTENING
            }
            try {
                context.startService(intent)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        fun resume(context: Context) {
            val intent = Intent(context, BuddyVoiceService::class.java).apply {
                action = ACTION_RESUME_LISTENING
            }
            try {
                context.startService(intent)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private var speechRecognizer: SpeechRecognizer? = null
    private var isPaused = false
    private var isDestroyed = false
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_LISTENING -> {
                isDestroyed = true
                BuddyVoiceState.updateListening(false)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PAUSE_LISTENING -> {
                isPaused = true
                BuddyVoiceState.updateListening(false)
                safeStopSpeechRecognizer()
                updateNotification("Buddy Hearing Paused", "Tap to resume voice wakeup")
                return START_STICKY
            }
            ACTION_RESUME_LISTENING -> {
                isPaused = false
                updateNotification("Buddy Voice Active", "Listening for \"Hey, Buddy!\"")
                initSpeechRecognizer()
                return START_STICKY
            }
        }

        val notification = buildForegroundNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        isPaused = false
        isDestroyed = false
        initSpeechRecognizer()

        return START_STICKY
    }

    private fun initSpeechRecognizer() {
        if (isPaused || isDestroyed) return
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return
        if (androidx.core.content.ContextCompat.checkSelfPermission(
                this,
                android.Manifest.permission.RECORD_AUDIO
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        mainHandler.post {
            try {
                safeStopSpeechRecognizer()
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            BuddyVoiceState.updateListening(true)
                        }

                        override fun onBeginningOfSpeech() {
                            BuddyVoiceState.updateHearingSound(true)
                        }

                        override fun onRmsChanged(rmsdB: Float) {
                            if (rmsdB > 2.5f) {
                                BuddyVoiceState.updateHearingSound(true, rmsdB)
                            }
                        }

                        override fun onBufferReceived(buffer: ByteArray?) {}

                        override fun onEndOfSpeech() {
                            BuddyVoiceState.updateHearingSound(false)
                        }

                        override fun onError(error: Int) {
                            BuddyVoiceState.updateHearingSound(false)
                            if (isPaused || isDestroyed) return

                            // Error 7 (NO_MATCH) or 6 (SPEECH_TIMEOUT) are normal silence timeouts
                            val restartDelayMs = when (error) {
                                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> 1600L
                                SpeechRecognizer.ERROR_NO_MATCH,
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> 600L
                                else -> 1000L
                            }
                            restartListening(restartDelayMs)
                        }

                        override fun onResults(results: Bundle?) {
                            BuddyVoiceState.updateHearingSound(false)
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            matches?.forEach { text ->
                                val lower = text.lowercase(Locale.ROOT)
                                if (lower.contains("buddy") || lower.contains("hey buddy")) {
                                    handleWakePhraseDetected(text)
                                    return
                                }
                            }
                            if (!isPaused && !isDestroyed) {
                                restartListening(600L)
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) {
                            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            val partial = matches?.firstOrNull() ?: ""
                            if (partial.isNotBlank()) {
                                BuddyVoiceState.updateHeardText(partial)
                                val lower = partial.lowercase(Locale.ROOT)
                                if (lower.contains("hey buddy") || lower.contains("buddy")) {
                                    handleWakePhraseDetected(partial)
                                }
                            }
                        }

                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })
                }
                startListeningInternal()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun startListeningInternal() {
        if (isPaused || isDestroyed) return
        if (androidx.core.content.ContextCompat.checkSelfPermission(
                this,
                android.Manifest.permission.RECORD_AUDIO
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            // Fix: pass String language tag, NOT Locale object
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
        }
        try {
            speechRecognizer?.startListening(recognizerIntent)
            BuddyVoiceState.updateListening(true)
        } catch (e: Exception) {
            e.printStackTrace()
            restartListening(1200L)
        }
    }

    private fun restartListening(delayMs: Long) {
        if (isPaused || isDestroyed) return
        mainHandler.removeCallbacksAndMessages(null)
        mainHandler.postDelayed({
            try {
                if (!isPaused && !isDestroyed) {
                    safeStopSpeechRecognizer()
                    initSpeechRecognizer()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, delayMs)
    }

    private fun safeStopSpeechRecognizer() {
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            speechRecognizer = null
        }
    }

    private fun handleWakePhraseDetected(spokenText: String) {
        // 1. Tactile haptic feedback
        try {
            val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(130, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(130)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 2. Chime sound
        try {
            val toneGen = android.media.ToneGenerator(android.media.AudioManager.STREAM_NOTIFICATION, 80)
            toneGen.startTone(android.media.ToneGenerator.TONE_PROP_BEEP, 120)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 3. Post immediate Heads-up Alert Notification
        showWakeAlertNotification(spokenText)

        // 4. Launch or bring TaskCall to foreground
        launchVoiceAssistant(spokenText)
    }

    private fun launchVoiceAssistant(spokenText: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            action = MainActivity.ACTION_VOICE_ASSISTANT
            putExtra(MainActivity.EXTRA_VOICE_INITIAL_TEXT, spokenText)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        try {
            startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun showWakeAlertNotification(spokenText: String) {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            action = MainActivity.ACTION_VOICE_ASSISTANT
            putExtra(MainActivity.EXTRA_VOICE_INITIAL_TEXT, spokenText)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            202,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cleanSpoken = spokenText.replace(Regex("(?i)hey buddy|buddy"), "").trim()
        val promptText = if (cleanSpoken.isNotBlank()) {
            "Heard: \"$cleanSpoken\" — Tap to review & confirm task"
        } else {
            "Say your task now (e.g. \"Remind me at 7 PM to call mom\")"
        }

        val alertNotification = NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("🎙️ Buddy Heard You!")
            .setContentText(promptText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(promptText))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setFullScreenIntent(pendingIntent, false)
            .build()

        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(ALERT_NOTIFICATION_ID, alertNotification)
    }

    private fun buildForegroundNotification(): Notification {
        return buildNotification("Buddy Voice Active", "Listening for \"Hey, Buddy!\" · Tap to speak")
    }

    private fun updateNotification(title: String, text: String) {
        val notification = buildNotification(title, text)
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun buildNotification(title: String, text: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            action = MainActivity.ACTION_VOICE_ASSISTANT
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            201,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSubText("Buddy Voice Engine")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)

            // Low priority ongoing channel for listening status
            val statusChannel = NotificationChannel(
                CHANNEL_ID,
                "Buddy Voice Wakeup",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Background wake phrase detection for 'Hey, Buddy!'"
                setShowBadge(false)
            }
            manager.createNotificationChannel(statusChannel)

            // High priority alert channel for when Buddy is triggered
            val alertChannel = NotificationChannel(
                ALERT_CHANNEL_ID,
                "Buddy Wakeup Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Heads-up alerts when 'Hey, Buddy!' is detected"
                enableVibration(true)
                setShowBadge(true)
            }
            manager.createNotificationChannel(alertChannel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        isDestroyed = true
        BuddyVoiceState.updateListening(false)
        safeStopSpeechRecognizer()
        mainHandler.removeCallbacksAndMessages(null)
    }
}
