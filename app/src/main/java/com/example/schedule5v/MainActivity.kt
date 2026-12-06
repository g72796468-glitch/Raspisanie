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
    private val keyDepartureEnabled = "departure_0740_enabled"

    private val lessons = listOf(
        LessonItem(1, "Разговоры о важном", 8 * 60 + 15, 8 * 60 + 55),
        LessonItem(2, "Математика", 9 * 60 + 5, 9 * 60 + 45),
        LessonItem(3, "Русский язык", 10 * 60, 10 * 60 + 40),
        LessonItem(4, "Литература", 10 * 60 + 55, 11 * 60 + 35),
        LessonItem(5, "Английский язык", 11 * 60 + 50, 12 * 60 + 30),
        LessonItem(6, "Физкультура", 12 * 60 + 40, 13 * 60 + 20)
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

        val scrollView = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#070B12"))
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(44, 60, 44, 60)
        }

        val titleView = TextView(this).apply {
            text = "Расписание 5В"
            setTextColor(Color.parseColor("#F8FAFC"))
            textSize = 26f
        }

        val subtitleView = TextView(this).apply {
            text = buildStatusSummary(currentMinutes, departureEnabled, widgetMode)
            setTextColor(Color.parseColor("#38BDF8"))
            textSize = 15f
            setPadding(0, 12, 0, 24)
        }

        val switchModeButton = Button(this).apply {
            text = formatModeButtonText(widgetMode)
            setTextColor(Color.parseColor("#070B12"))
            setBackgroundColor(Color.parseColor("#38BDF8"))
            gravity = Gravity.CENTER
            setPadding(32, 24, 32, 24)
            setOnClickListener {
                widgetMode = if (widgetMode == ScheduleWidgetProvider.MODE_SCHEDULE) {
                    ScheduleWidgetProvider.MODE_DEPARTURE
                } else {
                    ScheduleWidgetProvider.MODE_SCHEDULE
                }
                prefs.edit().putString(ScheduleWidgetProvider.KEY_WIDGET_MODE, widgetMode).apply()
                text = formatModeButtonText(widgetMode)
                subtitleView.text = buildStatusSummary(currentMinutes, departureEnabled, widgetMode)
                refreshAllWidgets()
            }
        }

        val toggleDepartureButton = Button(this).apply {
            text = formatDepartureToggleText(departureEnabled)
            setTextColor(Color.parseColor("#F8FAFC"))
            setBackgroundColor(Color.parseColor("#1E293B"))
            gravity = Gravity.CENTER
            setPadding(32, 22, 32, 22)
            setOnClickListener {
                departureEnabled = !departureEnabled
                prefs.edit().putBoolean(keyDepartureEnabled, departureEnabled).apply()
                text = formatDepartureToggleText(departureEnabled)
                subtitleView.text = buildStatusSummary(currentMinutes, departureEnabled, widgetMode)
            }
        }

        val modeParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = 12
        }

        val sectionTitle = TextView(this).apply {
            text = "Уроки на день"
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 14f
            setPadding(0, 20, 0, 12)
        }

        root.addView(titleView)
        root.addView(subtitleView)
        root.addView(switchModeButton, modeParams)
        root.addView(toggleDepartureButton)
        root.addView(sectionTitle)

        for (lesson in lessons) {
            val isActive = currentMinutes in lesson.startMinutes..lesson.endMinutes
            val rowBg = if (isActive) "#172554" else "#111827"
            val titleColor = if (isActive) "#7DD3FC" else "#F8FAFC"
            val badge = if (isActive) " • СЕЙЧАС" else ""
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
            lessonTime.text = "$startStr — $endStr"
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
            root.addView(row, params)
        }

        val refreshButton = Button(this).apply {
            text = "Обновить виджет сейчас"
            setTextColor(Color.parseColor("#F8FAFC"))
            setBackgroundColor(Color.parseColor("#1E293B"))
            gravity = Gravity.CENTER
            setPadding(32, 24, 32, 24)
            setOnClickListener {
                refreshAllWidgets()
                val updatedAt = Calendar.getInstance()
                val h = updatedAt.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
                val m = updatedAt.get(Calendar.MINUTE).toString().padStart(2, '0')
                text = "Виджет обновлён в $h:$m ✓"
            }
        }

        val testNotifButton = Button(this).apply {
            text = "Проверить уведомление (выход 07:40)"
            setTextColor(Color.parseColor("#070B12"))
            setBackgroundColor(Color.parseColor("#38BDF8"))
            gravity = Gravity.CENTER
            setPadding(32, 24, 32, 24)
            setOnClickListener {
                ScheduleNotifier.showDepartureNotification(
                    this@MainActivity,
                    "Выход из дома • 07:40",
                    "Пора собираться в школу на расписание 5В."
                )
            }
        }

        val refreshParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = 16
            bottomMargin = 12
        }

        val notifParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        root.addView(refreshButton, refreshParams)
        root.addView(testNotifButton, notifParams)
        scrollView.addView(root)
        setContentView(scrollView)

        refreshAllWidgets()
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

    private fun buildStatusSummary(nowMinutes: Int, departureEnabled: Boolean, mode: String): String {
        val modeLabel = if (mode == ScheduleWidgetProvider.MODE_DEPARTURE) {
            "режим «Выход 07:40»"
        } else {
            "режим «Расписание»"
        }
        val departureNote = if (departureEnabled) "сигнал 07:40 вкл" else "сигнал 07:40 выкл"
        if (nowMinutes < departureMinutes) {
            val diff = departureMinutes - nowMinutes
            return "Выход в 07:40 • осталось $diff мин ($modeLabel, $departureNote)"
        }
        val active = lessons.firstOrNull { nowMinutes in it.startMinutes..it.endMinutes }
        if (active != null) {
            val left = active.endMinutes - nowMinutes
            return "Идёт ${active.number} урок: ${active.subject} • до звонка $left мин ($modeLabel)"
        }
        val next = lessons.firstOrNull { nowMinutes < it.startMinutes }
        if (next != null) {
            val wait = next.startMinutes - nowMinutes
            return "Перемена • до ${next.subject} ($wait мин, $modeLabel)"
        }
        return "Уроки завершены • $modeLabel, $departureNote"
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
