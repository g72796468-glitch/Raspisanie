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
        const val KEY_DEPARTURE_ENABLED = "departure_enabled"
        const val KEY_DEPARTURE_MINUTES = "departure_minutes"
        const val DEFAULT_DEPARTURE_MINUTES = 7 * 60 + 40 // 07:40

        const val MODE_SCHEDULE = "schedule"
        const val MODE_DEPARTURE = "departure"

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

        val lessonsByDay: Map<Int, List<WidgetLesson>> = mapOf(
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

        fun getDayName(day: Int): String = dayFullNames[day] ?: "Понедельник"

        fun getDepartureMinutes(context: Context): Int {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getInt(KEY_DEPARTURE_MINUTES, DEFAULT_DEPARTURE_MINUTES).coerceIn(0, 23 * 60 + 59)
        }

        fun setDepartureMinutes(context: Context, minutes: Int) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putInt(KEY_DEPARTURE_MINUTES, minutes.coerceIn(0, 23 * 60 + 59)).apply()
            refreshAllWidgets(context)
        }

        fun getHomework(context: Context, day: Int, lessonNumber: Int): String {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getString("hw_day_${day}_lesson_$lessonNumber", "").orEmpty().trim()
        }

        fun setHomework(context: Context, day: Int, lessonNumber: Int, homework: String) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val key = "hw_day_${day}_lesson_$lessonNumber"
            val cleaned = homework.trim()
            if (cleaned.isEmpty()) {
                prefs.edit().remove(key).apply()
            } else {
                prefs.edit().putString(key, cleaned).apply()
            }
            refreshAllWidgets(context)
        }

        fun getDayHomeworkSummary(context: Context, day: Int): String {
            val dayLessons = lessonsByDay[day].orEmpty()
            val items = dayLessons.mapNotNull { lesson ->
                val hw = getHomework(context, day, lesson.number)
                if (hw.isNotEmpty()) "• ${lesson.number}. ${lesson.subject}: $hw" else null
            }
            return if (items.isEmpty()) "" else "📚 ДЗ на день:\n" + items.joinToString("\n")
        }

        fun refreshAllWidgets(context: Context) {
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
                else -> 1
            }
        }

        private fun nextMinuteTriggerMillis(): Long {
            val cal = Calendar.getInstance().apply {
                set(Calendar.SECOND, 1)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.MINUTE, 1)
            }
            return cal.timeInMillis
        }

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
            val triggerAt = nextMinuteTriggerMillis()
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (alarmManager.canScheduleExactAlarms()) {
                        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC, triggerAt, pendingIntent)
                    } else {
                        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, triggerAt, pendingIntent)
                    }
                } else {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC, triggerAt, pendingIntent)
                }
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, triggerAt, pendingIntent)
            }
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
            val departureMinutes = getDepartureMinutes(context)
            val departureFormatted = formatTime(departureMinutes)

            val now = Calendar.getInstance()
            val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
            val todayDay = mapCalendarDayToSchoolDay(now.get(Calendar.DAY_OF_WEEK))

            val savedDay = prefs.getInt(KEY_SELECTED_DAY, 0)
            val activeDay = if (savedDay in 1..7) savedDay else todayDay
            val fullDayName = getDayName(activeDay)
            val isToday = activeDay == todayDay
            val isWeekend = activeDay == 6 || activeDay == 7
            val dayLessons = lessonsByDay[activeDay].orEmpty()

            val activeLesson = dayLessons.firstOrNull { nowMinutes in it.startMinutes until it.endMinutes }
            val prevLesson = dayLessons.lastOrNull { it.endMinutes <= nowMinutes }
            val nextLesson = dayLessons.firstOrNull { nowMinutes < it.startMinutes }
            val firstLesson = dayLessons.firstOrNull()
            val lastLesson = dayLessons.lastOrNull()

            val focusLesson = activeLesson ?: nextLesson ?: firstLesson
            val focusHomework = if (focusLesson != null) {
                getHomework(context, activeDay, focusLesson.number)
            } else {
                ""
            }
            val dayHomeworkSummary = getDayHomeworkSummary(context, activeDay)

            val views = RemoteViews(context.packageName, R.layout.widget_schedule_5v)

            val updatedStamp = "${now.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')}:${
                now.get(Calendar.MINUTE).toString().padStart(2, '0')
            }"
            val daySuffix = if (isToday) " • Сегодня" else ""

            if (mode == MODE_DEPARTURE) {
                val leftToDeparture = departureMinutes - nowMinutes
                val headerText = "✦ 5В • $fullDayName$daySuffix • ВЫХОД $departureFormatted ↻"
                val badgeText = when {
                    leftToDeparture > 0 -> "СТАРТ ЧЕРЕЗ $leftToDeparture МИН"
                    departureEnabled -> "СИГНАЛ $departureFormatted • ПОРА"
                    else -> "$departureFormatted • РЕЖИМ"
                }
                val currentLessonText = if (leftToDeparture > 0) {
                    "Выход в $departureFormatted • собираемся без суеты"
                } else {
                    "$departureFormatted на часах • пора вылетать в школу"
                }
                val departureLineText = if (departureEnabled) {
                    "🚶 Выход $departureFormatted • пинг ВКЛ"
                } else {
                    "🚶 Выход $departureFormatted • пинг ВЫКЛ"
                }
                val firstLessonHw = if (firstLesson != null) {
                    getHomework(context, activeDay, firstLesson.number)
                } else {
                    ""
                }
                val firstLessonInfo = if (firstLesson != null) {
                    val hwPart = if (firstLessonHw.isNotEmpty()) " • ДЗ: $firstLessonHw" else ""
                    "1-й: ${firstLesson.subject} (${formatTime(firstLesson.startMinutes)})$hwPart"
                } else {
                    "Сегодня полный чилл"
                }
                val moodLineText = "🎒 Рюкзак, сменка, ключ • $firstLessonInfo"

                val progressValue = if (nowMinutes < departureMinutes) {
                    val startWindow = (departureMinutes - 70).coerceAtLeast(0)
                    val total = (departureMinutes - startWindow).coerceAtLeast(1)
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
                views.setViewVisibility(R.id.tvDayHomeworkSummary, View.GONE)
            } else {
                val isBreak = isToday && !isWeekend && activeLesson == null && prevLesson != null && nextLesson != null
                val headerText = "✦ 5В • $fullDayName$daySuffix ↻"
                val badgeText = when {
                    isWeekend -> "ЧИЛЛ-ДЕНЬ"
                    !isToday -> "УРОКОВ: ${dayLessons.size}"
                    activeLesson != null -> "УРОК ${activeLesson.number}/${dayLessons.size}"
                    isBreak -> "ПЕРЕМЕНА • ЧИЛЛ"
                    nextLesson != null -> "ЖДЁМ СТАРТ"
                    else -> "УРОКИ ВСЁ"
                }
                val currentLessonText = when {
                    isWeekend -> "Выходной • полный чилл, уроков нет"
                    !isToday -> "Чекнул $fullDayName • уроков: ${dayLessons.size}"
                    activeLesson != null -> {
                        val left = activeLesson.endMinutes - nowMinutes
                        val finishNote = if (left <= 5) "финишная прямая ($left мин)" else "осталось $left мин"
                        "Вайб урока ${activeLesson.number}: ${activeLesson.subject} • $finishNote"
                    }
                    isBreak -> {
                        val leftBreak = nextLesson!!.startMinutes - nowMinutes
                        "Перемена ($leftBreak мин) • чиллим до ${formatTime(nextLesson.startMinutes)}"
                    }
                    nextLesson != null -> {
                        "Скоро старт: ${nextLesson.number}. ${nextLesson.subject} в ${formatTime(nextLesson.startMinutes)}"
                    }
                    else -> "Уроки всё • можно выдохнуть"
                }

                val nextOrEndLine = when {
                    focusHomework.isNotEmpty() && focusLesson != null ->
                        "📝 ДЗ (${focusLesson.number}. ${focusLesson.subject}): $focusHomework"
                    isWeekend -> "🎒 Домашки нет, отдыхаем на полную"
                    !isToday && lastLesson != null ->
                        "🕒 Финиш дня: ${formatTime(lastLesson.endMinutes)} • тап по дню крутит дни"
                    activeLesson != null && nextLesson != null ->
                        "⏭ Далее: ${nextLesson.number}. ${nextLesson.subject} (${formatTime(nextLesson.startMinutes)})"
                    activeLesson != null && lastLesson != null ->
                        "🏁 Финал дня в ${formatTime(lastLesson.endMinutes)} (${(lastLesson.endMinutes - nowMinutes).coerceAtLeast(0)} мин)"
                    isBreak && nextLesson != null ->
                        "⏭ Следующий: ${nextLesson.number}. ${nextLesson.subject} в ${formatTime(nextLesson.startMinutes)}"
                    nextLesson != null ->
                        "🎒 Проверь рюкзак и сменку перед стартом"
                    else ->
                        "✨ День закрыт — свободный вечер"
                }

                val scheduleText = if (isWeekend) {
                    "Суббота и воскресенье — чиллим без уроков."
                } else {
                    dayLessons.joinToString("\n") { lesson ->
                        val mark = if (isToday && activeLesson?.number == lesson.number) "▶ " else "  "
                        val hw = getHomework(context, activeDay, lesson.number)
                        val hwBadge = if (hw.isNotEmpty()) "  [ДЗ: $hw]" else ""
                        "$mark${lesson.number}. ${lesson.subject}  •  ${formatTime(lesson.startMinutes)}–${formatTime(lesson.endMinutes)}$hwBadge"
                    }
                }

                val progressValue = when {
                    !isToday || isWeekend -> 0
                    activeLesson != null -> {
                        val total = (activeLesson.endMinutes - activeLesson.startMinutes).coerceAtLeast(1)
                        val elapsed = (nowMinutes - activeLesson.startMinutes).coerceIn(0, total)
                        (elapsed * 100) / total
                    }
                    isBreak -> {
                        val breakStart = prevLesson!!.endMinutes
                        val breakEnd = nextLesson!!.startMinutes
                        val total = (breakEnd - breakStart).coerceAtLeast(1)
                        val elapsed = (nowMinutes - breakStart).coerceIn(0, total)
                        (elapsed * 100) / total
                    }
                    else -> 0
                }

                views.setTextViewText(R.id.tvHeaderDay, headerText)
                views.setTextViewText(R.id.tvStatusBadge, badgeText)
                views.setTextViewText(R.id.tvCurrentLesson, currentLessonText)
                views.setProgressBar(R.id.pbLessonProgress, 100, progressValue, false)
                views.setViewVisibility(R.id.tvDepartureLine, View.GONE)
                views.setTextViewText(R.id.tvMoodLine, nextOrEndLine)
                views.setViewVisibility(R.id.tvDaySchedule, View.VISIBLE)
                views.setTextViewText(R.id.tvDaySchedule, scheduleText)

                if (dayHomeworkSummary.isNotEmpty()) {
                    views.setViewVisibility(R.id.tvDayHomeworkSummary, View.VISIBLE)
                    views.setTextViewText(R.id.tvDayHomeworkSummary, dayHomeworkSummary)
                } else {
                    views.setViewVisibility(R.id.tvDayHomeworkSummary, View.GONE)
                }
            }

            views.setTextViewText(R.id.tvUpdatedAt, "Обновлено в $updatedStamp • тап по бейджу меняет режим")

            val cycleDayIntent = Intent(context, ScheduleWidgetProvider::class.java).apply {
                action = ACTION_CYCLE_DAY
            }
            val cycleDayPending = PendingIntent.getBroadcast(
                context,
                appWidgetId * 10 + 1,
                cycleDayIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.tvHeaderDay, cycleDayPending)

            val toggleModeIntent = Intent(context, ScheduleWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE_MODE
            }
            val toggleModePending = PendingIntent.getBroadcast(
                context,
                appWidgetId * 10 + 3,
                toggleModeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.tvStatusBadge, toggleModePending)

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

        fun formatTime(totalMinutes: Int): String {
            val h = (totalMinutes / 60).toString().padStart(2, '0')
            val m = (totalMinutes % 60).toString().padStart(2, '0')
            return "$h:$m"
        }
    }
}
