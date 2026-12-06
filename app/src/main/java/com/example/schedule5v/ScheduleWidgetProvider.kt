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
        const val KEY_SELECTED_DAY = "selected_day" // 0 = сегодня, 1..7 = Пн..Вс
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
                WidgetLesson(1, "Разговоры о важном", 8 * 60 + 15, 8 * 60 + 55),
                WidgetLesson(2, "Математика", 9 * 60 + 5, 9 * 60 + 45),
                WidgetLesson(3, "Русский язык", 10 * 60, 10 * 60 + 40),
                WidgetLesson(4, "Литература", 10 * 60 + 55, 11 * 60 + 35),
                WidgetLesson(5, "Английский язык", 11 * 60 + 50, 12 * 60 + 30),
                WidgetLesson(6, "Физкультура", 12 * 60 + 40, 13 * 60 + 20),
                WidgetLesson(7, "Технология", 13 * 60 + 30, 14 * 60 + 10)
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

            val views = RemoteViews(context.packageName, R.layout.widget_schedule_5v)

            val headerText = if (mode == MODE_DEPARTURE) {
                "5В • $shortDay • 07:40 ↻"
            } else {
                "5В • $shortDay ↻"
            }

            val badgeText = if (mode == MODE_DEPARTURE) {
                val leftToDeparture = DEPARTURE_MINUTES - nowMinutes
                when {
                    leftToDeparture > 0 -> "ВЫХОД • $leftToDeparture МИН"
                    activeLesson != null -> "УРОК ${activeLesson.number}"
                    else -> "ЧИЛЛ"
                }
            } else if (isWeekend) {
                "ВЫХОДНОЙ"
            } else {
                when {
                    activeLesson != null -> "УРОК ${activeLesson.number}"
                    nextLesson != null -> "ДО УРОКА"
                    else -> "ЧИЛЛ"
                }
            }

            val currentLessonText = if (mode == MODE_DEPARTURE) {
                val leftToDeparture = DEPARTURE_MINUTES - nowMinutes
                if (leftToDeparture > 0) {
                    "Сборы к выходу • осталось $leftToDeparture мин"
                } else if (activeLesson != null) {
                    "Сейчас: ${activeLesson.number}. ${activeLesson.subject}"
                } else {
                    "Режим выхода 07:40"
                }
            } else if (isWeekend) {
                "Выходной день • уроков нет"
            } else {
                when {
                    activeLesson != null -> "Сейчас: ${activeLesson.number}. ${activeLesson.subject}"
                    nextLesson != null -> "Далее: ${nextLesson.number}. ${nextLesson.subject} в ${formatTime(nextLesson.startMinutes)}"
                    else -> "На сегодня уроки завершены"
                }
            }

            val progressValue = when {
                mode == MODE_DEPARTURE && nowMinutes < DEPARTURE_MINUTES -> {
                    val startWindow = 6 * 60 + 30
                    val total = (DEPARTURE_MINUTES - startWindow).coerceAtLeast(1)
                    val elapsed = (nowMinutes - startWindow).coerceIn(0, total)
                    (elapsed * 100) / total
                }
                activeLesson != null -> {
                    val total = (activeLesson.endMinutes - activeLesson.startMinutes).coerceAtLeast(1)
                    val elapsed = (nowMinutes - activeLesson.startMinutes).coerceIn(0, total)
                    (elapsed * 100) / total
                }
                else -> 0
            }

            val departureLineText = if (nowMinutes < DEPARTURE_MINUTES) {
                "🚶 Выход из дома: 07:40 (через ${DEPARTURE_MINUTES - nowMinutes} мин)"
            } else {
                "🚶 Выход из дома: 07:40"
            }

            val moodLineText = if (mode == MODE_DEPARTURE) {
                "Режим виджета: Выход 07:40 • тап по дню меняет день"
            } else {
                "Режим виджета: Расписание • тап по дню меняет день"
            }

            val scheduleText = if (isWeekend) {
                "Выходной день — уроков нет.\nТапни по дню сверху, чтобы переключить день."
            } else {
                dayLessons.joinToString("\n") { lesson ->
                    val mark = if (activeLesson?.number == lesson.number) "▶ " else ""
                    "$mark${lesson.number}. ${lesson.subject} (${formatTime(lesson.startMinutes)}–${formatTime(lesson.endMinutes)})"
                }
            }

            val updatedStamp = "${now.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')}:${
                now.get(Calendar.MINUTE).toString().padStart(2, '0')
            }"

            views.setTextViewText(R.id.tvHeaderDay, headerText)
            views.setTextViewText(R.id.tvStatusBadge, badgeText)
            views.setTextViewText(R.id.tvCurrentLesson, currentLessonText)
            views.setProgressBar(R.id.pbLessonProgress, 100, progressValue, false)
            views.setTextViewText(R.id.tvDepartureLine, departureLineText)
            views.setTextViewText(R.id.tvMoodLine, moodLineText)
            views.setTextViewText(R.id.tvDaySchedule, scheduleText)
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

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun formatTime(totalMinutes: Int): String {
            val h = (totalMinutes / 60).toString().padStart(2, '0')
            val m = (totalMinutes % 60).toString().padStart(2, '0')
            return "$h:$m"
        }
    }
}
