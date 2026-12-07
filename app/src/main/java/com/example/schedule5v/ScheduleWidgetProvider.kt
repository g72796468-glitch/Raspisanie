package com.example.schedule5v

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import java.util.Calendar

class ScheduleWidgetProvider : AppWidgetProvider() {

    data class WidgetLesson(
        val number: Int,
        val subject: String,
        val startMinutes: Int,
        val endMinutes: Int
    )

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
        scheduleMinuteTick(context)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        scheduleMinuteTick(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        cancelMinuteTick(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_CYCLE_DAY -> {
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val now = Calendar.getInstance()
                val todayDay = mapCalendarDayToSchoolDay(now.get(Calendar.DAY_OF_WEEK))
                val savedDay = prefs.getInt(KEY_SELECTED_DAY, 0)
                val currentDay = if (savedDay in 1..7) savedDay else todayDay
                val nextDay = if (currentDay >= 7) 1 else currentDay + 1
                prefs.edit().putInt(KEY_SELECTED_DAY, nextDay).apply()
                refreshAllWidgets(context)
                scheduleMinuteTick(context)
            }
            ACTION_TOGGLE_MODE -> {
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val currentMode = prefs.getString(KEY_WIDGET_MODE, MODE_SCHEDULE) ?: MODE_SCHEDULE
                val nextMode = if (currentMode == MODE_SCHEDULE) MODE_DEPARTURE else MODE_SCHEDULE
                prefs.edit().putString(KEY_WIDGET_MODE, nextMode).apply()
                refreshAllWidgets(context)
                scheduleMinuteTick(context)
            }
            ACTION_MINUTE_TICK,
            Intent.ACTION_TIME_TICK,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_DATE_CHANGED -> {
                refreshAllWidgets(context)
                scheduleMinuteTick(context)
            }
        }
    }

    companion object {
        const val PREFS_NAME = "schedule_5v_prefs"
        const val KEY_WIDGET_MODE = "widget_mode"
        const val KEY_SELECTED_DAY = "selected_day" // 0 = сегодня, 1..7 = Понедельник..Воскресенье
        const val KEY_DEPARTURE_ENABLED = "departure_0740_enabled"
        const val MODE_SCHEDULE = "schedule"
        const val MODE_DEPARTURE = "departure"
        const val DEPARTURE_MINUTES = 7 * 60 + 40 // 07:40
        const val ACTION_MINUTE_TICK = "com.example.schedule5v.ACTION_MINUTE_TICK"
        const val ACTION_CYCLE_DAY = "com.example.schedule5v.ACTION_CYCLE_DAY"
        const val ACTION_TOGGLE_MODE = "com.example.schedule5v.ACTION_TOGGLE_MODE"

        private val dayFullNames = mapOf(
            1 to "Понедельник",
            2 to "Вторник",
            3 to "Среда",
            4 to "Четверг",
            5 to "Пятница",
            6 to "Суббота",
            7 to "Воскресенье"
        )

        private val lessonsByDay: Map<Int, List<WidgetLesson>> = mapOf(
            1 to listOf(
                WidgetLesson(1, "Русский язык (41к)", 8 * 60, 8 * 60 + 40),
                WidgetLesson(2, "Классный час", 9 * 60, 9 * 60 + 40),
                WidgetLesson(3, "История (79к)", 10 * 60, 10 * 60 + 40),
                WidgetLesson(4, "Литература (41к)", 11 * 60, 11 * 60 + 40),
                WidgetLesson(5, "ИЗО (75к)", 12 * 60, 12 * 60 + 40),
                WidgetLesson(6, "Физкультура (18к)", 12 * 60 + 50, 13 * 60 + 30),
                WidgetLesson(7, "Биология (50к)", 13 * 60 + 40, 14 * 60 + 20)
            ),
            2 to listOf(
                WidgetLesson(1, "Русский язык (41к)", 8 * 60, 8 * 60 + 40),
                WidgetLesson(2, "История (79к)", 9 * 60, 9 * 60 + 40),
                WidgetLesson(3, "Русский язык (41к)", 10 * 60, 10 * 60 + 40),
                WidgetLesson(4, "Английский язык (63к)", 11 * 60, 11 * 60 + 40),
                WidgetLesson(5, "Информатика (74к)", 12 * 60, 12 * 60 + 40),
                WidgetLesson(6, "Математика (49к)", 12 * 60 + 50, 13 * 60 + 30)
            ),
            3 to listOf(
                WidgetLesson(1, "Математика (49к)", 8 * 60, 8 * 60 + 40),
                WidgetLesson(2, "География (51к)", 9 * 60, 9 * 60 + 40),
                WidgetLesson(3, "Технология (27к)", 10 * 60, 10 * 60 + 40),
                WidgetLesson(4, "Технология (27к)", 11 * 60, 11 * 60 + 40),
                WidgetLesson(5, "История (79к)", 12 * 60, 12 * 60 + 40),
                WidgetLesson(6, "Литература (41к)", 12 * 60 + 50, 13 * 60 + 30)
            ),
            4 to listOf(
                WidgetLesson(1, "Литература (41к)", 8 * 60, 8 * 60 + 40),
                WidgetLesson(2, "Английский язык (63к)", 9 * 60, 9 * 60 + 40),
                WidgetLesson(3, "Русский язык (41к)", 10 * 60, 10 * 60 + 40),
                WidgetLesson(4, "Музыка (22к)", 11 * 60, 11 * 60 + 40),
                WidgetLesson(5, "Математика (49к)", 12 * 60, 12 * 60 + 40)
            ),
            5 to listOf(
                WidgetLesson(1, "Наглядная геометрия (75к)", 8 * 60, 8 * 60 + 40),
                WidgetLesson(2, "Английский язык (63к)", 9 * 60, 9 * 60 + 40),
                WidgetLesson(3, "Математика (49к)", 10 * 60, 10 * 60 + 40),
                WidgetLesson(4, "Математика (49к)", 11 * 60, 11 * 60 + 40),
                WidgetLesson(5, "Русский язык (41к)", 12 * 60, 12 * 60 + 40),
                WidgetLesson(6, "Физкультура (18к)", 12 * 60 + 50, 13 * 60 + 30)
            ),
            6 to emptyList(),
            7 to emptyList()
        )

        private fun refreshAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, ScheduleWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            for (id in ids) {
                updateAppWidget(context, manager, id)
            }
        }

        private fun mapCalendarDayToSchoolDay(calendarDay: Int): Int {
            return when (calendarDay) {
                Calendar.MONDAY -> 1
                Calendar.TUESDAY -> 2
                Calendar.WEDNESDAY -> 3
                Calendar.THURSDAY -> 4
                Calendar.FRIDAY -> 5
                Calendar.SATURDAY -> 6
                Calendar.SUNDAY -> 7
