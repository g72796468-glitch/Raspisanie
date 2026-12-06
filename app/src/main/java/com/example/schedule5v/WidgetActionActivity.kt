package com.example.schedule5v

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Bundle

class WidgetActionActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val action = intent?.getStringExtra(EXTRA_ACTION_MODE) ?: MODE_CYCLE_DAY
        when (action) {
            MODE_CYCLE_DAY -> cycleDay(this)
            MODE_REFRESH_TODAY -> resetToToday(this)
            MODE_TOGGLE_WIDGET_MODE -> toggleWidgetMode(this)
            else -> cycleDay(this)
        }

        val manager = AppWidgetManager.getInstance(this)
        val component = ComponentName(this, ScheduleWidgetProvider::class.java)
        val ids = manager.getAppWidgetIds(component)
        for (id in ids) {
            ScheduleWidgetProvider.updateAppWidget(this, manager, id)
        }

        finish()
    }

    companion object {
        const val EXTRA_ACTION_MODE = "extra_action_mode"
        const val MODE_CYCLE_DAY = "mode_cycle_day"
        const val MODE_REFRESH_TODAY = "mode_refresh_today"
        const val MODE_TOGGLE_WIDGET_MODE = "mode_toggle_widget_mode"

        fun cycleDay(context: Context) {
            val prefs = context.getSharedPreferences(
                ScheduleWidgetProvider.PREFS_NAME,
                Context.MODE_PRIVATE
            )
            val currentDay = prefs.getInt(ScheduleWidgetProvider.KEY_SELECTED_DAY, 1)
            val nextDay = if (currentDay !in 1..7 || currentDay >= 7) 1 else currentDay + 1
            prefs.edit().putInt(ScheduleWidgetProvider.KEY_SELECTED_DAY, nextDay).apply()
        }

        fun resetToToday(context: Context) {
            val prefs = context.getSharedPreferences(
                ScheduleWidgetProvider.PREFS_NAME,
                Context.MODE_PRIVATE
            )
            prefs.edit().putInt(ScheduleWidgetProvider.KEY_SELECTED_DAY, 0).apply()
        }

        fun toggleWidgetMode(context: Context) {
            val prefs = context.getSharedPreferences(
                ScheduleWidgetProvider.PREFS_NAME,
                Context.MODE_PRIVATE
            )
            val current = prefs.getString(
                ScheduleWidgetProvider.KEY_WIDGET_MODE,
                ScheduleWidgetProvider.MODE_SCHEDULE
            ) ?: ScheduleWidgetProvider.MODE_SCHEDULE

            val next = if (current == ScheduleWidgetProvider.MODE_SCHEDULE) {
                ScheduleWidgetProvider.MODE_DEPARTURE
            } else {
                ScheduleWidgetProvider.MODE_SCHEDULE
            }
            prefs.edit().putString(ScheduleWidgetProvider.KEY_WIDGET_MODE, next).apply()
        }
    }
}
