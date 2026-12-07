package com.example.schedule5v

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle

class WidgetActionActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences(ScheduleWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
        when (intent?.action) {
            ScheduleWidgetProvider.ACTION_CYCLE_DAY -> {
                val nextOffset = (prefs.getInt(ScheduleWidgetProvider.KEY_DAY_OFFSET, 0) + 1) % 7
                prefs.edit().putInt(ScheduleWidgetProvider.KEY_DAY_OFFSET, nextOffset).apply()
                ScheduleWidgetProvider.refreshAll(this)
            }
            ScheduleWidgetProvider.ACTION_TOGGLE_MODE -> {
                val showHw = ScheduleWidgetProvider.readBooleanPref(
                    prefs,
                    ScheduleWidgetProvider.KEY_SHOW_HW,
                    false
                )
                prefs.edit().putBoolean(ScheduleWidgetProvider.KEY_SHOW_HW, !showHw).apply()
                ScheduleWidgetProvider.refreshAll(this)
            }
            else -> {
                startActivity(Intent(this, MainActivity::class.java))
            }
        }
        finish()
    }
}
