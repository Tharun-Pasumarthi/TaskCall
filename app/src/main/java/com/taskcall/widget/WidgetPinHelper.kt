package com.taskcall.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.widget.Toast

/**
 * Utility helper to programmatically request pinning Jetpack Glance widgets
 * to the user's Android home screen launcher.
 */
object WidgetPinHelper {

    fun isPinSupported(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val appWidgetManager = context.getSystemService(AppWidgetManager::class.java) ?: return false
        return appWidgetManager.isRequestPinAppWidgetSupported
    }

    fun pinAgendaWidget(context: Context): Boolean {
        return pinWidget(context, TaskCallAgendaWidgetReceiver::class.java)
    }

    fun pinCompactWidget(context: Context): Boolean {
        return pinWidget(context, TaskCallCompactWidgetReceiver::class.java)
    }

    private fun pinWidget(context: Context, receiverClass: Class<*>): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            Toast.makeText(
                context,
                "Pinning requires Android 8.0+. Please add widget from home screen.",
                Toast.LENGTH_LONG
            ).show()
            return false
        }
        val appWidgetManager = context.getSystemService(AppWidgetManager::class.java)
        if (appWidgetManager == null || !appWidgetManager.isRequestPinAppWidgetSupported) {
            Toast.makeText(
                context,
                "Launcher does not support 1-tap pinning. Long-press home screen to add.",
                Toast.LENGTH_LONG
            ).show()
            return false
        }

        val provider = ComponentName(context, receiverClass)
        val success = appWidgetManager.requestPinAppWidget(provider, null, null)
        if (success) {
            Toast.makeText(context, "Select 'Add to Home screen' to confirm", Toast.LENGTH_SHORT).show()
        }
        return success
    }
}

