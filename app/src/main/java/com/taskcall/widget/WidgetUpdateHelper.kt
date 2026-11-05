package com.taskcall.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Enterprise-grade high-performance widget synchronization helper.
 * Triggers non-blocking instant state refreshes to both Compact and Agenda Glance widgets.
 */
@Singleton
class WidgetUpdateHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun updateAllWidgets() {
        try {
            TaskCallCompactWidget().updateAll(context)
            TaskCallAgendaWidget().updateAll(context)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun triggerFastSync() {
        CoroutineScope(Dispatchers.Default).launch {
            updateAllWidgets()
        }
    }
}
