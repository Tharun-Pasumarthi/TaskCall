package com.taskcall.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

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
}

