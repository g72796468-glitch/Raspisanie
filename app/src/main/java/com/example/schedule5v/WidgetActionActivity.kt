package com.example.schedule5v

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Bundle

class WidgetActionActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences(ScheduleWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
        val current = prefs.getString(
            ScheduleWidgetProvider.KEY_WIDGET_MODE,
            ScheduleWidgetProvider.MODE_SCHEDULE
        ) ?: ScheduleWidgetProvider.MODE_SCHEDULE

        val nextMode = if (current == ScheduleWidgetProvider.MODE_SCHEDULE) {
            ScheduleWidgetProvider.MODE_DEPARTURE
        } else {
            ScheduleWidgetProvider.MODE_SCHEDULE
        }

        prefs.edit().putString(ScheduleWidgetProvider.KEY_WIDGET_MODE, nextMode).apply()

        val manager = AppWidgetManager.getInstance(this)
        val component = ComponentName(this, ScheduleWidgetProvider::class.java)
        val ids = manager.getAppWidgetIds(component)
        for (id in ids) {
            ScheduleWidgetProvider.updateAppWidget(this, manager, id)
        }

        finish()
    }
}
