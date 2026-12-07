package com.example.schedule5v

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.view.View
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class LessonItem(
    val number: Int,
    val subject: String,
    val startMin: Int,
    val endMin: Int,
    val timeLabel: String,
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

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        when (intent.action) {
            ACTION_CYCLE_DAY -> {
                val currentOffset = prefs.getInt(KEY_DAY_OFFSET, 0)
                val nextOffset = (currentOffset + 1) % 7
                prefs.edit().putInt(KEY_DAY_OFFSET, nextOffset).apply()
                refreshAll(context)
            }
            ACTION_TOGGLE_MODE -> {
                val showHw = readBooleanPref(prefs, KEY_SHOW_HW, false)
                prefs.edit().putBoolean(KEY_SHOW_HW, !showHw).apply()
                refreshAll(context)
            }
        }
    }

    companion object {
        const val PREFS_NAME = "schedule_5v_prefs"
        const val KEY_DAY_OFFSET = "day_offset"
        const val KEY_SHOW_HW = "show_hw"
        const val KEY_HW_PREFIX = "hw_"
        const val KEY_DEPARTURE_MIN = "departure_min"
        const val DEFAULT_DEPARTURE_MIN = 7 * 60 + 40

        const val ACTION_CYCLE_DAY = "com.example.schedule5v.ACTION_CYCLE_DAY"
        const val ACTION_TOGGLE_MODE = "com.example.schedule5v.ACTION_TOGGLE_MODE"

        fun formatMinutes(minutes: Int): String {
            val safe = ((minutes % (24 * 60)) + (24 * 60)) % (24 * 60)
            return String.format(Locale.getDefault(), "%02d:%02d", safe / 60, safe % 60)
        }

        fun getDepartureMinutes(prefs: SharedPreferences): Int {
            val stored = prefs.getInt(KEY_DEPARTURE_MIN, DEFAULT_DEPARTURE_MIN)
            return if (stored in 0..(24 * 60 - 1)) stored else DEFAULT_DEPARTURE_MIN
        }

        fun readBooleanPref(
            prefs: SharedPreferences,
            key: String,
            defaultValue: Boolean
        ): Boolean {
            return try {
                prefs.getBoolean(key, defaultValue)
            } catch (_: ClassCastException) {
                val raw = prefs.getString(key, null)?.trim()?.lowercase(Locale.getDefault())
                when (raw) {
                    "true", "1", "yes", "on" -> true
                    "false", "0", "no", "off" -> false
                    else -> defaultValue
                }
            }
        }

        fun refreshAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, ScheduleWidgetProvider::class.java)
            val ids = mgr.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                for (id in ids) {
                    updateAppWidget(context, mgr, id)
                }
            }
        }

        fun subjectEmoji(subject: String): String {
            val s = subject.lowercase(Locale.getDefault())
            return when {
                "русск" in s -> "✍️"
                "литер" in s -> "📖"
                "матем" in s || "алгеб" in s || "геом" in s -> "📐"
                "биол" in s -> "🌿"
                "истор" in s -> "🏛️"
                "геогр" in s -> "🌍"
                "англ" in s || "иностр" in s || "яз" in s -> "🗣️"
                "физк" in s || "физра" in s -> "🏃"
                "изо" in s || "рисов" in s -> "🎨"
                "музык" in s -> "🎵"
                "труд" in s || "технол" in s -> "🛠️"
                "информ" in s -> "💻"
                "класс" in s -> "🧭"
                "окруж" in s || "естеств" in s -> "🔬"
                "обж" in s || "безопасн" in s -> "🛡️"
                else -> "📘"
            }
        }

        fun winterMoodLine(nowMin: Int, lessonsCount: Int, streak: Int): String {
            val flamePart = if (streak > 0) "🔥 $streak дн." else "🔥 1 дн."
            val moodPart = when {
                lessonsCount == 0 -> "❄️ Снежный выходной"
                nowMin < 8 * 60 -> "🧊 Морозное утро"
                nowMin in (8 * 60)..(14 * 60 + 30) -> "🌨️ Зимний ритм"
                else -> "✨ Тихий снежный вечер"
            }
            return "$flamePart · $moodPart"
        }

        fun snowfallStatusLine(nowMin: Int, lessonsCount: Int): String {
            return when {
                lessonsCount == 0 -> "❄️ Снег кружит за окном · лёгкий снегопад"
                nowMin < 8 * 60 -> "🌨️ Утренний иней и мягкий снег на стекле"
                nowMin in (8 * 60)..(14 * 60 + 30) -> "❄️ Зимний снегопад · держим учебный ритм"
                else -> "✨ Вечерний снег · время для тёплого отдыха"
            }
        }

        fun milestoneLine(
            dayOffset: Int,
            nowMin: Int,
            lessons: List<LessonItem>,
            activeLesson: LessonItem?,
            nextLesson: LessonItem?
        ): String {
            if (lessons.isEmpty()) {
                return "❄️ Сегодня без уроков — отдыхаем"
            }
            if (dayOffset != 0) {
                val firstStart = lessons.first().startMin
                val lastEnd = lessons.last().endMin
                return "🕒 Уроки ${formatMinutes(firstStart)}–${formatMinutes(lastEnd)} · всего ${lessons.size}"
            }
            if (activeLesson != null) {
                val left = (activeLesson.endMin - nowMin).coerceAtLeast(0)
                return "⏳ До звонка с урока: ${left} мин"
            }
            if (nextLesson != null) {
                val until = (nextLesson.startMin - nowMin).coerceAtLeast(0)
                return "⏳ До след. урока: ${until} мин"
            }
            val lastEnd = lessons.last().endMin
            return if (nowMin < lastEnd) {
                val untilEnd = lastEnd - nowMin
                "⏳ До конца всех уроков: ${untilEnd / 60}ч ${untilEnd % 60}м"
            } else {
                "❄️ Все уроки на сегодня позади"
            }
        }

        fun focusNoteLine(
            dayOffset: Int,
            nowMin: Int,
            departureMin: Int,
            lessons: List<LessonItem>,
            hwCount: Int
        ): String {
            val depStr = formatMinutes(departureMin)
            return when {
                lessons.isEmpty() -> "❄️ Свободный день: можно спокойно разобрать ДЗ и отдохнуть"
                dayOffset == 0 && nowMin < departureMin -> "🧤 Сборы к $depStr: проверь сменку, тетради и тёплые вещи"
                hwCount == 0 -> "📝 ДЗ пока не записаны — тапни по расписанию, чтобы добавить"
                hwCount < lessons.size -> "⚡ Записано ДЗ: $hwCount из ${lessons.size} — проверь оставшиеся уроки"
                else -> "✨ Все ДЗ на день записаны ($hwCount/${lessons.size}) — отличный темп"
            }
        }

        fun getLessonsForDayOfWeek(dayOfWeek: Int): List<LessonItem> {
            return when (dayOfWeek) {
                Calendar.MONDAY -> listOf(
                    LessonItem(1, "Русский язык", 8 * 60, 8 * 60 + 40, "08:00–08:40", "41к"),
                    LessonItem(2, "Классный час", 9 * 60, 9 * 60 + 40, "09:00–09:40"),
                    LessonItem(3, "История", 10 * 60, 10 * 60 + 40, "10:00–10:40", "79к"),
                    LessonItem(4, "Литература", 11 * 60, 11 * 60 + 40, "11:00–11:40", "41к"),
                    LessonItem(5, "ИЗО", 12 * 60, 12 * 60 + 40, "12:00–12:40", "75к"),
                    LessonItem(6, "Физкультура", 12 * 60 + 50, 13 * 60 + 30, "12:50–13:30", "18к"),
                    LessonItem(7, "Биология", 13 * 60 + 40, 14 * 60 + 20, "13:40–14:20", "50к")
                )
                Calendar.TUESDAY -> listOf(
                    LessonItem(1, "Математика", 8 * 60, 8 * 60 + 40, "08:00–08:40"),
                    LessonItem(2, "Русский язык", 8 * 60 + 50, 9 * 60 + 30, "08:50–09:30"),
                    LessonItem(3, "Английский язык", 9 * 60 + 40, 10 * 60 + 20, "09:40–10:20"),
                    LessonItem(4, "География", 10 * 60 + 35, 11 * 60 + 15, "10:35–11:15"),
                    LessonItem(5, "Технология", 11 * 60 + 25, 12 * 60 + 5, "11:25–12:05"),
                    LessonItem(6, "Физкультура", 12 * 60 + 15, 12 * 60 + 55, "12:15–12:55")
                )
                Calendar.WEDNESDAY -> listOf(
                    LessonItem(1, "Математика", 8 * 60, 8 * 60 + 40, "08:00–08:40"),
                    LessonItem(2, "Литература", 8 * 60 + 50, 9 * 60 + 30, "08:50–09:30"),
                    LessonItem(3, "Биология", 9 * 60 + 40, 10 * 60 + 20, "09:40–10:20"),
                    LessonItem(4, "История", 10 * 60 + 35, 11 * 60 + 15, "10:35–11:15"),
                    LessonItem(5, "Русский язык", 11 * 60 + 25, 12 * 60 + 5, "11:25–12:05"),
                    LessonItem(6, "Музыка", 12 * 60 + 15, 12 * 60 + 55, "12:15–12:55")
                )
                Calendar.THURSDAY -> listOf(
                    LessonItem(1, "Русский язык", 8 * 60, 8 * 60 + 40, "08:00–08:40"),
                    LessonItem(2, "Математика", 8 * 60 + 50, 9 * 60 + 30, "08:50–09:30"),
                    LessonItem(3, "Английский язык", 9 * 60 + 40, 10 * 60 + 20, "09:40–10:20"),
                    LessonItem(4, "Окружающий мир", 10 * 60 + 35, 11 * 60 + 15, "10:35–11:15"),
                    LessonItem(5, "ИЗО", 11 * 60 + 25, 12 * 60 + 5, "11:25–12:05")
                )
                Calendar.FRIDAY -> listOf(
                    LessonItem(1, "Математика", 8 * 60, 8 * 60 + 40, "08:00–08:40"),
                    LessonItem(2, "Русский язык", 8 * 60 + 50, 9 * 60 + 30, "08:50–09:30"),
                    LessonItem(3, "История", 9 * 60 + 40, 10 * 60 + 20, "09:40–10:20"),
                    LessonItem(4, "Литература", 10 * 60 + 35, 11 * 60 + 15, "10:35–11:15"),
                    LessonItem(5, "Физкультура", 11 * 60 + 25, 12 * 60 + 5, "11:25–12:05"),
                    LessonItem(6, "Классный час", 12 * 60 + 15, 12 * 60 + 55, "12:15–12:55")
                )
                else -> emptyList()
            }
        }

        fun dayShortName(dayOfWeek: Int): String = when (dayOfWeek) {
            Calendar.MONDAY -> "Пн"
            Calendar.TUESDAY -> "Вт"
            Calendar.WEDNESDAY -> "Ср"
            Calendar.THURSDAY -> "Чт"
            Calendar.FRIDAY -> "Пт"
            Calendar.SATURDAY -> "Сб"
            else -> "Вс"
        }

        fun dayFullName(dayOfWeek: Int): String = when (dayOfWeek) {
            Calendar.MONDAY -> "Понедельник"
            Calendar.TUESDAY -> "Вторник"
            Calendar.WEDNESDAY -> "Среда"
            Calendar.THURSDAY -> "Четверг"
            Calendar.FRIDAY -> "Пятница"
            Calendar.SATURDAY -> "Суббота"
            else -> "Воскресенье"
        }

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val dayOffset = prefs.getInt(KEY_DAY_OFFSET, 0)
            val showHw = readBooleanPref(prefs, KEY_SHOW_HW, false)
            val streak = prefs.getInt("flame_streak", 1).coerceAtLeast(1)
            val departureMin = getDepartureMinutes(prefs)
            val departureStr = formatMinutes(departureMin)

            val nowCal = Calendar.getInstance()
            val nowMin = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)

            val targetCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
            val targetDow = targetCal.get(Calendar.DAY_OF_WEEK)
            val lessons = getLessonsForDayOfWeek(targetDow)

            val views = RemoteViews(context.packageName, R.layout.widget_schedule_5v)

            val relTag = if (dayOffset == 0) "Сегодня" else dayShortName(targetDow)
            views.setTextViewText(
                R.id.tvHeaderDay,
                "❄️ 5В · ${dayFullName(targetDow)} · $relTag ↻"
            )
            views.setTextViewText(R.id.tvStatusBadge, if (showHw) "❄️ ДЗ" else "🌨️ УРОКИ")
            views.setTextViewText(R.id.tvWinterMood, winterMoodLine(nowMin, lessons.size, streak))
            views.setTextViewText(R.id.tvSnowfallLine, snowfallStatusLine(nowMin, lessons.size))

            val activeLesson = if (dayOffset == 0) {
                lessons.firstOrNull { nowMin in it.startMin..it.endMin }
            } else null

            val nextLesson = if (dayOffset == 0 && activeLesson == null) {
                lessons.firstOrNull { nowMin < it.startMin }
            } else null

            views.setTextViewText(
                R.id.tvNextMilestone,
                milestoneLine(dayOffset, nowMin, lessons, activeLesson, nextLesson)
            )

            if (activeLesson != null) {
                val left = (activeLesson.endMin - nowMin).coerceAtLeast(0)
                val total = (activeLesson.endMin - activeLesson.startMin).coerceAtLeast(1)
                val pct = (((nowMin - activeLesson.startMin).toFloat() / total) * 100f)
                    .toInt().coerceIn(0, 100)
                val em = subjectEmoji(activeLesson.subject)
                views.setTextViewText(
                    R.id.tvCurrentLesson,
                    "❄️ Сейчас $em ${activeLesson.subject} · ${left} мин"
                )
                views.setProgressBar(R.id.pbLessonProgress, 100, pct, false)
                views.setViewVisibility(R.id.pbLessonProgress, View.VISIBLE)
            } else if (nextLesson != null) {
                val em = subjectEmoji(nextLesson.subject)
                views.setTextViewText(
                    R.id.tvCurrentLesson,
                    "🌨️ Далее $em ${nextLesson.subject} в ${nextLesson.timeLabel.substringBefore("–")}"
                )
                views.setViewVisibility(R.id.pbLessonProgress, View.GONE)
            } else {
                views.setTextViewText(
                    R.id.tvCurrentLesson,
                    if (lessons.isEmpty()) "❄️ Снежный выходной · отдыхаем" else "🧊 Уроки завершены · зимний вечер"
                )
                views.setViewVisibility(R.id.pbLessonProgress, View.GONE)
            }

            val departureText = if (dayOffset == 0 && nowMin < departureMin) {
                val diff = departureMin - nowMin
                "🧤 Выход в $departureStr · через ${diff / 60}ч ${diff % 60}м"
            } else {
                "🧤 Выход: $departureStr · старт 08:00"
            }
            views.setTextViewText(R.id.tvDepartureLine, departureText)

            val hwCount = lessons.count { item ->
                !prefs.getString("$KEY_HW_PREFIX${targetDow}_${item.number}", "")?.trim().isNullOrEmpty()
            }

            if (lessons.isEmpty()) {
                views.setTextViewText(R.id.tvDaySchedule, "Снегопад и свободный день — отдыхаем ❄️")
            } else {
                val lines = lessons.map { item ->
                    val em = subjectEmoji(item.subject)
                    val mark = if (activeLesson?.number == item.number) "❄️ " else ""
                    val room = if (item.roomOrNote.isNotBlank()) " (${item.roomOrNote})" else ""
                    val hw = prefs.getString("$KEY_HW_PREFIX${targetDow}_${item.number}", "")?.trim().orEmpty()
                    if (showHw) {
                        val hwShort = if (hw.isNotEmpty()) "— $hw" else "— нет ДЗ"
                        "$mark${item.number}. $em ${item.subject} $hwShort"
                    } else {
                        val hwDot = if (hw.isNotEmpty()) " 📝" else ""
                        "$mark${item.number}. $em ${item.subject}$room · ${item.timeLabel}$hwDot"
                    }
                }
                views.setTextViewText(R.id.tvDaySchedule, lines.joinToString("\n"))
            }

            views.setTextViewText(
                R.id.tvDayFocusNote,
                focusNoteLine(dayOffset, nowMin, departureMin, lessons, hwCount)
            )

            if (showHw && lessons.isNotEmpty()) {
                views.setViewVisibility(R.id.tvDayHomeworkSummary, View.VISIBLE)
                views.setTextViewText(
                    R.id.tvDayHomeworkSummary,
                    "❄️ ДЗ (${dayShortName(targetDow)}): $hwCount из ${lessons.size}"
                )
            } else {
                views.setViewVisibility(R.id.tvDayHomeworkSummary, View.GONE)
            }

            val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            views.setTextViewText(
                R.id.tvUpdatedAt,
                "❄️ $timeStr · тап по дню или бейджу"
            )

            val cycleIntent = Intent(context, ScheduleWidgetProvider::class.java).apply {
                action = ACTION_CYCLE_DAY
            }
            val cyclePi = PendingIntent.getBroadcast(
                context,
                appWidgetId * 10 + 1,
                cycleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.tvHeaderDay, cyclePi)

            val modeIntent = Intent(context, ScheduleWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE_MODE
            }
            val modePi = PendingIntent.getBroadcast(
                context,
                appWidgetId * 10 + 2,
                modeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.tvStatusBadge, modePi)

            val appIntent = Intent(context, MainActivity::class.java)
            val appPi = PendingIntent.getActivity(
                context,
                appWidgetId * 10 + 3,
                appIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.tvDaySchedule, appPi)
            views.setOnClickPendingIntent(R.id.tvDayFocusNote, appPi)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
