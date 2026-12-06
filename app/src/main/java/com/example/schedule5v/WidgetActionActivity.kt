package com.example.schedule5v

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.os.Bundle

class WidgetActionActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val widgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        val mode = intent.getStringExtra(ScheduleWidgetProvider.EXTRA_ACTION_MODE)

        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            when (mode) {
                ScheduleWidgetProvider.MODE_CYCLE_DAY -> {
                    ScheduleWidgetProvider.cycleDay(this, widgetId)
                }
                ScheduleWidgetProvider.MODE_REFRESH_TODAY -> {
                    ScheduleWidgetProvider.resetToToday(this, widgetId)
                }
            }
        }

        finish()
    }
}
