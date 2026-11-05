package com.taskcall.core.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderPlayer @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null

    init {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    @Synchronized
    fun startAlert(
        soundEnabled: Boolean = true,
        vibrationEnabled: Boolean = true,
        vibrationPattern: String = "heartbeat",
        ringtonePreset: String = "classic"
    ) {
        stopAlert()

        if (soundEnabled) {
            try {
                val soundType = when (ringtonePreset.lowercase()) {
                    "urgent", "urgent_chime" -> RingtoneManager.TYPE_ALARM
                    "zen", "gentle" -> RingtoneManager.TYPE_NOTIFICATION
                    else -> RingtoneManager.TYPE_RINGTONE
                }

                val alarmUri: Uri = RingtoneManager.getDefaultUri(soundType)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

                ringtone = RingtoneManager.getRingtone(context, alarmUri).apply {
                    audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        isLooping = true
                    }
                    play()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        if (vibrationEnabled && vibrator?.hasVibrator() == true) {
            try {
                val pattern = when (vibrationPattern.lowercase()) {
                    "urgent" -> longArrayOf(0, 400, 200, 400, 200, 400, 600)
                    "continuous" -> longArrayOf(0, 1000, 600, 1000, 600)
                    "gentle" -> longArrayOf(0, 300, 1200, 300, 1200)
                    else -> longArrayOf(0, 200, 150, 200, 900) // heartbeat
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val effect = VibrationEffect.createWaveform(pattern, 1) // repeat from index 1
                    vibrator?.vibrate(effect)
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(pattern, 1)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    @Synchronized
    fun stopAlert() {
        try {
            ringtone?.let {
                if (it.isPlaying) {
                    it.stop()
                }
            }
            ringtone = null
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            vibrator?.cancel()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
