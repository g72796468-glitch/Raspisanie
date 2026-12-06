package com.example.schedule5v

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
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

    private val departureMinutes = 7 * 60 + 40 // 07:40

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
            text = buildStatusSummary(currentMinutes)
            setTextColor(Color.parseColor("#38BDF8"))
            textSize = 15f
            setPadding(0, 12, 0, 24)
        }

        val sectionTitle = TextView(this).apply {
            text = "Уроки на день"
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 14f
            setPadding(0, 0, 0, 12)
        }

        root.addView(titleView)
        root.addView(subtitleView)
        root.addView(sectionTitle)

        for (lesson in lessons) {
            val isActive = currentMinutes in lesson.startMinutes..lesson.endMinutes
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(28, 20, 28, 20)
                setBackgroundColor(
                    Color.parseColor(if (isActive) "#172554" else "#111827")
                )
            }

            val timeText = "${formatMinutes(lesson.startMinutes)} — ${formatMinutes(lesson.endMinutes)}"
            val badge = if (isActive) " • СЕЙЧАС" else ""

            val lessonTitle = TextView(this).apply {
                text = "${lesson.number}. ${lesson.subject}$badge"
                setTextColor(Color.parseColor(if (isActive) "#7DD3FC" else "#F8FAFC"))
                textSize = 16f
            }

            val lessonTime = TextView(this).apply {
                text = timeText
                setTextColor(Color.parseColor("#94A3B8"))
                textSize = 13f
                setPadding(0, 4, 0, 0)
            }

            row.addView(lessonTitle)
            row.addView(lessonTime)

            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 14
            }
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
                text = "Виджет обновлён ✓"
            }
        }

        val testNotifButton = Button(this).apply {
            text = "Проверить уведомление (выход 07:40)"
            setTextColor(Color.parseColor("#0F172A"))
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

    private fun buildStatusSummary(nowMinutes: Int): String {
        if (nowMinutes < departureMinutes) {
            val diff = departureMinutes - nowMinutes
            return "Выход в 07:40 • осталось $diff мин"
        }
        val active = lessons.firstOrNull { nowMinutes in it.startMinutes..it.endMinutes }
        if (active != null) {
            val left = active.endMinutes - nowMinutes
            return "Идёт ${active.number} урок: ${active.subject} • до звонка $left мин"
        }
        val next = lessons.firstOrNull { nowMinutes < it.startMinutes }
        if (next != null) {
            val wait = next.startMinutes - nowMinutes
            return "Перемена • до ${next.subject} ($wait мин)"
        }
        return "Уроки на сегодня завершены • выход завтра в 07:40"
    }

    private fun formatMinutes(totalMinutes: Int): String {
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return String.format("%02d:%02d", h, m)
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
