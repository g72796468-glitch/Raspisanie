package com.example.schedule5v

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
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
        scheduleMinuteTick(context)
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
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
        if (intent.action == ACTION_MINUTE_TICK) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, ScheduleWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            for (id in ids) {
                updateAppWidget(context, manager, id)
            }
            scheduleMinuteTick(context)
        }
    }

    companion object {
        const val PREFS_NAME = "schedule_5v_prefs"
        const val KEY_WIDGET_MODE = "widget_mode"
        const val KEY_SELECTED_DAY = "selected_day" // 0 = сегодня, 1..7 = Пн..Вс
        const val KEY_DEPARTURE_ENABLED = "departure_0740_enabled"
        const val MODE_SCHEDULE = "schedule"
        const val MODE_DEPARTURE = "departure"
        const val DEPARTURE_MINUTES = 7 * 60 + 40 // 07:40
        const val ACTION_MINUTE_TICK = "com.example.schedule5v.ACTION_MINUTE_TICK"

        private val dayShortNames = mapOf(
            1 to "ПН",
            2 to "ВТ",
            3 to "СР",
            4 to "ЧТ",
            5 to "ПТ",
            6 to "СБ",
            7 to "ВС"
        )

        private val lessonsByDay: Map<Int, List<WidgetLesson>> = mapOf(
            1 to listOf(
                WidgetLesson(1, "РУСС (41к)", 8 * 60, 8 * 60 + 40),
                WidgetLesson(2, "КЛ.Ч", 9 * 60, 9 * 60 + 40),
                WidgetLesson(3, "ИСТ", 10 * 60, 10 * 60 + 40),
                WidgetLesson(4, "ЛИТЕР", 11 * 60, 11 * 60 + 40),
                WidgetLesson(5, "ИЗО", 12 * 60, 12 * 60 + 40),
                WidgetLesson(6, "ФИЗ", 12 * 60 + 50, 13 * 60 + 30),
                WidgetLesson(7, "БИОЛ (50к)", 13 * 60 + 40, 14 * 60 + 20)
            ),
            2 to listOf(
                WidgetLesson(1, "РУСС (41к)", 8 * 60, 8 * 60 + 40),
                WidgetLesson(2, "ИСТОР (79к)", 9 * 60, 9 * 60 + 40),
                WidgetLesson(3, "РУСС (41к)", 10 * 60, 10 * 60 + 40),
                WidgetLesson(4, "АНГЛ (63к)", 11 * 60, 11 * 60 + 40),
                WidgetLesson(5, "ИНФОР (74к)", 12 * 60, 12 * 60 + 40),
                WidgetLesson(6, "МАТЕМ (49к)", 12 * 60 + 50, 13 * 60 + 30)
            ),
            3 to listOf(
                WidgetLesson(1, "МАТЕМ (49к)", 8 * 60, 8 * 60 + 40),
                WidgetLesson(2, "ГЕОГР (51к)", 9 * 60, 9 * 60 + 40),
                WidgetLesson(3, "ТРУД (27к)", 10 * 60, 10 * 60 + 40),
                WidgetLesson(4, "ТРУД (27к)", 11 * 60, 11 * 60 + 40),
                WidgetLesson(5, "ИСТО (79к)", 12 * 60, 12 * 60 + 40),
                WidgetLesson(6, "ЛИТЕР (41к)", 12 * 60 + 50, 13 * 60 + 30)
            ),
            4 to listOf(
                WidgetLesson(1, "ЛИТЕР (41к)", 8 * 60, 8 * 60 + 40),
                WidgetLesson(2, "АНГЛ (63к)", 9 * 60, 9 * 60 + 40),
                WidgetLesson(3, "РУСС (41к)", 10 * 60, 10 * 60 + 40),
                WidgetLesson(4, "МУЗ (22к)", 11 * 60, 11 * 60 + 40),
                WidgetLesson(5, "МАТЕМ (49к)", 12 * 60, 12 * 60 + 40)
            ),
            5 to listOf(
                WidgetLesson(1, "НАГ.ГЕОМ (75к)", 8 * 60, 8 * 60 + 40),
                WidgetLesson(2, "АНГЛ", 9 * 60, 9 * 60 + 40),
                WidgetLesson(3, "МАТЕМ (49к)", 10 * 60, 10 * 60 + 40),
                WidgetLesson(4, "МАТЕМ (49к)", 11 * 60, 11 * 60 + 40),
                WidgetLesson(5, "РУСС (41к)", 12 * 60, 12 * 60 + 40),
                WidgetLesson(6, "ФИЗ", 12 * 60 + 50, 13 * 60 + 30)
            ),
            6 to emptyList(),
            7 to emptyList()
        )

        fun scheduleMinuteTick(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, ScheduleWidgetProvider::class.java).apply {
                action = ACTION_MINUTE_TICK
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                9001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val triggerAt = System.currentTimeMillis() + 60_000L
            alarmManager.set(AlarmManager.RTC, triggerAt, pendingIntent)
        }

        fun cancelMinuteTick(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, ScheduleWidgetProvider::class.java).apply {
                action = ACTION_MINUTE_TICK
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                9001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)
        }

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val mode = prefs.getString(KEY_WIDGET_MODE, MODE_SCHEDULE) ?: MODE_SCHEDULE
            val departureEnabled = prefs.getBoolean(KEY_DEPARTURE_ENABLED, true)

            val now = Calendar.getInstance()
            val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
            val todayDay = when (now.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 1
                Calendar.TUESDAY -> 2
                Calendar.WEDNESDAY -> 3
                Calendar.THURSDAY -> 4
                Calendar.FRIDAY -> 5
                Calendar.SATURDAY -> 6
                Calendar.SUNDAY -> 7
                else -> 1
            }

            val savedDay = prefs.getInt(KEY_SELECTED_DAY, 0)
            val activeDay = if (savedDay in 1..7) savedDay else todayDay
            val shortDay = dayShortNames[activeDay] ?: "ПН"
            val isWeekend = activeDay == 6 || activeDay == 7
            val dayLessons = lessonsByDay[activeDay].orEmpty()

            val activeLesson = dayLessons.firstOrNull { nowMinutes in it.startMinutes until it.endMinutes }
            val prevLesson = dayLessons.lastOrNull { it.endMinutes <= nowMinutes }
            val nextLesson = dayLessons.firstOrNull { nowMinutes < it.startMinutes }
            val firstLesson = dayLessons.firstOrNull()

            val views = RemoteViews(context.packageName, R.layout.widget_schedule_5v)

            val updatedStamp = "${now.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')}:${
                now.get(Calendar.MINUTE).toString().padStart(2, '0')
            }"

            if (mode == MODE_DEPARTURE) {
                val leftToDeparture = DEPARTURE_MINUTES - nowMinutes
                val headerText = "5В • $shortDay • ВЫХОД 07:40 ↻"
                val badgeText = when {
                    leftToDeparture > 0 -> "ЧЕРЕЗ $leftToDeparture МИН"
                    departureEnabled -> "СИГНАЛ 07:40"
                    else -> "07:40"
                }
                val currentLessonText = if (leftToDeparture > 0) {
                    "Выход в 07:40 • пора собираться"
                } else {
                    "Время выхода: 07:40 • сборы к школе"
                }
                val departureLineText = if (departureEnabled) {
                    "🚶 Выход из дома: 07:40 • уведомление ВКЛ"
                } else {
                    "🚶 Выход из дома: 07:40 • уведомление ВЫКЛ"
                }
