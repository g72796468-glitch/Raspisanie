package com.example.schedule5v

import android.app.Activity
import android.content.Context
import android.graphics.Color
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
            background = glassCardDrawable(Color.parseColor("#E612141A"), Color.parseColor("#2EFFFFFF"), 24f)
            setPadding(dp(18), dp(16), dp(18), dp(16))
        }

        val titleTv = TextView(this).apply {
            text = "✦ Schedule 5V"
            setTextColor(Color.parseColor("#F8FAFC"))
            textSize = 22f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }

        val subtitleTv = TextView(this).apply {
            text = "iOS 27 Dark Glass · Расписание и домашние задания"
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 13f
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
            background = glassCardDrawable(Color.parseColor("#CC1D4ED8"), Color.parseColor("#4493C5FD"), 18f)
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
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(if (isSelected) Color.parseColor("#F8FAFC") else Color.parseColor("#94A3B8"))
                background = if (isSelected) {
                    glassCardDrawable(Color.parseColor("#D91E3A8A"), Color.parseColor("#5593C5FD"), 14f)
                } else {
                    glassCardDrawable(Color.parseColor("#B311131A"), Color.parseColor("#1EFFFFFF"), 14f)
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
                background = glassCardDrawable(Color.parseColor("#CC111319"), Color.parseColor("#24FFFFFF"), 20f)
                setPadding(dp(14), dp(12), dp(14), dp(12))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(10) }
            }

            val topRow = TextView(this).apply {
                val roomPart = if (lesson.roomOrNote.isNotBlank()) " · ${lesson.roomOrNote}" else ""
                text = "${lesson.number}. $em ${lesson.subject}$roomPart"
                setTextColor(Color.parseColor("#F8FAFC"))
                textSize = 15f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }

            val timeRow = TextView(this).apply {
                text = "🕒 ${lesson.timeLabel}"
                setTextColor(Color.parseColor("#94A3B8"))
                textSize = 12f
                setPadding(0, dp(2), 0, dp(8))
            }

            val hwInput = EditText(this).apply {
                hint = "Домашнее задание..."
                setText(savedHw)
                setTextColor(Color.parseColor("#E2E8F0"))
                setHintTextColor(Color.parseColor("#64748B"))
                textSize = 13f
                background = glassCardDrawable(Color.parseColor("#99090B10"), Color.parseColor("#1AFFFFFF"), 12f)
                setPadding(dp(10), dp(8), dp(10), dp(8))
            }

            val saveBtn = Button(this).apply {
                text = "Сохранить ДЗ"
                setTextColor(Color.parseColor("#93C5FD"))
                textSize = 12f
                background = glassCardDrawable(Color.parseColor("#99172554"), Color.parseColor("#3360A5FA"), 12f)
                setPadding(dp(12), dp(8), dp(12), dp(8))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(8) }
                setOnClickListener {
                    prefs.edit().putString(key, hwInput.text.toString().trim()).apply()
                    ScheduleWidgetProvider.refreshAll(this@MainActivity)
                    Toast.makeText(this@MainActivity, "ДЗ сохранено для «${lesson.subject}»", Toast.LENGTH_SHORT).show()
                }
            }

            card.addView(topRow)
            card.addView(timeRow)
            card.addView(hwInput)
            card.addView(saveBtn)
            listContainer.addView(card)
        }
    }

    private fun glassCardDrawable(fillColor: Int, strokeColor: Int, radiusDp: Float): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(fillColor)
            setStroke(dp(1), strokeColor)
            cornerRadius = dp(radiusDp).toFloat()
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
