package com.example.schedule5v

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import java.util.Calendar

class ScheduleWidgetProvider : AppWidgetProvider() {

    private data class Lesson(val number: Int, val title: String, val startMinutes: Int, val endMinutes: Int)

    private val weeklySchedule: Map<Int, List<Lesson>> = mapOf(
        Calendar.MONDAY to listOf(
            Lesson(1, "Математика", 8 * 60 + 30, 9 * 60 + 15),
            Lesson(2, "Русский яз.", 9 * 60 + 25, 10 * 60 + 10),
            Lesson(3, "Литература", 10 * 60 + 25, 11 * 60 + 10),
            Lesson(4, "Физкультура", 11 * 60 + 20, 12 * 60 + 5),
            Lesson(5, "Английский", 12 * 60 + 15, 13 * 60)
        ),
        Calendar.TUESDAY to listOf(
            Lesson(1, "Математика", 8 * 60 + 30, 9 * 60 + 15),
            Lesson(2, "История", 9 * 60 + 25, 10 * 60 + 10),
            Lesson(3, "Биология", 10 * 60 + 25, 11 * 60 + 10),
            Lesson(4, "Русский яз.", 11 * 60 + 20, 12 * 60 + 5),
            Lesson(5, "ИЗО", 12 * 60 + 15, 13 * 60)
        ),
        Calendar.WEDNESDAY to listOf(
            Lesson(1, "Русский яз.", 8 * 60 + 30, 9 * 60 + 15),
            Lesson(2, "Математика", 9 * 60 + 25, 10 * 60 + 10),
            Lesson(3, "География", 10 * 60 + 25, 11 * 60 + 10),
            Lesson(4, "Технология", 11 * 60 + 20, 12 * 60 + 5),
            Lesson(5, "Музыка", 12 * 60 + 15, 13 * 60)
        ),
        Calendar.THURSDAY to listOf(
            Lesson(1, "Математика", 8 * 60 + 30, 9 * 60 + 15),
            Lesson(2, "Английский", 9 * 60 + 25, 10 * 60 + 10),
            Lesson(3, "Литература", 10 * 60 + 25, 11 * 60 + 10),
            Lesson(4, "Физкультура", 11 * 60 + 20, 12 * 60 + 5),
            Lesson(5, "ОДНКНР", 12 * 60 + 15, 13 * 60)
        ),
        Calendar.FRIDAY to listOf(
            Lesson(1, "Русский яз.", 8 * 60 + 30, 9 * 60 + 15),
            Lesson(2, "Математика", 9 * 60 + 25, 10 * 60 + 10),
            Lesson(3, "История", 10 * 60 + 25, 11 * 60 + 10),
            Lesson(4, "Информатика", 11 * 60 + 20, 12 * 60 + 5),
            Lesson(5, "Классный час", 12 * 60 + 15, 13 * 60)
        )
    )

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    private fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_schedule_5v)
        val now = Calendar.getInstance()
        val dayOfWeek = now.get(Calendar.DAY_OF_WEEK)
        val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

        val dayLabel = when (dayOfWeek) {
            Calendar.MONDAY -> "5В • ПН"
            Calendar.TUESDAY -> "5В • ВТ"
            Calendar.WEDNESDAY -> "5В • СР"
            Calendar.THURSDAY -> "5В • ЧТ"
            Calendar.FRIDAY -> "5В • ПТ"
            Calendar.SATURDAY -> "5В • СБ"
            else -> "5В • ВС"
        }

        val lessons = weeklySchedule[dayOfWeek].orEmpty()
        val activeLesson = lessons.firstOrNull { nowMinutes in it.startMinutes until it.endMinutes }
        val nextLesson = lessons.firstOrNull { nowMinutes < it.startMinutes }

        when {
            activeLesson != null -> {
                val leftMin = activeLesson.endMinutes - nowMinutes
                views.setTextViewText(R.id.tvStatusBadge, "ИДЁТ • ${leftMin}М")
                views.setTextColor(R.id.tvStatusBadge, Color.parseColor("#4ADE80"))
                views.setTextViewText(
                    R.id.tvCurrentLesson,
                    "${activeLesson.number}. ${activeLesson.title} (${formatTime(activeLesson.startMinutes)}–${formatTime(activeLesson.endMinutes)})"
                )
            }
            nextLesson != null -> {
                val untilMin = nextLesson.startMinutes - nowMinutes
                views.setTextViewText(R.id.tvStatusBadge, "ЧЕРЕЗ ${untilMin}М")
                views.setTextColor(R.id.tvStatusBadge, Color.parseColor("#38BDF8"))
                views.setTextViewText(
                    R.id.tvCurrentLesson,
                    "Следующий: ${nextLesson.title} (${formatTime(nextLesson.startMinutes)})"
                )
            }
            else -> {
                views.setTextViewText(R.id.tvStatusBadge, "СВОБОДНО")
                views.setTextColor(R.id.tvStatusBadge, Color.parseColor("#94A3B8"))
                views.setTextViewText(
                    R.id.tvCurrentLesson,
                    if (lessons.isEmpty()) "Выходной • Уроков нет" else "Уроки на сегодня завершены"
                )
            }
        }

        val scheduleText = if (lessons.isEmpty()) {
            "Расписание на выходной не задано"
        } else {
            lessons.joinToString(" • ") { "${it.number}. ${it.title}" }
        }

        views.setTextViewText(R.id.tvHeaderDay, dayLabel)
        views.setTextViewText(R.id.tvDaySchedule, scheduleText)

        val refreshIntent = Intent(context, ScheduleWidgetProvider::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(appWidgetId))
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            appWidgetId,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.tvStatusBadge, pendingIntent)

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    private fun formatTime(totalMinutes: Int): String {
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return String.format("%02d:%02d", h, m)
    }
}
