package com.example.schedule5v

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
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
    }

    companion object {
        const val PREFS_NAME = "schedule_5v_prefs"
        const val KEY_WIDGET_MODE = "widget_mode"
        const val KEY_SELECTED_DAY = "selected_day" // 0 = сегодня, 1..5 = Пн..Пт
        const val MODE_SCHEDULE = "schedule"
        const val MODE_DEPARTURE = "departure"
        const val DEPARTURE_MINUTES = 7 * 60 + 40 // 07:40

        private val dayShortNames = mapOf(
            1 to "ПН",
            2 to "ВТ",
            3 to "СР",
            4 to "ЧТ",
            5 to "ПТ"
        )

        private val lessonsByDay: Map<Int, List<WidgetLesson>> = mapOf(
            1 to listOf(
                WidgetLesson(1, "Разговоры о важном", 8 * 60 + 15, 8 * 60 + 55),
                WidgetLesson(2, "Математика", 9 * 60 + 5, 9 * 60 + 45),
                WidgetLesson(3, "Русский язык", 10 * 60, 10 * 60 + 40),
                WidgetLesson(4, "Литература", 10 * 60 + 55, 11 * 60 + 35),
                WidgetLesson(5, "Английский язык", 11 * 60 + 50, 12 * 60 + 30),
                WidgetLesson(6, "Физкультура", 12 * 60 + 40, 13 * 60 + 20)
            ),
            2 to listOf(
                WidgetLesson(1, "Математика", 8 * 60 + 15, 8 * 60 + 55),
                WidgetLesson(2, "Окружающий мир", 9 * 60 + 5, 9 * 60 + 45),
                WidgetLesson(3, "Русский язык", 10 * 60, 10 * 60 + 40),
                WidgetLesson(4, "ИЗО", 10 * 60 + 55, 11 * 60 + 35),
                WidgetLesson(5, "Технология", 11 * 60 + 50, 12 * 60 + 30)
            ),
            3 to listOf(
                WidgetLesson(1, "Русский язык", 8 * 60 + 15, 8 * 60 + 55),
                WidgetLesson(2, "Математика", 9 * 60 + 5, 9 * 60 + 45),
                WidgetLesson(3, "Литература", 10 * 60, 10 * 60 + 40),
                WidgetLesson(4, "Английский язык", 10 * 60 + 55, 11 * 60 + 35),
                WidgetLesson(5, "Музыка", 11 * 60 + 50, 12 * 60 + 30),
                WidgetLesson(6, "Физкультура", 12 * 60 + 40, 13 * 60 + 20)
            ),
            4 to listOf(
                WidgetLesson(1, "Математика", 8 * 60 + 15, 8 * 60 + 55),
                WidgetLesson(2, "Русский язык", 9 * 60 + 5, 9 * 60 + 45),
                WidgetLesson(3, "Окружающий мир", 10 * 60, 10 * 60 + 40),
                WidgetLesson(4, "Информатика (5В)", 10 * 60 + 55, 11 * 60 + 35),
                WidgetLesson(5, "Литература", 11 * 60 + 50, 12 * 60 + 30)
            ),
            5 to listOf(
                WidgetLesson(1, "Русский язык", 8 * 60 + 15, 8 * 60 + 55),
                WidgetLesson(2, "Математика", 9 * 60 + 5, 9 * 60 + 45),
                WidgetLesson(3, "Английский язык", 10 * 60, 10 * 60 + 40),
                WidgetLesson(4, "Физкультура", 10 * 60 + 55, 11 * 60 + 35),
                WidgetLesson(5, "Классный час 5В", 11 * 60 + 50, 12 * 60 + 30)
            )
        )

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val mode = prefs.getString(KEY_WIDGET_MODE, MODE_SCHEDULE) ?: MODE_SCHEDULE

            val now = Calendar.getInstance()
            val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
            val todayDay = when (now.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 1
                Calendar.TUESDAY -> 2
                Calendar.WEDNESDAY -> 3
                Calendar.THURSDAY -> 4
                Calendar.FRIDAY -> 5
                else -> 1
            }

            val savedDay = prefs.getInt(KEY_SELECTED_DAY, 0)
            val activeDay = if (savedDay in 1..5) savedDay else todayDay
            val shortDay = dayShortNames[activeDay] ?: "ПН"
            val dayLessons = lessonsByDay[activeDay] ?: lessonsByDay[1].orEmpty()

            val views = RemoteViews(context.packageName, R.layout.widget_schedule_5v)

            val headerText = if (mode == MODE_DEPARTURE) {
                "5В • $shortDay • 07:40"
            } else {
                "5В • $shortDay"
            }

            val badgeText = if (mode == MODE_DEPARTURE) {
                val diff = DEPARTURE_MINUTES - nowMinutes
                if (diff > 0) "ВЫХОД • $diff МИН" else "07:40 • ШКОЛА"
            } else {
                val activeLesson = dayLessons.firstOrNull { nowMinutes in it.startMinutes..it.endMinutes }
                if (activeLesson != null) {
                    "УРОК ${activeLesson.number}"
                } else if (nowMinutes < DEPARTURE_MINUTES) {
                    "ДО 07:40"
                } else {
                    "РАСПИСАНИЕ"
                }
            }

            val linesText = if (mode == MODE_DEPARTURE) {
                val diff = DEPARTURE_MINUTES - nowMinutes
                val statusLine = if (diff > 0) {
                    "Выход из дома: 07:40 (через $diff мин)"
                } else {
                    "Выход в 07:40 прошёл • уроки 5В"
                }
                val topLessons = dayLessons.take(3).joinToString("\n") {
                    "${it.number}. ${it.subject} (${formatTime(it.startMinutes)})"
                }
                "$statusLine\n$topLessons"
            } else {
                dayLessons.joinToString("\n") {
                    "${it.number}. ${it.subject} • ${formatTime(it.startMinutes)}–${formatTime(it.endMinutes)}"
                }
            }

            setTextIfExists(context, views, listOf("tv_header", "tv_header_title", "widget_title"), headerText)
            setTextIfExists(context, views, listOf("tv_badge", "tv_status_badge", "widget_badge"), badgeText)
            setTextIfExists(
                context,
                views,
                listOf("tv_schedule", "tv_lessons", "tv_main_info", "widget_content"),
                linesText
            )

            val openIntent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(android.R.id.background, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun setTextIfExists(
            context: Context,
            views: RemoteViews,
            candidateNames: List<String>,
            value: String
        ) {
            for (name in candidateNames) {
                val resId = context.resources.getIdentifier(name, "id", context.packageName)
                if (resId != 0) {
                    views.setTextViewText(resId, value)
                    return
                }
            }
        }

        private fun formatTime(totalMinutes: Int): String {
            val h = (totalMinutes / 60).toString().padStart(2, '0')
            val m = (totalMinutes % 60).toString().padStart(2, '0')
            return "$h:$m"
        }
    }
}
