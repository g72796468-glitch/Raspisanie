package com.example.schedule5v

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scrollView = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#070B12"))
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 64, 48, 64)
        }

        val titleView = TextView(this).apply {
            text = "Расписание 5В"
            setTextColor(Color.parseColor("#F8FAFC"))
            textSize = 24f
        }

        val departureView = TextView(this).apply {
            text = "Выход из дома: 07:40"
            setTextColor(Color.parseColor("#38BDF8"))
            textSize = 15f
            setPadding(0, 16, 0, 24)
        }

        val infoView = TextView(this).apply {
            text = "Виджет настроен в стиле тёмного стекла (iOS 27). Вы можете добавить его на рабочий экран через меню виджетов лаунчера."
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 15f
            setLineSpacing(8f, 1.1f)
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

        val buttonSpacer = TextView(this).apply {
            text = ""
            setPadding(0, 16, 0, 16)
        }

        root.addView(titleView)
        root.addView(departureView)
        root.addView(infoView)
        root.addView(buttonSpacer)
        root.addView(refreshButton)
        scrollView.addView(root)
        setContentView(scrollView)

        refreshAllWidgets()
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
