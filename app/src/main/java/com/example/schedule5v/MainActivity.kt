package com.example.schedule5v

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar

class MainActivity : Activity() {

    private var selectedDayOfWeek: Int = Calendar.MONDAY
    private lateinit var listContainer: LinearLayout
    private lateinit var dayButtonsContainer: LinearLayout

    private val daysOrder = listOf(
        Calendar.MONDAY,
        Calendar.TUESDAY,
        Calendar.WEDNESDAY,
        Calendar.THURSDAY,
        Calendar.FRIDAY
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val todayDow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        selectedDayOfWeek = if (todayDow in daysOrder) todayDow else Calendar.MONDAY

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#07080C"))
            setPadding(dp(16), dp(24), dp(16), dp(24))
        }

        val headerCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = glassCardDrawable(
                fillColor = Color.parseColor("#E612141A"),
                strokeColor = Color.parseColor("#2EFFFFFF"),
                radiusDp = 24f
            )
            setPadding(dp(18), dp(16), dp(18), dp(16))
        }

        val titleTv = TextView(this).apply {
            text = "✦ Schedule 5V"
            setTextColor(Color.parseColor("#F8FAFC"))
            textSize = 22f
            setTypeface(typeface, Typeface.BOLD)
        }

        val subtitleTv = TextView(this).apply {
            text = "iOS 27 Dark Glass · Допиши «??» в конце ДЗ для ИИ-разбора"
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 12f
            setPadding(0, dp(4), 0, 0)
        }

        headerCard.addView(titleTv)
        headerCard.addView(subtitleTv)
        root.addView(headerCard)

        dayButtonsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(14), 0, dp(10))
        }
        root.addView(dayButtonsContainer)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        listContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        scroll.addView(listContainer)
        root.addView(scroll)

        val syncBtn = Button(this).apply {
            text = "↻ Обновить виджет на рабочем столе"
            setTextColor(Color.parseColor("#F8FAFC"))
            background = glassCardDrawable(
                fillColor = Color.parseColor("#CC1D4ED8"),
                strokeColor = Color.parseColor("#4493C5FD"),
                radiusDp = 18f
            )
            setPadding(dp(16), dp(14), dp(16), dp(14))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
            setOnClickListener {
                ScheduleWidgetProvider.refreshAll(this@MainActivity)
                Toast.makeText(this@MainActivity, "Виджет обновлён", Toast.LENGTH_SHORT).show()
            }
        }
        root.addView(syncBtn)

        setContentView(root)
        renderDayTabs()
        renderLessonsForSelectedDay()
    }

    private fun renderDayTabs() {
        dayButtonsContainer.removeAllViews()
        for (dow in daysOrder) {
            val isSelected = dow == selectedDayOfWeek
            val tab = TextView(this).apply {
                text = ScheduleWidgetProvider.dayShortName(dow)
                gravity = Gravity.CENTER
                textSize = 13f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (isSelected) Color.parseColor("#F8FAFC") else Color.parseColor("#94A3B8"))
                background = if (isSelected) {
                    glassCardDrawable(
                        fillColor = Color.parseColor("#D91E3A8A"),
                        strokeColor = Color.parseColor("#5593C5FD"),
                        radiusDp = 14f
                    )
                } else {
                    glassCardDrawable(
                        fillColor = Color.parseColor("#B311131A"),
                        strokeColor = Color.parseColor("#1EFFFFFF"),
                        radiusDp = 14f
                    )
                }
                setPadding(dp(12), dp(8), dp(12), dp(8))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(3)
                    marginEnd = dp(3)
                }
                setOnClickListener {
                    selectedDayOfWeek = dow
                    renderDayTabs()
                    renderLessonsForSelectedDay()
                }
            }
            dayButtonsContainer.addView(tab)
        }
    }

    private fun renderLessonsForSelectedDay() {
        listContainer.removeAllViews()
        val prefs = getSharedPreferences(ScheduleWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
        val lessons = ScheduleWidgetProvider.getLessonsForDayOfWeek(selectedDayOfWeek)

        for (lesson in lessons) {
            val em = ScheduleWidgetProvider.subjectEmoji(lesson.subject)
            val key = "${ScheduleWidgetProvider.KEY_HW_PREFIX}${selectedDayOfWeek}_${lesson.number}"
            val savedHw = prefs.getString(key, "").orEmpty()

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = glassCardDrawable(
                    fillColor = Color.parseColor("#CC111319"),
                    strokeColor = Color.parseColor("#24FFFFFF"),
                    radiusDp = 20f
                )
                setPadding(dp(14), dp(12), dp(14), dp(12))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(10) }
            }

            val topRow = TextView(this).apply {
                val roomPart = if (lesson.roomOrNote.isNotBlank()) " · ${lesson.roomOrNote}" else ""
                text = "${lesson.number}.$em ${lesson.subject}$roomPart"
                setTextColor(Color.parseColor("#F8FAFC"))
                textSize = 15f
                setTypeface(typeface, Typeface.BOLD)
            }

            val timeRow = TextView(this).apply {
                text = "🕒 ${lesson.timeLabel}"
                setTextColor(Color.parseColor("#94A3B8"))
                textSize = 12f
                setPadding(0, dp(2), 0, dp(8))
            }

            val hwInput = EditText(this).apply {
                hint = "ДЗ... (допиши ?? для ИИ-разбора)"
                setText(savedHw)
                setTextColor(Color.parseColor("#E2E8F0"))
                setHintTextColor(Color.parseColor("#64748B"))
                textSize = 13f
                background = glassCardDrawable(
                    fillColor = Color.parseColor("#99090B10"),
                    strokeColor = Color.parseColor("#1AFFFFFF"),
                    radiusDp = 12f
                )
                setPadding(dp(10), dp(8), dp(10), dp(8))
            }

            val buttonsRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(8) }
            }

            val saveBtn = Button(this).apply {
                text = "Сохранить ДЗ"
                setTextColor(Color.parseColor("#93C5FD"))
                textSize = 12f
                background = glassCardDrawable(
                    fillColor = Color.parseColor("#99172554"),
                    strokeColor = Color.parseColor("#3360A5FA"),
                    radiusDp = 12f
                )
                setPadding(dp(12), dp(8), dp(12), dp(8))
                setOnClickListener {
                    val rawText = hwInput.text.toString().trim()
                    prefs.edit().putString(key, rawText).apply()
                    ScheduleWidgetProvider.refreshAll(this@MainActivity)
                    Toast.makeText(this@MainActivity, "ДЗ сохранено для «${lesson.subject}»", Toast.LENGTH_SHORT).show()
                    maybeTriggerSmartGdz(lesson, rawText)
                }
            }

            val gdzBtn = Button(this).apply {
                text = "⚡ ИИ-ГДЗ"
                setTextColor(Color.parseColor("#A5F3FC"))
                textSize = 12f
                background = glassCardDrawable(
                    fillColor = Color.parseColor("#990E293B"),
                    strokeColor = Color.parseColor("#3322D3EE"),
                    radiusDp = 12f
                )
                setPadding(dp(12), dp(8), dp(12), dp(8))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginStart = dp(8) }
                setOnClickListener {
                    val currentText = hwInput.text.toString().removeSuffix("??").trim()
                    if (currentText.isEmpty()) {
                        Toast.makeText(this@MainActivity, "Сначала впиши задание", Toast.LENGTH_SHORT).show()
                    } else {
                        showStepByStepGdzDialog(lesson, currentText)
                    }
                }
            }

            buttonsRow.addView(saveBtn)
            buttonsRow.addView(gdzBtn)

            card.addView(topRow)
            card.addView(timeRow)
            card.addView(hwInput)
            card.addView(buttonsRow)
            listContainer.addView(card)
        }
    }

    private fun maybeTriggerSmartGdz(lesson: LessonItem, hwText: String) {
        if (!hwText.endsWith("??")) return
        val cleanTask = hwText.removeSuffix("??").trim()
        if (cleanTask.isEmpty()) {
            Toast.makeText(this, "Напиши задание перед ??", Toast.LENGTH_SHORT).show()
            return
        }
        showStepByStepGdzDialog(lesson, cleanTask)
    }

    private fun showStepByStepGdzDialog(lesson: LessonItem, task: String) {
        val prefs = getSharedPreferences(ScheduleWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
        val savedKey = prefs.getString("gemini_api_key", "").orEmpty()

        val header = TextView(this).apply {
            text = "✦ ИИ-Разбор · ${ScheduleWidgetProvider.subjectEmoji(lesson.subject)}${lesson.subject}"
            setTextColor(Color.parseColor("#93C5FD"))
            textSize = 16f
            setTypeface(typeface, Typeface.BOLD)
        }

        val taskTv = TextView(this).apply {
            text = "Задание: $task"
            setTextColor(Color.parseColor("#F8FAFC"))
            textSize = 13f
            setPadding(0, dp(6), 0, dp(10))
        }

        val stepsTv = TextView(this).apply {
            text = buildLocalStepGuide(lesson.subject, task)
            setTextColor(Color.parseColor("#E2E8F0"))
            textSize = 13f
            setLineSpacing(dp(4).toFloat(), 1.15f)
        }

        val keyInput = EditText(this).apply {
            hint = "Вставь Gemini API ключ для живого ИИ-ответа..."
            setText(savedKey)
            setTextColor(Color.parseColor("#F8FAFC"))
            setHintTextColor(Color.parseColor("#64748B"))
            textSize = 12f
            setPadding(dp(10), dp(8), dp(10), dp(8))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
        }

        val aiAskBtn = Button(this).apply {
            text = "⚡ Спросить И
