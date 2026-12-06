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
        const val EXTRA_ACTION_MODE = "extra_action_mode"
        const val MODE_CYCLE_DAY = "mode_cycle_day"
        const val MODE_REFRESH_TODAY = "mode_refresh_today"

        private const val PREFS_NAME = "schedule_5v_prefs"
        private const val KEY_DAY_OFFSET = "day_offset_"
        private const val DEPARTURE_MINUTES = 7 * 60 + 40 // 07:40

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

        fun cycleDay(context: Context, appWidgetId: Int) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val currentOffset = prefs.getInt(KEY_DAY_OFFSET + appWidgetId, 0)
            val nextOffset = (currentOffset + 1) % dayOrder.size
            prefs.edit().putInt(KEY_DAY_OFFSET + appWidgetId, nextOffset).apply()
            updateAppWidget(context, AppWidgetManager.getInstance(context), appWidgetId)
        }

        fun resetToToday(context: Context, appWidgetId: Int) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putInt(KEY_DAY_OFFSET + appWidgetId, 0).apply()
            updateAppWidget(context, AppWidgetManager.getInstance(context), appWidgetId)
        }

        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_schedule_5v)
            val now = Calendar.getInstance()
            val todayDayOfWeek = now.get(Calendar.DAY_OF_WEEK)
            val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val dayOffset = prefs.getInt(KEY_DAY_OFFSET + appWidgetId, 0)
            val todayIndex = dayOrder.indexOf(todayDayOfWeek).coerceAtLeast(0)
            val targetDayOfWeek = dayOrder[(todayIndex + dayOffset) % dayOrder.size]
            val isToday = targetDayOfWeek == todayDayOfWeek

            val shortDayName = getShortDayName(targetDayOfWeek)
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
            val departureTimeStr = formatTime(DEPARTURE_MINUTES)

            val departureText = when {
                lessons.isEmpty() -> "🚶 Выход: $departureTimeStr • уроков нет"
                !isToday -> "🚶 Выход из дома: $departureTimeStr"
                nowMinutes < DEPARTURE_MINUTES -> {
                    val leftToGo = DEPARTURE_MINUTES - nowMinutes
                    "🚶 Выход в $departureTimeStr (через ${leftToGo} мин)"
                }
                nowMinutes < lessons.last().endMinutes -> "🚶 Выход в $departureTimeStr • уже в пути/на учёбе"
                else -> "🚶 Выход был в $departureTimeStr • день закрыт"
            }
            views.setTextViewText(R.id.tvDepartureLine, departureText)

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
                        "${activeLesson.number}. ${activeLesson.title} • ${formatTime(activeLesson.startMinutes)}–${formatTime(activeLesson.endMinutes)}"
                    )
                    views.setProgressBar(R.id.pbLessonProgress, 100, progress, false)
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
                        "Следующий: ${nextLesson.title} • ${formatTime(nextLesson.startMinutes)}–${formatTime(nextLesson.endMinutes)}"
                    )
                    views.setProgressBar(R.id.pbLessonProgress, 100, progress, false)
                    views.setTextViewText(R.id.tvMoodLine, getBreakMood(previousLesson == null, untilMin, nowMinutes))
                }
                else -> {
                    val freeColor = Color.parseColor("#38BDF8")
                    val nextSchoolDay = findNextSchoolDay(targetDayOfWeek)
                    val nextSchoolLessons = weeklySchedule[nextSchoolDay].orEmpty()
                    val nextSchoolShort = getShortDayName(nextSchoolDay)

                    views.setTextViewText(R.id.tvStatusBadge, if (isToday) "ЧИЛЛ" else "ДЕНЬ")
                    views.setTextColor(R.id.tvStatusBadge, freeColor)
                    views.setTextViewText(
                        R.id.tvCurrentLesson,
                        if (lessons.isEmpty()) {
                            if (nextSchoolLessons.isNotEmpty()) {
                                "Выходной • Ближайший: $nextSchoolShort (${nextSchoolLessons.size} ур.)"
                            } else {
                                "Выходной • Уроков нет"
                            }
                        } else {
                            "Уроков: ${lessons.size} (${formatTime(lessons.first().startMinutes)}–${formatTime(lessons.last().endMinutes)})"
                        }
                    )
                    views.setProgressBar(R.id.pbLessonProgress, 100, 0, false)
                    views.setTextViewText(
                        R.id.tvMoodLine,
                        getFreeMood(isToday, targetDayOfWeek, lessons.isEmpty(), nowMinutes)
                    )
                }
            }

            val remainingLessons = when {
                !isToday -> lessons
                activeLesson != null -> lessons.filter { it.number >= activeLesson.number }
                nextLesson != null -> lessons.filter { it.number >= nextLesson.number }
                else -> emptyList()
            }

            val upcomingList = when {
                !isToday -> lessons
                activeLesson != null -> lessons.filter { it.number >= activeLesson.number }
                nextLesson != null -> lessons.filter { it.number >= nextLesson.number }
                else -> emptyList()
            }.take(7)

            val scheduleText = when {
                lessons.isEmpty() -> "Расписание на этот день не задано"
                upcomingList.isEmpty() -> {
                    val endStr = formatTime(lessons.last().endMinutes)
                    "Уроки завершены в $endStr • Всего было: ${lessons.size}"
                }
                else -> {
                    val lines = upcomingList.map { lesson ->
                        val marker = when {
                            isToday && activeLesson?.number == lesson.number -> "▶ "
                            isToday && nextLesson?.number == lesson.number -> "• "
                            else -> ""
                        }
                        val timeRange = "${formatTime(lesson.startMinutes)}–${formatTime(lesson.endMinutes)}"
                        "$marker${lesson.number}. ${lesson.title}  [$timeRange]"
                    }
                    val footerInfo = buildList {
                        if (remainingLessons.isNotEmpty()) add("осталось: ${remainingLessons.size} ур.")
                        if (lessons.isNotEmpty()) add("до ${formatTime(lessons.last().endMinutes)}")
                    }.joinToString(" • ")

                    if (footerInfo.isNotEmpty()) {
                        lines.joinToString("\n") + "\n$footerInfo"
                    } else {
                        lines.joinToString("\n")
                    }
                }
            }

            val updatedTime = formatTime(nowMinutes)
            views.setTextViewText(R.id.tvHeaderDay, dayLabel)
            views.setTextViewText(R.id.tvDaySchedule, scheduleText)
            views.setTextViewText(
                R.id.tvUpdatedAt,
                if (isToday) "обн. $updatedTime • день: сменить" else "обн. $updatedTime • статус: сегодня"
            )

            val cycleIntent = Intent(context, WidgetActionActivity::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                putExtra(EXTRA_ACTION_MODE, MODE_CYCLE_DAY)
            }
            val cyclePendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId * 10 + 1,
                cycleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.tvHeaderDay, cyclePendingIntent)

            val refreshIntent = Intent(context, WidgetActionActivity::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                putExtra(EXTRA_ACTION_MODE, MODE_REFRESH_TODAY)
            }
            val refreshPendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId * 10 + 2,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.tvStatusBadge, refreshPendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun findNextSchoolDay(fromDay: Int): Int {
            val startIdx = dayOrder.indexOf(fromDay).coerceAtLeast(0)
            for (step in 1..dayOrder.size) {
                val candidate = dayOrder[(startIdx + step) % dayOrder.size]
                if (!weeklySchedule[candidate].isNullOrEmpty()) {
                    return candidate
                }
            }
            return Calendar.MONDAY
        }

        private fun getShortDayName(dayOfWeek: Int): String {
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
                leftMin <= 5 -> "⚡ Почти финиш — ещё чуть-чуть до звонка!"
                lessonNumber == 1 -> "🔥 Первый пошёл — разгон на максимум!"
                else -> "🎧 Тащим урок — держим вайб до звонка"
            }
        }

        private fun getBreakMood(isBeforeFirstLesson: Boolean, untilMin: Int, nowMinutes: Int): String {
            return when {
                isBeforeFirstLesson && nowMinutes < DEPARTURE_MINUTES -> {
                    val leftToGo = DEPARTURE_MINUTES - nowMinutes
                    "🚶 Собираемся — выход в 07:40 (через ${leftToGo} мин)"
                }
                isBeforeFirstLesson && untilMin <= 15 -> "🎒 Закидываем рюкзак — скоро старт!"
                isBeforeFirstLesson && nowMinutes < 9 * 60 -> "😴 Просыпаемся — утро только стартует"
                isBeforeFirstLesson -> "⚡ Скоро звонок — собираем мысли в кучу"
                untilMin <= 5 -> "🔔 Перемена на финише — заходим в класс"
                else -> "😎 Перерывчик — можно выдохнуть"
            }
        }

        private fun getFreeMood(
            isToday: Boolean,
            targetDay: Int,
            isEmpty: Boolean,
            nowMinutes: Int
        ): String {
            if (!isToday) {
                return if (isEmpty) "💤 Тут пусто — чилловый день" else "👀 Чекаем расписание заранее"
            }
            if (nowMinutes >= 21 * 60) {
                return "🌌 Поздний вечер — пора в оффлайн и спать"
            }
            if (nowMinutes < DEPARTURE_MINUTES) {
                return "🚶 Выход из дома в 07:40 — не проспи"
            }
            if (targetDay == Calendar.SATURDAY || targetDay == Calendar.SUNDAY) {
                return if (nowMinutes >= 18 * 60) {
                    "🌙 Вечер выходного — полный чилл"
                } else {
                    "🛋️ Выходной — никаких звонков и суеты"
                }
            }
            return if (nowMinutes >= 18 * 60) {
                "🌙 Уроки закрыты — вечер свободен"
            } else {
                "🎉 На сегодня всё — можно чиллить!"
            }
        }

        private fun formatTime(totalMinutes: Int): String {
            val h = totalMinutes / 60
            val m = totalMinutes % 60
            return String.format("%02d:%02d", h, m)
        }
    }

    private data class Lesson(
        val number: Int,
        val title: String,
        val startMinutes: Int,
        val endMinutes: Int
    )

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }
}
