package com.example.schedule5v

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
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
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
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
                WidgetLesson(1, "рус.яз (41)", 8 * 60, 8 * 60 + 40),
                WidgetLesson(2, "классный час", 8 * 60 + 50, 9 * 60 + 30),
                WidgetLesson(3, "история (79)", 9 * 60 + 45, 10 * 60 + 25),
                WidgetLesson(4, "литература (41)", 10 * 60 + 40, 11 * 60 + 20),
                WidgetLesson(5, "ИЗО (75)", 11 * 60 + 35, 12 * 60 + 15),
                WidgetLesson(6, "физ-ра (18)", 12 * 60 + 25, 13 * 60 + 5),
                WidgetLesson(7, "биология (50)", 13 * 60 + 15, 13 * 60 + 55)
            ),
            2 to listOf(
                WidgetLesson(1, "рус.яз (41)", 8 * 60, 8 * 60 + 40),
                WidgetLesson(2, "история (79)", 8 * 60 + 50, 9 * 60 + 30),
                WidgetLesson(3, "рус.яз (41)", 9 * 60 + 45, 10 * 60 + 25),
                WidgetLesson(4, "анг.яз (63,28)", 10 * 60 + 40, 11 * 60 + 20),
                WidgetLesson(5, "инф.тех (74)", 11 * 60 + 35, 12 * 60 + 15),
                WidgetLesson(6, "математика (49)", 12 * 60 + 25, 13 * 60 + 5)
            ),
            3 to listOf(
                WidgetLesson(1, "математика (49)", 8 * 60, 8 * 60 + 40),
                WidgetLesson(2, "география (51)", 8 * 60 + 50, 9 * 60 + 30),
                WidgetLesson(3, "труд(тех) (56,27)", 9 * 60 + 45, 10 * 60 + 25),
                WidgetLesson(4, "труд(тех) (56,27)", 10 * 60 + 40, 11 * 60 + 20),
                WidgetLesson(5, "история (79)", 11 * 60 + 35, 12 * 60 + 15),
                WidgetLesson(6, "литература (41)", 12 * 60 + 25, 13 * 60 + 5)
            ),
            4 to listOf(
                WidgetLesson(1, "литература (41)", 8 * 60, 8 * 60 + 40),
                WidgetLesson(2, "анг.яз (63,28)", 8 * 60 + 50, 9 * 60 + 30),
                WidgetLesson(3, "рус.яз (41)", 9 * 60 + 45, 10 * 60 + 25),
                WidgetLesson(4, "музыка (22)", 10 * 60 + 40, 11 * 60 + 20),
                WidgetLesson(5, "математика (49)", 11 * 60 + 35, 12 * 60 + 15)
            ),
            5 to listOf(
                WidgetLesson(1, "наг.гео (75)", 8 * 60, 8 * 60 + 40),
                WidgetLesson(2, "анг.яз (63,28)", 8 * 60 + 50, 9 * 60 + 30),
                WidgetLesson(3, "математика (49)", 9 * 60 + 45, 10 * 60 + 25),
                WidgetLesson(4, "математика (49)", 10 * 60 + 40, 11 * 60 + 20),
                WidgetLesson(5, "рус.яз (41)", 11 * 60 + 35, 12 * 60 + 15),
                WidgetLesson(6, "физ-ра (18)", 12 * 60 + 25, 13 * 60 + 5)
            ),
            6 to emptyList(),
            7 to emptyList()
        )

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

            val activeLesson = dayLessons.firstOrNull { nowMinutes in it.startMinutes..it.endMinutes }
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
                val firstLessonInfo = if (firstLesson != null) {
                    "1-й урок: ${firstLesson.subject} (${formatTime(firstLesson.startMinutes)})"
                } else {
                    "Сегодня уроков нет"
                }
                val moodLineText = "🎒 Рюкзак, сменка, ключ • $firstLessonInfo"

                val progressValue = if (nowMinutes < DEPARTURE_MINUTES) {
                    val startWindow = 6 * 60 + 30
                    val total = (DEPARTURE_MINUTES - startWindow).coerceAtLeast(1)
                    val elapsed = (nowMinutes - startWindow).coerceIn(0, total)
                    (elapsed * 100) / total
                } else {
                    100
                }

                views.setTextViewText(R.id.tvHeaderDay, headerText)
                views.setTextViewText(R.id.tvStatusBadge, badgeText)
                views.setTextViewText(R.id.tvCurrentLesson, currentLessonText)
                views.setProgressBar(R.id.pbLessonProgress, 100, progressValue, false)
                views.setViewVisibility(R.id.tvDepartureLine, View.VISIBLE)
                views.setTextViewText(R.id.tvDepartureLine, departureLineText)
                views.setTextViewText(R.id.tvMoodLine, moodLineText)
                views.setViewVisibility(R.id.tvDaySchedule, View.GONE)
            } else {
                val headerText = "5В • $shortDay ↻"
                val badgeText = when {
                    isWeekend -> "ВЫХОДНОЙ"
                    activeLesson != null -> "УРОК ${activeLesson.number}"
                    nextLesson != null -> "ДО УРОКА"
                    else -> "ЧИЛЛ"
                }
                val currentLessonText = when {
                    isWeekend -> "Выходной день • уроков нет"
                    activeLesson != null -> "Сейчас: ${activeLesson.number}. ${activeLesson.subject}"
                    nextLesson != null -> "Далее: ${nextLesson.number}. ${nextLesson.subject} в ${formatTime(nextLesson.startMinutes)}"
                    else -> "На сегодня уроки завершены"
                }
                val moodLineText = if (isWeekend) {
                    "Тапни по дню сверху, чтобы открыть будни"
                } else {
                    "Уроков в дне: ${dayLessons.size} • тап по дню меняет день"
                }
                val scheduleText = if (isWeekend) {
                    "Суббота и воскресенье — отдых от уроков."
                } else {
                    dayLessons.joinToString("\n") { lesson ->
                        val mark = if (activeLesson?.number == lesson.number) "▶ " else ""
                        "$mark${lesson.number}. ${lesson.subject} (${formatTime(lesson.startMinutes)}–${formatTime(lesson.endMinutes)})"
                    }
                }

                val progressValue = if (activeLesson != null) {
                    val total = (activeLesson.endMinutes - activeLesson.startMinutes).coerceAtLeast(1)
                    val elapsed = (nowMinutes - activeLesson.startMinutes).coerceIn(0, total)
                    (elapsed * 100) / total
                } else {
                    0
                }

                views.setTextViewText(R.id.tvHeaderDay, headerText)
                views.setTextViewText(R.id.tvStatusBadge, badgeText)
                views.setTextViewText(R.id.tvCurrentLesson, currentLessonText)
                views.setProgressBar(R.id.pbLessonProgress, 100, progressValue, false)
                views.setViewVisibility(R.id.tvDepartureLine, View.GONE)
                views.setTextViewText(R.id.tvMoodLine, moodLineText)
                views.setViewVisibility(R.id.tvDaySchedule, View.VISIBLE)
                views.setTextViewText(R.id.tvDaySchedule, scheduleText)
            }

            views.setTextViewText(R.id.tvUpdatedAt, "Обновлено в $updatedStamp")

            val cycleDayIntent = Intent(context, WidgetActionActivity::class.java).apply {
                putExtra(WidgetActionActivity.EXTRA_ACTION_MODE, WidgetActionActivity.MODE_CYCLE_DAY)
            }
            val cycleDayPending = PendingIntent.getActivity(
                context,
                appWidgetId * 10 + 1,
                cycleDayIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.tvHeaderDay, cycleDayPending)

            val openIntent = Intent(context, MainActivity::class.java)
            val openPending = PendingIntent.getActivity(
                context,
                appWidgetId * 10 + 2,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.tvDaySchedule, openPending)
            views.setOnClickPendingIntent(R.id.tvCurrentLesson, openPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun formatTime(totalMinutes: Int): String {
            val h = (totalMinutes / 60).toString().padStart(2, '0')
            val m = (totalMinutes % 60).toString().padStart(2, '0')
            return "$h:$m"
        }
    }
}
