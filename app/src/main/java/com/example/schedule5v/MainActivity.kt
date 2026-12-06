package com.example.schedule5v

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Calendar

class MainActivity : Activity() {

    data class LessonItem(
        val number: Int,
        val subject: String,
        val startMinutes: Int,
        val endMinutes: Int
    )

    private val departureMinutes = ScheduleWidgetProvider.DEPARTURE_MINUTES // 07:40
    private val keyDepartureEnabled = ScheduleWidgetProvider.KEY_DEPARTURE_ENABLED

    private val dayNames = mapOf(
        1 to "Понедельник",
        2 to "Вторник",
        3 to "Среда",
        4 to "Четверг",
        5 to "Пятница",
        6 to "Суббота",
        7 to "Воскресенье"
    )

    private val scheduleByDay: Map<Int, List<LessonItem>> = mapOf(
        1 to listOf(
            LessonItem(1, "рус.яз (41)", 8 * 60, 8 * 60 + 40),
            LessonItem(2, "классный час", 8 * 60 + 50, 9 * 60 + 30),
            LessonItem(3, "история (79)", 9 * 60 + 45, 10 * 60 + 25),
            LessonItem(4, "литература (41)", 10 * 60 + 40, 11 * 60 + 20),
            LessonItem(5, "ИЗО (75)", 11 * 60 + 35, 12 * 60 + 15),
            LessonItem(6, "физ-ра (18)", 12 * 60 + 25, 13 * 60 + 5),
            LessonItem(7, "биология (50)", 13 * 60 + 15, 13 * 60 + 55)
        ),
        2 to listOf(
            LessonItem(1, "рус.яз (41)", 8 * 60, 8 * 60 + 40),
            LessonItem(2, "история (79)", 8 * 60 + 50, 9 * 60 + 30),
            LessonItem(3, "рус.яз (41)", 9 * 60 + 45, 10 * 60 + 25),
            LessonItem(4, "анг.яз (63,28)", 10 * 60 + 40, 11 * 60 + 20),
            LessonItem(5, "инф.тех (74)", 11 * 60 + 35, 12 * 60 + 15),
            LessonItem(6, "математика (49)", 12 * 60 + 25, 13 * 60 + 5)
        ),
        3 to listOf(
            LessonItem(1, "математика (49)", 8 * 60, 8 * 60 + 40),
            LessonItem(2, "география (51)", 8 * 60 + 50, 9 * 60 + 30),
            LessonItem(3, "труд(тех) (56,27)", 9 * 60 + 45, 10 * 60 + 25),
            LessonItem(4, "труд(тех) (56,27)", 10 * 60 + 40, 11 * 60 + 20),
            LessonItem(5, "история (79)", 11 * 60 + 35, 12 * 60 + 15),
            LessonItem(6, "литература (41)", 12 * 60 + 25, 13 * 60 + 5)
        ),
        4 to listOf(
            LessonItem(1, "литература (41)", 8 * 60, 8 * 60 + 40),
            LessonItem(2, "анг.яз (63,28)", 8 * 60 + 50, 9 * 60 + 30),
            LessonItem(3, "рус.яз (41)", 9 * 60 + 45, 10 * 60 + 25),
            LessonItem(4, "музыка (22)", 10 * 60 + 40, 11 * 60 + 20),
            LessonItem(5, "математика (49)", 11 * 60 + 35, 12 * 60 + 15)
        ),
        5 to listOf(
            LessonItem(1, "наг.гео (75)", 8 * 60, 8 * 60 + 40),
            LessonItem(2, "анг.яз (63,28)", 8 * 60 + 50, 9 * 60 + 30),
            LessonItem(3, "математика (49)", 9 * 60 + 45, 10 * 60 + 25),
            LessonItem(4, "математика (49)", 10 * 60 + 40, 11 * 60 + 20),
            LessonItem(5, "рус.яз (41)", 11 * 60 + 35, 12 * 60 + 15),
            LessonItem(6, "физ-ра (18)", 12 * 60 + 25, 13 * 60 + 5)
        ),
        6 to emptyList(),
        7 to emptyList()
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestNotificationPermissionIfNeeded()
        ScheduleNotifier.ensureChannel(this)

        val prefs = getSharedPreferences(ScheduleWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
        var departureEnabled = prefs.getBoolean(keyDepartureEnabled, true)
        var widgetMode = prefs.getString(
            ScheduleWidgetProvider.KEY_WIDGET_MODE,
            ScheduleWidgetProvider.MODE_SCHEDULE
        ) ?: ScheduleWidgetProvider.MODE_SCHEDULE

        val now = Calendar.getInstance()
        val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val todayCode = mapCalendarDayToSchoolDay(now.get(Calendar.DAY_OF_WEEK))

        var selectedDayCode = prefs.getInt(ScheduleWidgetProvider.KEY_SELECTED_DAY, 0)
        if (selectedDayCode !in 1..7) {
            selectedDayCode = todayCode
        }

        val scrollView = ScrollView(this)
        scrollView.setBackgroundColor(Color.parseColor("#070B12"))

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(44, 60, 44, 60)

        val titleView = TextView(this)
        titleView.text = "Расписание 5В"
        titleView.setTextColor(Color.parseColor("#F8FAFC"))
        titleView.textSize = 26f

        val dayLabelView = TextView(this)
        dayLabelView.setTextColor(Color.parseColor("#A5F3FC"))
        dayLabelView.textSize = 16f
        dayLabelView.setPadding(0, 8, 0, 4)

        val subtitleView = TextView(this)
        subtitleView.setTextColor(Color.parseColor("#38BDF8"))
        subtitleView.textSize = 15f
        subtitleView.setPadding(0, 4, 0, 20)

        val lessonsContainer = LinearLayout(this)
        lessonsContainer.orientation = LinearLayout.VERTICAL

        val cycleDayButton = Button(this)
        cycleDayButton.setTextColor(Color.parseColor("#F8FAFC"))
        cycleDayButton.setBackgroundColor(Color.parseColor("#1D4ED8"))
        cycleDayButton.gravity = Gravity.CENTER
        cycleDayButton.setPadding(32, 22, 32, 22)

        val todayDayButton = Button(this)
        todayDayButton.text = "Вернуть на сегодня"
        todayDayButton.setTextColor(Color.parseColor("#F8FAFC"))
        todayDayButton.setBackgroundColor(Color.parseColor("#1E293B"))
        todayDayButton.gravity = Gravity.CENTER
        todayDayButton.setPadding(32, 20, 32, 20)

        val switchModeButton = Button(this)
        switchModeButton.setTextColor(Color.parseColor("#070B12"))
        switchModeButton.setBackgroundColor(Color.parseColor("#38BDF8"))
        switchModeButton.gravity = Gravity.CENTER
        switchModeButton.setPadding(32, 22, 32, 22)

        val toggleDepartureButton = Button(this)
        toggleDepartureButton.setTextColor(Color.parseColor("#F8FAFC"))
        toggleDepartureButton.setBackgroundColor(Color.parseColor("#1E293B"))
        toggleDepartureButton.gravity = Gravity.CENTER
        toggleDepartureButton.setPadding(32, 20, 32, 20)

        fun renderAll() {
            val activeDay = if (selectedDayCode in 1..7) selectedDayCode else todayCode
            val dayName = dayNames[activeDay] ?: "Понедельник"
            val isToday = activeDay == todayCode
            val isWeekend = activeDay == 6 || activeDay == 7
            val dayLessons = scheduleByDay[activeDay].orEmpty()

            dayLabelView.text = if (isToday) {
                "День: $dayName (Сегодня)"
            } else {
                "День: $dayName"
            }
            cycleDayButton.text = "Сменить день (сейчас: $dayName)"
            switchModeButton.text = formatModeButtonText(widgetMode)
            toggleDepartureButton.text = formatDepartureToggleText(departureEnabled)
            subtitleView.text = buildStatusSummary(
                currentMinutes,
                departureEnabled,
                widgetMode,
                dayName,
                isToday,
                isWeekend,
                dayLessons
            )

            lessonsContainer.removeAllViews()

            if (isWeekend) {
                val weekendCard = LinearLayout(this)
                weekendCard.orientation = LinearLayout.VERTICAL
                weekendCard.setPadding(28, 24, 28, 24)
                weekendCard.setBackgroundColor(Color.parseColor("#111827"))

                val weekendTitle = TextView(this)
                weekendTitle.text = "Выходной день • Уроков нет"
                weekendTitle.setTextColor(Color.parseColor("#7DD3FC"))
                weekendTitle.textSize = 16f

                val weekendSub = TextView(this)
                weekendSub.text = "Нажми «Сменить день» или тапни по дню на виджете, чтобы перейти к Пн–Пт."
                weekendSub.setTextColor(Color.parseColor("#94A3B8"))
                weekendSub.textSize = 13f
                weekendSub.setPadding(0, 6, 0, 0)

                weekendCard.addView(weekendTitle)
                weekendCard.addView(weekendSub)
                lessonsContainer.addView(weekendCard)
                return
            }

            for (lesson in dayLessons) {
                val isActiveNow = isToday && currentMinutes in lesson.startMinutes..lesson.endMinutes
                val rowBg = if (isActiveNow) "#172554" else "#111827"
                val titleColor = if (isActiveNow) "#7DD3FC" else "#F8FAFC"
                val badge = if (isActiveNow) " • СЕЙЧАС" else ""
                val startStr = formatMinutes(lesson.startMinutes)
                val endStr = formatMinutes(lesson.endMinutes)

                val row = LinearLayout(this)
                row.orientation = LinearLayout.VERTICAL
                row.setPadding(28, 20, 28, 20)
                row.setBackgroundColor(Color.parseColor(rowBg))

                val lessonTitle = TextView(this)
                lessonTitle.text = "${lesson.number}. ${lesson.subject}$badge"
                lessonTitle.setTextColor(Color.parseColor(titleColor))
                lessonTitle.textSize = 16f

                val lessonTime = TextView(this)
                lessonTime.text = "$startStr —$endStr"
                lessonTime.setTextColor(Color.parseColor("#94A3B8"))
                lessonTime.textSize = 13f
                lessonTime.setPadding(0, 4, 0, 0)

                row.addView(lessonTitle)
                row.addView(lessonTime)

                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                params.bottomMargin = 14
                lessonsContainer.addView(row, params)
            }
        }

        cycleDayButton.setOnClickListener {
            selectedDayCode = if (selectedDayCode >= 7) 1 else selectedDayCode + 1
            prefs.edit().putInt(ScheduleWidgetProvider.KEY_SELECTED_DAY, selectedDayCode).apply()
            renderAll()
            refreshAllWidgets()
        }

        todayDayButton.setOnClickListener {
            selectedDayCode = todayCode
            prefs.edit().putInt(ScheduleWidgetProvider.KEY_SELECTED_DAY, 0).apply()
            renderAll()
            refreshAllWidgets()
        }

        switchModeButton.setOnClickListener {
            widgetMode = if (widgetMode == ScheduleWidgetProvider.MODE_SCHEDULE) {
                ScheduleWidgetProvider.MODE_DEPARTURE
            } else {
                ScheduleWidgetProvider.MODE_SCHEDULE
            }
            prefs.edit().putString(ScheduleWidgetProvider.KEY_WIDGET_MODE, widgetMode).apply()
            renderAll()
            refreshAllWidgets()
        }

        toggleDepartureButton.setOnClickListener {
            departureEnabled = !departureEnabled
            prefs.edit().putBoolean(keyDepartureEnabled, departureEnabled).apply()
            renderAll()
            refreshAllWidgets()
        }

        val btnParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        btnParams.bottomMargin = 12

        val sectionTitle = TextView(this)
        sectionTitle.text = "Уроки выбранного дня"
        sectionTitle.setTextColor(Color.parseColor("#94A3B8"))
        sectionTitle.textSize = 14f
        sectionTitle.setPadding(0, 16, 0, 12)

        val refreshButton = Button(this)
        refreshButton.text = "Обновить виджет сейчас"
        refreshButton.setTextColor(Color.parseColor("#F8FAFC"))
        refreshButton.setBackgroundColor(Color.parseColor("#1E293B"))
        refreshButton.gravity = Gravity.CENTER
        refreshButton.setPadding(32, 22, 32, 22)
        refreshButton.setOnClickListener {
            refreshAllWidgets()
            val updatedAt = Calendar.getInstance()
            val h = updatedAt.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
            val m = updatedAt.get(Calendar.MINUTE).toString().padStart(2, '0')
            refreshButton.text = "Виджет обновлён в $h:$m ✓"
        }

        val testNotifButton = Button(this)
        testNotifButton.text = "Проверить уведомление (выход 07:40)"
        testNotifButton.setTextColor(Color.parseColor("#070B12"))
        testNotifButton.setBackgroundColor(Color.parseColor("#38BDF8"))
        testNotifButton.gravity = Gravity.CENTER
        testNotifButton.setPadding(32, 22, 32, 22)
        testNotifButton.setOnClickListener {
            ScheduleNotifier.showDepartureNotification(
                this@MainActivity,
                "Выход из дома • 07:40",
                "Пора собираться в школу на расписание 5В."
            )
        }

        root.addView(titleView)
        root.addView(dayLabelView)
        root.addView(subtitleView)
        root.addView(cycleDayButton, LinearLayout.LayoutParams(btnParams))
        root.addView(todayDayButton, LinearLayout.LayoutParams(btnParams))
        root.addView(switchModeButton, LinearLayout.LayoutParams(btnParams))
        root.addView(toggleDepartureButton, LinearLayout.LayoutParams(btnParams))
        root.addView(sectionTitle)
        root.addView(lessonsContainer)

        val refreshParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        refreshParams.topMargin = 12
        refreshParams.bottomMargin = 12

        val notifParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        root.addView(refreshButton, refreshParams)
        root.addView(testNotifButton, notifParams)

        scrollView.addView(root)
        setContentView(scrollView)

        renderAll()
        refreshAllWidgets()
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

    private fun formatMinutes(totalMinutes: Int): String {
        val h = (totalMinutes / 60).toString().padStart(2, '0')
        val m = (totalMinutes % 60).toString().padStart(2, '0')
        return "$h:$m"
    }

    private fun formatModeButtonText(mode: String): String {
        return if (mode == ScheduleWidgetProvider.MODE_SCHEDULE) {
            "Виджет: Расписание → Сменить на Выход 07:40"
        } else {
            "Виджет: Выход 07:40 → Сменить на Расписание"
        }
    }

    private fun formatDepartureToggleText(enabled: Boolean): String {
        return if (enabled) {
            "Напоминание о выходе в 07:40: ВКЛ"
        } else {
            "Напоминание о выходе в 07:40: ВЫКЛ"
        }
    }

    private fun buildStatusSummary(
        nowMinutes: Int,
        departureEnabled: Boolean,
        mode: String,
        dayName: String,
        isToday: Boolean,
        isWeekend: Boolean,
        dayLessons: List<LessonItem>
    ): String {
        val modeLabel = if (mode == ScheduleWidgetProvider.MODE_DEPARTURE) {
            "режим «Выход 07:40»"
        } else {
            "режим «Расписание»"
        }
        val departureNote = if (departureEnabled) "сигнал 07:40 вкл" else "сигнал 07:40 выкл"

        if (isWeekend) {
            return "$dayName • выходной • $modeLabel"
        }
        if (!isToday) {
            return "$dayName • уроков: ${dayLessons.size} •$modeLabel"
        }
        if (nowMinutes < departureMinutes) {
            val diff = departureMinutes - nowMinutes
            return "Выход в 07:40 • осталось $diff мин ($modeLabel,$departureNote)"
        }
        val active = dayLessons.firstOrNull { nowMinutes in it.startMinutes..it.endMinutes }
        if (active != null) {
            val left = active.endMinutes - nowMinutes
            return "Идёт ${active.number} урок: ${active.subject} • до звонка $left мин ($modeLabel)"
        }
        val next = dayLessons.firstOrNull { nowMinutes < it.startMinutes }
        if (next != null) {
            val wait = next.startMinutes - nowMinutes
            return "Перемена • до ${next.subject} ($wait мин, $modeLabel)"
        }
        return "Уроки завершены • $modeLabel,$departureNote"
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
    }

    private fun refreshAllWidgets() {
        val manager = AppWidgetManager.getInstance(this)
        val component = ComponentName(this, ScheduleWidgetProvider::class.java)
        val widgetIds = manager.getAppWidgetIds(component)
        for (id in widgetIds) {
            ScheduleWidgetProvider.updateAppWidget(this, manager, id)
        }
    }
}
