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

    companion object {
        private const val ACTION_CYCLE_DAY = "com.example.schedule5v.ACTION_CYCLE_DAY"
        private const val ACTION_REFRESH_TODAY = "com.example.schedule5v.ACTION_REFRESH_TODAY"
        private const val PREFS_NAME = "schedule_5v_prefs"
        private const val KEY_DAY_OFFSET = "day_offset_"
    }

    private data class Lesson(
        val number: Int,
        val title: String,
        val startMinutes: Int,
        val endMinutes: Int
    )

    private val dayOrder = listOf(
        Calendar.MONDAY,
        Calendar.TUESDAY,
        Calendar.WEDNESDAY,
        Calendar.THURSDAY,
        Calendar.FRIDAY,
        Calendar.SATURDAY,
        Calendar.SUNDAY
    )

    private val weeklySchedule: Map<Int, List<Lesson>> = mapOf(
        Calendar.MONDAY to listOf(
            Lesson(1, "Русский яз. (к.41)", 8 * 60 + 0, 8 * 60 + 40),
            Lesson(2, "Кл. час (к.49)", 9 * 60 + 0, 9 * 60 + 40),
            Lesson(3, "История (к.79)", 10 * 60 + 0, 10 * 60 + 40),
            Lesson(4, "Литература (к.41)", 11 * 60 + 0, 11 * 60 + 40),
            Lesson(5, "ИЗО (к.75)", 12 * 60 + 0, 12 * 60 + 40),
            Lesson(6, "Физкультура (к.18)", 12 * 60 + 50, 13 * 60 + 30),
            Lesson(7, "Биология (к.50)", 13 * 60 + 40, 14 * 60 + 20)
        ),
        Calendar.TUESDAY to listOf(
            Lesson(1, "Русский яз. (к.41)", 8 * 60 + 0, 8 * 60 + 40),
            Lesson(2, "История (к.79)", 9 * 60 + 0, 9 * 60 + 40),
            Lesson(3, "Русский яз. (к.41)", 10 * 60 + 0, 10 * 60 + 40),
            Lesson(4, "Английский (к.63/28)", 11 * 60 + 0, 11 * 60 + 40),
            Lesson(5, "Информатика (к.63/44)", 12 * 60 + 0, 12 * 60 + 40),
            Lesson(6, "Математика (к.49)", 12 * 60 + 50, 13 * 60 + 30)
        ),
        Calendar.WEDNESDAY to listOf(
            Lesson(1, "Математика (к.49)", 8 * 60 + 0, 8 * 60 + 40),
            Lesson(2, "География (к.51)", 9 * 60 + 0, 9 * 60 + 40),
            Lesson(3, "Труд (к.56)", 10 * 60 + 0, 10 * 60 + 40),
            Lesson(4, "Труд (к.56)", 11 * 60 + 0, 11 * 60 + 40),
            Lesson(5, "История (к.79)", 12 * 60 + 0, 12 * 60 + 40),
            Lesson(6, "Литература (к.41)", 12 * 60 + 50, 13 * 60 + 30)
        ),
        Calendar.THURSDAY to listOf(
            Lesson(1, "Литература (к.41)", 8 * 60 + 0, 8 * 60 + 40),
            Lesson(2, "Английский (к.63/28)", 9 * 60 + 0, 9 * 60 + 40),
            Lesson(3, "Русский яз. (к.41)", 10 * 60 + 0, 10 * 60 + 40),
            Lesson(4, "Музыка (к.22)", 11 * 60 + 0, 11 * 60 + 40),
            Lesson(5, "Математика (к.49)", 12 * 60 + 0, 12 * 60 + 40)
        ),
        Calendar.FRIDAY to listOf(
            Lesson(1, "ОДНКНР (к.75)", 8 * 60 + 0, 8 * 60 + 40),
            Lesson(2, "Английский (к.63/28)", 9 * 60 + 0, 9 * 60 + 40),
            Lesson(3, "Математика (к.49)", 10 * 60 + 0, 10 * 60 + 40),
            Lesson(4, "Математика (к.49)", 11 * 60 + 0, 11 * 60 + 40),
            Lesson(5, "Русский яз. (к.41)", 12 * 60 + 0, 12 * 60 + 40),
            Lesson(6, "Физкультура (к.18)", 12 * 60 + 50, 13 * 60 + 30)
        )
    )

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val widgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        when (intent.action) {
            ACTION_CYCLE_DAY -> {
                val currentOffset = prefs.getInt(KEY_DAY_OFFSET + widgetId, 0)
                val nextOffset = (currentOffset + 1) % dayOrder.size
                prefs.edit().putInt(KEY_DAY_OFFSET + widgetId, nextOffset).apply()
                updateAppWidget(context, AppWidgetManager.getInstance(context), widgetId)
            }
            ACTION_REFRESH_TODAY -> {
                prefs.edit().putInt(KEY_DAY_OFFSET + widgetId, 0).apply()
                updateAppWidget(context, AppWidgetManager.getInstance(context), widgetId)
            }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    private fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_schedule_5v)
        val now = Calendar.getInstance()
        val todayDayOfWeek = now.get(Calendar.DAY_OF_WEEK)
        val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val dayOffset = prefs.getInt(KEY_DAY_OFFSET + widgetId, 0)
        val todayIndex = dayOrder.indexOf(todayDayOfWeek).coerceAtLeast(0)
        val targetDayOfWeek = dayOrder[(todayIndex + dayOffset) % dayOrder.size]
        val isToday = targetDayOfWeek == todayDayOfWeek

        val shortDayName = when (targetDayOfWeek) {
            Calendar.MONDAY -> "ПН"
            Calendar.TUESDAY -> "ВТ"
            Calendar.WEDNESDAY -> "СР"
            Calendar.THURSDAY -> "ЧТ"
            Calendar.FRIDAY -> "ПТ"
            Calendar.SATURDAY -> "СБ"
            else -> "ВС"
        }
        val dayLabel = if (isToday) "5В • $shortDayName" else "5В • $shortDayName (просмотр)"

        val lessons = weeklySchedule[targetDayOfWeek].orEmpty()
        val activeLesson = if (isToday) {
            lessons.firstOrNull { nowMinutes in it.startMinutes until it.endMinutes }
        } else {
            null
        }
        val nextLesson = if (isToday) {
            lessons.firstOrNull { nowMinutes < it.startMinutes }
        } else {
            null
        }
        val previousLesson = if (isToday && activeLesson == null && nextLesson != null) {
            lessons.lastOrNull { it.endMinutes <= nowMinutes }
        } else {
            null
        }

        val accentColor = getSubjectAccentColor(activeLesson?.title ?: nextLesson?.title ?: "")

        when {
            activeLesson != null -> {
                val leftMin = activeLesson.endMinutes - nowMinutes
                val totalDuration = (activeLesson.endMinutes - activeLesson.startMinutes).coerceAtLeast(1)
                val elapsed = (nowMinutes - activeLesson.startMinutes).coerceIn(0, totalDuration)
                val progress = (elapsed * 100) / totalDuration

                views.setTextViewText(R.id.tvStatusBadge, "ИДЁТ • ${leftMin}М")
                views.setTextColor(R.id.tvStatusBadge, accentColor)
                views.setTextViewText(
                    R.id.tvCurrentLesson,
                    "${activeLesson.number}. ${activeLesson.title} (${formatTime(activeLesson.startMinutes)}–${formatTime(activeLesson.endMinutes)})"
                )
                views.setProgressBar(R.id.pbLessonProgress, 100, progress, false)
                views.setInt(R.id.pbLessonProgress, "setProgressTintList", android.content.res.ColorStateList.valueOf(accentColor))
                views.setTextViewText(R.id.tvMoodLine, getActiveMood(activeLesson.number, leftMin))
            }
            nextLesson != null -> {
                val untilMin = nextLesson.startMinutes - nowMinutes
                val breakStart = previousLesson?.endMinutes ?: nextLesson.startMinutes
                val breakDuration = (nextLesson.startMinutes - breakStart).coerceAtLeast(1)
                val breakElapsed = (nowMinutes - breakStart).coerceIn(0, breakDuration)
                val progress = if (previousLesson != null) (breakElapsed * 100) / breakDuration else 0

                views.setTextViewText(R.id.tvStatusBadge, "ЧЕРЕЗ ${untilMin}М")
                views.setTextColor(R.id.tvStatusBadge, accentColor)
                views.setTextViewText(
                    R.id.tvCurrentLesson,
                    "Следующий: ${nextLesson.title} (${formatTime(nextLesson.startMinutes)})"
                )
                views.setProgressBar(R.id.pbLessonProgress, 100, progress, false)
                views.setInt(R.id.pbLessonProgress, "setProgressTintList", android.content.res.ColorStateList.valueOf(accentColor))
                views.setTextViewText(R.id.tvMoodLine, getBreakMood(previousLesson == null, untilMin))
            }
            else -> {
                val freeColor = Color.parseColor("#38BDF8")
                views.setTextViewText(R.id.tvStatusBadge, if (isToday) "СВОБОДНО" else "ДЕНЬ")
                views.setTextColor(R.id.tvStatusBadge, freeColor)
                views.setTextViewText(
                    R.id.tvCurrentLesson,
                    if (lessons.isEmpty()) "Выходной • Уроков нет" else "Уроков: ${lessons.size} (${formatTime(lessons.first().startMinutes)}–${formatTime(lessons.last().endMinutes)})"
                )
                views.setProgressBar(R.id.pbLessonProgress, 100, 0, false)
                views.setInt(R.id.pbLessonProgress, "setProgressTintList", android.content.res.ColorStateList.valueOf(freeColor))
                views.setTextViewText(R.id.tvMoodLine, getFreeMood(isToday, targetDayOfWeek, lessons.isEmpty()))
            }
        }

        val upcomingList = when {
            !isToday -> lessons
            activeLesson != null -> lessons.filter { it.number > activeLesson.number }
            nextLesson != null -> lessons.filter { it.number >= nextLesson.number }
            else -> emptyList()
        }.take(3)

        val scheduleText = when {
            lessons.isEmpty() -> "Расписание на этот день не задано"
            upcomingList.isEmpty() -> "Больше уроков в этот день нет"
            else -> "Далее: " + upcomingList.joinToString(" • ") {
                "${it.number}. ${it.title} (${formatTime(it.startMinutes)})"
            }
        }

        val updatedTime = formatTime(nowMinutes)
        views.setTextViewText(R.id.tvHeaderDay, dayLabel)
        views.setTextViewText(R.id.tvDaySchedule, scheduleText)
        views.setTextViewText(
            R.id.tvUpdatedAt,
            if (isToday) "обн. $updatedTime • день: сменить" else "обн. $updatedTime • статус: сегодня"
        )

        val cycleDayIntent = Intent(context, ScheduleWidgetProvider::class.java).apply {
            action = ACTION_CYCLE_DAY
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        val cyclePendingIntent = PendingIntent.getBroadcast(
            context,
            appWidgetId * 10 + 1,
            cycleDayIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.tvHeaderDay, cyclePendingIntent)

        val refreshIntent = Intent(context, ScheduleWidgetProvider::class.java).apply {
            action = ACTION_REFRESH_TODAY
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        val refreshPendingIntent = PendingIntent.getBroadcast(
            context,
            appWidgetId * 10 + 2,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.tvStatusBadge, refreshPendingIntent)

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    private fun getSubjectAccentColor(title: String): Int {
        val lower = title.lowercase()
        return when {
            "матем" in lower -> Color.parseColor("#60A5FA")
            "русск" in lower || "литер" in lower -> Color.parseColor("#F472B6")
            "истор" in lower || "геогр" in lower || "однкнр" in lower -> Color.parseColor("#FBBF24")
            "информ" in lower -> Color.parseColor("#34D399")
            "физкульт" in lower -> Color.parseColor("#A78BFA")
            "англ" in lower -> Color.parseColor("#38BDF8")
            "труд" in lower || "изо" in lower || "музык" in lower || "биолог" in lower -> Color.parseColor("#FB923C")
            else -> Color.parseColor("#4ADE80")
        }
    }

    private fun getActiveMood(lessonNumber: Int, leftMin: Int): String {
        return when {
            leftMin <= 5 -> "⚡ Финишная прямая — ещё чуть-чуть до звонка!"
            lessonNumber == 1 -> "☀️ Бодрый старт дня — всё получится!"
            else -> "🎯 В фокусе — держим темп до перемены"
        }
    }

    private fun getBreakMood(isBeforeFirstLesson: Boolean, untilMin: Int): String {
        return when {
            isBeforeFirstLesson && untilMin <= 15 -> "🎒 Пора собирать рюкзак — скоро старт!"
            isBeforeFirstLesson -> "☕ Утро только раскачивается — можно настроиться"
            untilMin <= 5 -> "🔔 Перемена подходит к концу — готовимся"
            else -> "🌿 Перемена — время передохнуть и сменить фокус"
        }
    }

    private fun getFreeMood(isToday: Boolean, targetDay: Int, isEmpty: Boolean): String {
        if (!isToday) {
            return if (isEmpty) "💤 В этот день уроков нет" else "📅 Смотрим расписание заранее"
        }
        return if (targetDay == Calendar.SATURDAY || targetDay == Calendar.SUNDAY) {
            "🛋️ Выходной режим — никаких звонков и спешки"
        } else {
            "🎉 На сегодня звонки всё — можно отдохнуть!"
        }
    }

    private fun formatTime(totalMinutes: Int): String {
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return String.format("%02d:%02d", h, m)
    }
}
getManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        val cyclePendingIntent = PendingIntent.getBroadcast(
            context,
            appWidgetId * 10 + 1,
            cycleDayIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.tvHeaderDay, cyclePendingIntent)

        val refreshIntent = Intent(context, ScheduleWidgetProvider::class.java).apply {
            action = ACTION_REFRESH_TODAY
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        val refreshPendingIntent = PendingIntent.getBroadcast(
            context,
            appWidgetId * 10 + 2,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.tvStatusBadge, refreshPendingIntent)

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    private fun formatTime(totalMinutes: Int): String {
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return String.format("%02d:%02d", h, m)
    }
}
