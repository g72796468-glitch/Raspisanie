package com.example.schedule5v

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private var selectedDay: Int = 1
    private var selectedLessonNumber: Int = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val actContext: Context = this@MainActivity

        val scroll = ScrollView(actContext).apply {
            setBackgroundColor(Color.parseColor("#08090D"))
            setPadding(40, 48, 40, 48)
        }

        val root = LinearLayout(actContext).apply {
            orientation = LinearLayout.VERTICAL
        }
        scroll.addView(root)
        setContentView(scroll)

        fun titleView(text: String) = TextView(actContext).apply {
            this.text = text
            setTextColor(Color.WHITE)
            textSize = 18f
            setPadding(0, 24, 0, 12)
        }

        fun labelView(text: String) = TextView(actContext).apply {
            this.text = text
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 14f
            setPadding(0, 8, 0, 6)
        }

        root.addView(TextView(actContext).apply {
            text = "Расписание 5В • Настройки"
            setTextColor(Color.WHITE)
            textSize = 22f
        })

        // --- Блок времени выхода ---
        root.addView(titleView("Время выхода"))

        val currentDeparture = ScheduleWidgetProvider.getDepartureMinutes(actContext)
        val currentHour = currentDeparture / 60
        val currentMinute = currentDeparture % 60

        val timeRow = LinearLayout(actContext).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val hours = (0..23).map { it.toString().padStart(2, '0') }
        val minutes = (0..59).map { it.toString().padStart(2, '0') }

        val spHour = Spinner(actContext).apply {
            adapter = ArrayAdapter(actContext, android.R.layout.simple_spinner_dropdown_item, hours)
            setSelection(currentHour)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val spMinute = Spinner(actContext).apply {
            adapter = ArrayAdapter(actContext, android.R.layout.simple_spinner_dropdown_item, minutes)
            setSelection(currentMinute)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        timeRow.addView(spHour)
        timeRow.addView(spMinute)
        root.addView(timeRow)

        val btnSaveDeparture = Button(actContext).apply {
            text = "Сохранить время выхода"
            setOnClickListener {
                val h = spHour.selectedItemPosition
                val m = spMinute.selectedItemPosition
                ScheduleWidgetProvider.setDepartureMinutes(actContext, h * 60 + m)
                Toast.makeText(
                    actContext,
                    "Выход обновлён: ${ScheduleWidgetProvider.formatTime(h * 60 + m)}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        root.addView(btnSaveDeparture)

        // --- Блок ДЗ ---
        root.addView(titleView("Домашнее задание для виджета"))
        root.addView(labelView("День недели"))

        val dayItems = (1..5).map { ScheduleWidgetProvider.getDayName(it) }
        val spDay = Spinner(actContext).apply {
            adapter = ArrayAdapter(actContext, android.R.layout.simple_spinner_dropdown_item, dayItems)
        }
        root.addView(spDay)

        root.addView(labelView("Урок"))
        val spLesson = Spinner(actContext)
        root.addView(spLesson)

        val etHomework = EditText(actContext).apply {
            hint = "Например: § 21, вопросы 1–4 или стр. 45 упр. 12"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#64748B"))
            minLines = 2
        }
        root.addView(etHomework)

        fun reloadLessonsForDay(dayIndexZeroBased: Int) {
            selectedDay = dayIndexZeroBased + 1
            val dayLessons = ScheduleWidgetProvider.lessonsByDay[selectedDay].orEmpty()
            val lessonLabels = if (dayLessons.isEmpty()) {
                listOf("Нет уроков")
            } else {
                dayLessons.map { "${it.number}. ${it.subject}" }
            }
            spLesson.adapter = ArrayAdapter(
                actContext,
                android.R.layout.simple_spinner_dropdown_item,
                lessonLabels
            )
            if (dayLessons.isNotEmpty()) {
                selectedLessonNumber = dayLessons.first().number
                etHomework.setText(ScheduleWidgetProvider.getHomework(actContext, selectedDay, selectedLessonNumber))
            } else {
                etHomework.setText("")
            }
        }

        spDay.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                reloadLessonsForDay(position)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        spLesson.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val dayLessons = ScheduleWidgetProvider.lessonsByDay[selectedDay].orEmpty()
                if (position in dayLessons.indices) {
                    selectedLessonNumber = dayLessons[position].number
                    etHomework.setText(
                        ScheduleWidgetProvider.getHomework(actContext, selectedDay, selectedLessonNumber)
                    )
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        val hwButtonsRow = LinearLayout(actContext).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val btnSaveHomework = Button(actContext).apply {
            text = "Сохранить ДЗ"
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener {
                val dayLessons = ScheduleWidgetProvider.lessonsByDay[selectedDay].orEmpty()
                if (dayLessons.isNotEmpty()) {
                    ScheduleWidgetProvider.setHomework(
                        actContext,
                        selectedDay,
                        selectedLessonNumber,
                        etHomework.text.toString()
                    )
                    Toast.makeText(actContext, "ДЗ сохранено и отправлено в виджет", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val btnClearHomework = Button(actContext).apply {
            text = "Очистить ДЗ"
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener {
                val dayLessons = ScheduleWidgetProvider.lessonsByDay[selectedDay].orEmpty()
                if (dayLessons.isNotEmpty()) {
                    etHomework.setText("")
                    ScheduleWidgetProvider.setHomework(
                        actContext,
                        selectedDay,
                        selectedLessonNumber,
                        ""
                    )
                    Toast.makeText(actContext, "ДЗ очищено", Toast.LENGTH_SHORT).show()
                }
            }
        }

        hwButtonsRow.addView(btnSaveHomework)
        hwButtonsRow.addView(btnClearHomework)
        root.addView(hwButtonsRow)

        reloadLessonsForDay(0)
    }
}
