package com.example.schedule5v

import android.content.Context

object ScheduleNotifier {
    fun notifyScheduleUpdated(context: Context) {
        ScheduleWidgetProvider.refreshAll(context)
    }
}
