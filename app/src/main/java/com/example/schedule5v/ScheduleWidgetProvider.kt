package com.example.schedule5v

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.util.Calendar
import java.util.Locale

data class LessonItem(
    val number: Int,
    val subject: String,
    val timeLabel: String,
    val startMin: Int,
    val endMin: Int,
    val roomOrNote: String = ""
)

class ScheduleWidgetProvider : AppWidgetProvider() {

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
        const val KEY_HW_PREFIX = "hw_"
        const val KEY_DEPARTURE_MIN = "departure_min"
        const val DEFAULT_DEPARTURE_MIN = 7 * 60 + 40

        fun getDepartureMinutes(prefs: android.content.SharedPreferences): Int {
            return prefs.getInt(KEY_DEPARTURE_MIN, DEFAULT_DEPARTURE_MIN)
        }

        fun formatMinutes(totalMinutes: Int): String {
            val safe = ((totalMinutes % (24 * 60)) + (24 * 60)) % (24 * 60)
            val h = safe / 60
            val m = safe % 60
            return String.format(Locale.getDefault(), "%02d:%02d", h, m)
        }

        fun dayShortName(dayOfWeek: Int): String {
            return when (dayOfWeek) {
                Calendar.MONDAY -> "ПН"
                Calendar.TUESDAY -> "ВТ"
                Calendar.WEDNESDAY -> "СР"
                Calendar.THURSDAY -> "ЧТ"
                Calendar.FRIDAY -> "ПТ"
                Calendar.SATURDAY -> "СБ"
                else -> "ВС"
            }
        }

        fun dayFullName(dayOfWeek: Int): String {
            return when (dayOfWeek) {
                Calendar.MONDAY -> "Понедельник"
                Calendar.TUESDAY -> "Вторник"
                Calendar.WEDNESDAY -> "Среда"
                Calendar.THURSDAY -> "Четверг"
                Calendar.FRIDAY -> "Пятница"
                Calendar.SATURDAY -> "Суббота"
                else -> "Воскресенье"
            }
        }

        fun subjectEmoji(subject: String): String {
            val s = subject.lowercase(Locale.getDefault())
            return when {
                "матем" in s || "алгеб" in s || "геом" in s -> "📐"
                "русск" in s -> "✏️"
                "литер" in s -> "📖"
                "истор" in s -> "🏛️"
                "англ" in s || "иностр" in s -> "🌍"
                "биол" in s -> "🌿"
                "геогр" in s -> "🗺️"
                "физ" in s -> "🏃"
                "муз" in s -> "🎵"
                "изо" in s -> "🎨"
                "технолог" in s || "труд" in s -> "🛠️"
                "информ" in s -> "💻"
                else -> "📘"
            }
        }

        fun getLessonsForDayOfWeek(dayOfWeek: Int): List<LessonItem> {
            return when (dayOfWeek) {
                Calendar.MONDAY -> listOf(
                    LessonItem(1, "Математика", "08:00–08:40", 480, 520),
                    LessonItem(2, "Русский язык", "08:50–09:30", 530, 570),
                    LessonItem(3, "История", "09:45–10:25", 585, 625),
                    LessonItem(4, "Литература", "10:40–11:20", 640, 680),
                    LessonItem(5, "Английский язык", "11:30–12:10", 690, 730),
                    LessonItem(6, "Физкультура", "12:20–13:00", 740, 780),
                    LessonItem(7, "Классный час", "13:10–13:50", 790, 830)
                )
                Calendar.TUESDAY -> listOf(
                    LessonItem(1, "Русский язык", "08:00–08:40", 480, 520),
                    LessonItem(2, "Математика", "08:50–09:30", 530, 570),
                    LessonItem(3, "Биология", "09:45–10:25", 585, 625),
                    LessonItem(4, "Английский язык", "10:40–11:20", 640, 680),
                    LessonItem(5, "География", "11:30–12:10", 690, 730),
                    LessonItem(6, "Технология", "12:20–13:00", 740, 780)
                )
                Calendar.WEDNESDAY -> listOf(
                    LessonItem(1, "Математика", "08:00–08:40", 480, 520),
                    LessonItem(2, "Литература", "08:50–09:30", 530, 570),
                    LessonItem(3, "Русский язык", "09:45–10:25", 585, 625),
                    LessonItem(4, "История", "10:40–11:20", 640, 680),
                    LessonItem(5, "Физкультура", "11:30–12:10", 690, 730),
                    LessonItem(6, "ИЗО", "12:20–13:00", 740, 780)
                )
                Calendar.THURSDAY -> listOf(
                    LessonItem(1, "Русский язык", "08:00–08:40", 480, 520),
                    LessonItem(2, "Математика", "08:50–09:30", 530, 570),
                    LessonItem(3, "Английский язык", "09:45–10:25", 585, 625),
                    LessonItem(4, "Литература", "10:40–11:20", 640, 680),
                    LessonItem(5, "География", "11:30–12:10", 690, 730),
                    LessonItem(6, "Музыка", "12:20–13:00", 740, 780)
                )
                Calendar.FRIDAY -> listOf(
                    LessonItem(1, "Математика", "08:00–08:40", 480, 520),
                    LessonItem(2, "Русский язык", "08:50–09:30", 530, 570),
                    LessonItem(3, "История", "09:45–10:25", 585, 625),
                    LessonItem(4, "Биология", "10:40–11:20", 640, 680),
                    LessonItem(5, "Физкультура", "11:30–12:10", 690, 730),
                    LessonItem(6, "Технология", "12:20–13:00", 740, 780)
                )
                else -> emptyList()
            }
        }

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                android.content.ComponentName(context, ScheduleWidgetProvider::class.java)
            )
            for (id in ids) {
                updateAppWidget(context, manager, id)
            }
        }

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val depMin = getDepartureMinutes(prefs)
            val depLabel = formatMinutes(depMin)

            val cal = Calendar.getInstance()
            val todayDow = cal.get(Calendar.DAY_OF_WEEK)
            val displayDow = if (todayDow in listOf(
                    Calendar.MONDAY,
                    Calendar.TUESDAY,
                    Calendar.WEDNESDAY,
                    Calendar.THURSDAY,
                    Calendar.FRIDAY
                )
            ) todayDow else Calendar.MONDAY

            val lessons = getLessonsForDayOfWeek(displayDow)
            val summary = if (lessons.isEmpty()) {
                "Выходной · Выход в $depLabel"
            } else {
                lessons.joinToString("\n") { item ->
                    val hw = prefs.getString("${KEY_HW_PREFIX}${displayDow}_${item.number}", "")
                        .orEmpty()
                        .trim()
                    val hwPart = if (hw.isNotEmpty()) " — ДЗ: $hw" else ""
                    "${item.number}. ${subjectEmoji(item.subject)}${item.subject} (${item.timeLabel})$hwPart"
                }
            }

            val layoutId = context.resources.getIdentifier("widget_schedule", "layout", context.packageName)
            if (layoutId != 0) {
                val views = RemoteViews(context.packageName, layoutId)
                val titleId = context.resources.getIdentifier("widget_title", "id", context.packageName)
                val bodyId = context.resources.getIdentifier("widget_body", "id", context.packageName)
                if (titleId != 0) {
                    views.setTextViewText(titleId, "5В · ${dayShortName(displayDow)} · Выход $depLabel")
                }
                if (bodyId != 0) {
                    views.setTextViewText(bodyId, summary)
                }
                val intent = Intent(context, MainActivity::class.java)
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    0,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(layoutId, pendingIntent)
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
