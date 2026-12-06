package com.example.schedule5v

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.util.Calendar

class ScheduleWidgetProvider : AppWidgetProvider() {

    data class LessonSlot(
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
        const val KEY_WIDGET_MODE = "widget_mode" // "schedule" или "departure"
        const val MODE_SCHEDULE = "schedule"
        const val MODE_DEPARTURE = "departure"
        const val DEPARTURE_MINUTES = 7 * 60 + 40 // 07:40

        private val lessons = listOf(
            LessonSlot(1, "Разговоры о важном", 8 * 60 + 15, 8 * 60 + 55),
            LessonSlot(2, "Математика", 9 * 60 + 5, 9 * 60 + 45),
            LessonSlot(3, "Русский язык", 10 * 60, 10 * 60 + 40),
            LessonSlot(4, "Литература", 10 * 60 + 55, 11 * 60 + 35),
            LessonSlot(5, "Английский язык", 11 * 60 + 50, 12 * 60 + 30),
            LessonSlot(6, "Физкультура", 12 * 60 + 40, 13 * 60 + 20)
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

            val views = RemoteViews(context.packageName, R.layout.widget_schedule_5v)

            if (mode == MODE_DEPARTURE) {
                val diff = DEPARTURE_MINUTES - nowMinutes
                val badgeText = when {
                    diff > 15 -> "07:40 • через $diff мин"
                    diff in 1..15 -> "ПОРА СОБИРАТЬСЯ • $diff мин"
                    diff == 0 -> "ВЫХОД СЕЙЧАС • 07:40"
                    else -> "ВЫХОД ПРОЙДЕН • 07:40"
                }
                val mainText = if (diff > 0) {
                    "Выход из дома в 07:40"
                } else {
                    "Фокус на уроках • 5В"
                }
                val subText = if (diff > 0) {
                    "Рюкзак, сменка, пропуск • до выхода $diff мин"
                } else {
                    val active = lessons.firstOrNull { nowMinutes in it.startMinutes..it.endMinutes }
                    if (active != null) {
                        "Сейчас: ${active.number} урок — ${active.subject}"
                    } else {
                        "Школьный день в расписании 5В"
                    }
                }

                views.setTextViewText(R.id.tv_header_title, "5В • ВЫХОД")
                views.setTextViewText(R.id.tv_status_badge, badgeText)
                views.setTextViewText(R.id.tv_main_info, mainText)
                views.setTextViewText(R.id.tv_sub_info, subText)
            } else {
                val active = lessons.firstOrNull { nowMinutes in it.startMinutes..it.endMinutes }
                val next = lessons.firstOrNull { nowMinutes < it.startMinutes }

                val badgeText = when {
                    nowMinutes < DEPARTURE_MINUTES -> "До 07:40: ${DEPARTURE_MINUTES - nowMinutes} мин"
                    active != null -> "Идёт ${active.number} урок"
                    next != null -> "Перемена"
                    else -> "День завершён"
                }

                val mainText = when {
                    active != null -> "${active.number}. ${active.subject}"
                    next != null -> "Далее: ${next.subject}"
                    else -> "Уроки окончены"
                }

                val subText = when {
                    nowMinutes < DEPARTURE_MINUTES -> "Выход в 07:40 • 1-й урок в 08:15"
                    active != null -> "До конца урока ${active.endMinutes - nowMinutes} мин"
                    next != null -> "Начало в ${formatMinutes(next.startMinutes)} (${next.startMinutes - nowMinutes} мин)"
                    else -> "Следующий выход завтра в 07:40"
                }

                views.setTextViewText(R.id.tv_header_title, "5В • РАСПИСАНИЕ")
                views.setTextViewText(R.id.tv_status_badge, badgeText)
                views.setTextViewText(R.id.tv_main_info, mainText)
                views.setTextViewText(R.id.tv_sub_info, subText)
            }

            val openIntent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.tv_header_title, pendingIntent)
            views.setOnClickPendingIntent(R.id.tv_main_info, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun formatMinutes(totalMinutes: Int): String {
            val h = totalMinutes / 60
            val m = totalMinutes % 60
            return String.format("%02d:%02d", h, m)
        }
    }
}
