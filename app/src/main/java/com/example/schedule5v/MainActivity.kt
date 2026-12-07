package com.example.schedule5v

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

class MainActivity : Activity() {

    private var selectedDayOfWeek: Int = Calendar.MONDAY
    private var onlyWithHomework: Boolean = false
    private var searchQuery: String = ""

    private lateinit var listContainer: LinearLayout
    private lateinit var dayButtonsContainer: LinearLayout
    private lateinit var selectedDayHintTv: TextView
    private lateinit var dayStatsTv: TextView
    private lateinit var streakTv: TextView
    private lateinit var filterHwBtn: Button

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
            background = winterBackdropDrawable()
            setPadding(dp(16), dp(22), dp(16), dp(22))
        }

        val headerCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = winterGlassDrawable(
                topColor = Color.parseColor("#EB19355C"),
                bottomColor = Color.parseColor("#F7070D1A"),
                strokeColor = Color.parseColor("#6BC7EEFF"),
                radiusDp = 28f
            )
            setPadding(dp(18), dp(16), dp(18), dp(16))
        }

        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val titleTv = TextView(this).apply {
            text = "❄️ Schedule 5V · iOS 27"
            setTextColor(Color.parseColor("#F0F9FF"))
            textSize = 21f
            setTypeface(typeface, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        streakTv = TextView(this).apply {
            setTextColor(Color.parseColor("#FDBA74"))
            textSize = 12f
            setTypeface(typeface, Typeface.BOLD)
            background = winterGlassDrawable(
                topColor = Color.parseColor("#D94A1E0A"),
                bottomColor = Color.parseColor("#D9240E05"),
                strokeColor = Color.parseColor("#88FB923C"),
                radiusDp = 14f
            )
            setPadding(dp(10), dp(6), dp(10), dp(6))
            setOnClickListener { showStreakInfoDialog() }
        }

        titleRow.addView(titleTv)
        titleRow.addView(streakTv)

        val subtitleTv = TextView(this).apply {
            text = "🌨️ Winter Glass · Допиши «??» в конце ДЗ для разбора по шагам"
            setTextColor(Color.parseColor("#93C5FD"))
            textSize = 12f
            setPadding(0, dp(4), 0, 0)
        }

        val topActionsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
        }

        val winterChecklistBtn = Button(this).apply {
            text = "🧤 Чек-лист"
            setTextColor(Color.parseColor("#E0F2FE"))
            textSize = 12f
            background = winterGlassDrawable(
                topColor = Color.parseColor("#D91A3E6B"),
                bottomColor = Color.parseColor("#D90C1E38"),
                strokeColor = Color.parseColor("#557DD3FC"),
                radiusDp = 14f
            )
            setPadding(dp(10), dp(8), dp(10), dp(8))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { showWinterChecklistDialog() }
        }

        val allHwBtn = Button(this).apply {
            text = "📚 Все ДЗ"
            setTextColor(Color.parseColor("#BAE6FD"))
            textSize = 12f
            background = winterGlassDrawable(
                topColor = Color.parseColor("#D9123354"),
                bottomColor = Color.parseColor("#D908182B"),
                strokeColor = Color.parseColor("#5538BDF8"),
                radiusDp = 14f
            )
            setPadding(dp(10), dp(8), dp(10), dp(8))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(6)
            }
            setOnClickListener { showAllHomeworkForDayDialog() }
        }

        val nextDayBtn = Button(this).apply {
            text = "⏭️ День"
            setTextColor(Color.parseColor("#E0F2FE"))
            textSize = 12f
            background = winterGlassDrawable(
                topColor = Color.parseColor("#D9123354"),
                bottomColor = Color.parseColor("#D908182B"),
                strokeColor = Color.parseColor("#557DD3FC"),
                radiusDp = 14f
            )
            setPadding(dp(10), dp(8), dp(10), dp(8))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(6)
            }
            setOnClickListener {
                val idx = daysOrder.indexOf(selectedDayOfWeek)
                val nextIdx = if (idx == -1) 0 else (idx + 1) % daysOrder.size
                selectedDayOfWeek = daysOrder[nextIdx]
                renderDayTabs()
                renderLessonsForSelectedDay()
            }
        }

        topActionsRow.addView(winterChecklistBtn)
        topActionsRow.addView(allHwBtn)
        topActionsRow.addView(nextDayBtn)

        selectedDayHintTv = TextView(this).apply {
            setTextColor(Color.parseColor("#7DD3FC"))
            textSize = 12f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(10), 0, 0)
        }

        dayStatsTv = TextView(this).apply {
            setTextColor(Color.parseColor("#BAE6FD"))
            textSize = 11f
            setPadding(0, dp(2), 0, 0)
        }

        headerCard.addView(titleRow)
        headerCard.addView(subtitleTv)
        headerCard.addView(topActionsRow)
        headerCard.addView(selectedDayHintTv)
        headerCard.addView(dayStatsTv)
        root.addView(headerCard)

        dayButtonsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(8))
        }
        root.addView(dayButtonsContainer)

        val filterRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10) }
        }

        val searchInput = EditText(this).apply {
            hint = "🔍 Поиск по предмету или ДЗ..."
            setTextColor(Color.parseColor("#F0F9FF"))
            setHintTextColor(Color.parseColor("#64748B"))
            textSize = 12f
            background = winterGlassDrawable(
                topColor = Color.parseColor("#C20C1729"),
                bottomColor = Color.parseColor("#D9060A14"),
                strokeColor = Color.parseColor("#387DD3FC"),
                radiusDp = 14f
            )
            setPadding(dp(11), dp(8), dp(11), dp(8))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    searchQuery = s?.toString()?.trim().orEmpty()
                    renderLessonsForSelectedDay()
                }
                override fun afterTextChanged(s: Editable?) = Unit
            })
        }

        filterHwBtn = Button(this).apply {
            text = "❄️ Только ДЗ"
            setTextColor(Color.parseColor("#BAE6FD"))
            textSize = 11f
            background = winterGlassDrawable(
                topColor = Color.parseColor("#B811243D"),
                bottomColor = Color.parseColor("#B8081120"),
                strokeColor = Color.parseColor("#447DD3FC"),
                radiusDp = 14f
            )
            setPadding(dp(10), dp(8), dp(10), dp(8))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.85f).apply {
                marginStart = dp(8)
            }
            setOnClickListener {
                onlyWithHomework = !onlyWithHomework
                updateFilterButtonStyle()
                renderLessonsForSelectedDay()
            }
        }

        filterRow.addView(searchInput)
        filterRow.addView(filterHwBtn)
        root.addView(filterRow)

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
            text = "❄️ Обновить зимний виджет"
            setTextColor(Color.parseColor("#F0F9FF"))
            background = winterGlassDrawable(
                topColor = Color.parseColor("#F20284C7"),
                bottomColor = Color.parseColor("#F20369A1"),
                strokeColor = Color.parseColor("#88BAE6FD"),
                radiusDp = 18f
            )
            setPadding(dp(16), dp(14), dp(16), dp(14))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
            setOnClickListener {
                ScheduleWidgetProvider.refreshAll(this@MainActivity)
                Toast.makeText(this@MainActivity, "❄️ Виджет обновлён", Toast.LENGTH_SHORT).show()
            }
        }
        root.addView(syncBtn)

        setContentView(root)
        recordDailyFlame(showToastOnIncrease = false)
        updateFilterButtonStyle()
        renderDayTabs()
        renderLessonsForSelectedDay()
    }

    private fun currentDayEpoch(): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return TimeUnit.MILLISECONDS.toDays(cal.timeInMillis)
    }

    private fun recordDailyFlame(showToastOnIncrease: Boolean) {
        val prefs = getSharedPreferences(ScheduleWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
        val todayEpoch = currentDayEpoch()
        val lastEpoch = prefs.getLong("flame_last_day", -1L)
        var streak = prefs.getInt("flame_streak", 0)
        var increased = false

        when {
            lastEpoch == -1L -> {
                streak = 1
                increased = true
            }
            todayEpoch == lastEpoch -> {
                if (streak < 1) streak = 1
            }
            todayEpoch - lastEpoch == 1L -> {
                streak = (streak.coerceAtLeast(0)) + 1
                increased = true
            }
            todayEpoch > lastEpoch + 1L -> {
                streak = 1
                increased = true
            }
        }

        prefs.edit()
            .putLong("flame_last_day", todayEpoch)
            .putInt("flame_streak", streak)
            .apply()

        streakTv.text = "🔥 $streak дн."
        if (showToastOnIncrease && increased) {
            Toast.makeText(this, "🔥 Огонёк обновлён: $streak дн. подряд!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showStreakInfoDialog() {
        val prefs = getSharedPreferences(ScheduleWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
        val streak = prefs.getInt("flame_streak", 1).coerceAtLeast(1)

        val text = """
            🔥 Текущая серия: $streak дн. подряд!

            Как удержать огонёк:
            • Заходи в Schedule 5V или записывай ДЗ каждый день.
            • Если зайти на следующий день — счётчик вырастет.
            • Если пропустить целый день — серия начнётся заново с 1 дня.
        """.trimIndent()

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = winterGlassDrawable(
                topColor = Color.parseColor("#F52E1508"),
                bottomColor = Color.parseColor("#FA080605"),
                strokeColor = Color.parseColor("#88FB923C"),
                radiusDp = 22f
            )
            setPadding(dp(18), dp(18), dp(18), dp(18))
            addView(TextView(this@MainActivity).apply {
                this.text = "🔥 Огонёк активности · 5В"
                setTextColor(Color.parseColor("#FDBA74"))
                textSize = 16f
                setTypeface(typeface, Typeface.BOLD)
            })
            addView(TextView(this@MainActivity).apply {
                this.text = text
                setTextColor(Color.parseColor("#F8FAFC"))
                textSize = 13f
                setLineSpacing(dp(4).toFloat(), 1.15f)
                setPadding(0, dp(10), 0, 0)
            })
        }

        AlertDialog.Builder(this)
            .setView(box)
            .setPositiveButton("Держим огонь 🔥", null)
            .show()
    }

    private fun updateFilterButtonStyle() {
        if (onlyWithHomework) {
            filterHwBtn.text = "❄️ С ДЗ: ВКЛ"
            filterHwBtn.setTextColor(Color.parseColor("#F0F9FF"))
            filterHwBtn.background = winterGlassDrawable(
                topColor = Color.parseColor("#E60284C7"),
                bottomColor = Color.parseColor("#E6075985"),
                strokeColor = Color.parseColor("#99BAE6FD"),
                radiusDp = 14f
            )
        } else {
            filterHwBtn.text = "❄️ Только ДЗ"
            filterHwBtn.setTextColor(Color.parseColor("#BAE6FD"))
            filterHwBtn.background = winterGlassDrawable(
                topColor = Color.parseColor("#B811243D"),
                bottomColor = Color.parseColor("#B8081120"),
                strokeColor = Color.parseColor("#447DD3FC"),
                radiusDp = 14f
            )
        }
    }

    private fun updateDayStats() {
        val prefs = getSharedPreferences(ScheduleWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
        val lessons = ScheduleWidgetProvider.getLessonsForDayOfWeek(selectedDayOfWeek)
        val hwCount = lessons.count { lesson ->
            val key = "${ScheduleWidgetProvider.KEY_HW_PREFIX}${selectedDayOfWeek}_${lesson.number}"
            prefs.getString(key, "").orEmpty().trim().isNotEmpty()
        }
        val pct = if (lessons.isEmpty()) 0 else (hwCount * 100) / lessons.size
        dayStatsTv.text = "🌨️ Уроков: ${lessons.size} · Записано ДЗ: $hwCount ($pct%)"
    }

    private fun showAllHomeworkForDayDialog() {
        val prefs = getSharedPreferences(ScheduleWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
        val lessons = ScheduleWidgetProvider.getLessonsForDayOfWeek(selectedDayOfWeek)
        val dayTitle = ScheduleWidgetProvider.dayFullName(selectedDayOfWeek)

        val lines = lessons.mapNotNull { lesson ->
            val key = "${ScheduleWidgetProvider.KEY_HW_PREFIX}${selectedDayOfWeek}_${lesson.number}"
            val hw = prefs.getString(key, "").orEmpty().trim()
            if (hw.isNotEmpty()) {
                val em = ScheduleWidgetProvider.subjectEmoji(lesson.subject)
                "${lesson.number}.$em ${lesson.subject}:$hw"
            } else {
                null
            }
        }

        val summaryText = if (lines.isEmpty()) {
            "❄️ На день «$dayTitle» пока нет записанных домашних заданий."
        } else {
            "❄️ ДЗ на «$dayTitle»:\n\n" + lines.joinToString("\n")
        }

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = winterGlassDrawable(
                topColor = Color.parseColor("#F510223D"),
                bottomColor = Color.parseColor("#FA060A14"),
                strokeColor = Color.parseColor("#66BAE6FD"),
                radiusDp = 22f
            )
            setPadding(dp(18), dp(18), dp(18), dp(18))
            addView(TextView(this@MainActivity).apply {
                text = "📚 Сводка ДЗ · $dayTitle"
                setTextColor(Color.parseColor("#7DD3FC"))
                textSize = 16f
                setTypeface(typeface, Typeface.BOLD)
            })
            addView(TextView(this@MainActivity).apply {
                text = summaryText
                setTextColor(Color.parseColor("#E2E8F0"))
                textSize = 13f
                setLineSpacing(dp(4).toFloat(), 1.15f)
                setPadding(0, dp(10), 0, 0)
            })
        }

        AlertDialog.Builder(this)
            .setView(box)
            .setPositiveButton("Копировать") { _, _ ->
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("ДЗ 5В $dayTitle", summaryText))
                Toast.makeText(this, "📋 Сводка скопирована", Toast.LENGTH_SHORT).show()
            }
            .setNeutralButton("Очистить день") { _, _ ->
                val editor = prefs.edit()
                for (lesson in lessons) {
                    editor.remove("${ScheduleWidgetProvider.KEY_HW_PREFIX}${selectedDayOfWeek}_${lesson.number}")
                }
                editor.apply()
                ScheduleWidgetProvider.refreshAll(this)
                updateDayStats()
                renderLessonsForSelectedDay()
                Toast.makeText(this, "🧹 Все ДЗ за день очищены", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Закрыть", null)
            .show()
    }

    private fun showWinterChecklistDialog() {
        val text = """
            ❄️ Зимний чек-лист ученика 5В:
            • 🔥 Заходи каждый день, чтобы не погас огонёк серии.
            • 🧤 Тёплая одежда и выход вовремя к 07:40.
            • 🥿 Сменка, тетради и зарядка в рюкзаке.
            • 📝 Допиши «??» в конце задания и нажми «Сохранить» — откроется пошаговый разбор.
            • 🔍 Используй поиск и фильтр «Только ДЗ», чтобы быстро проверять задания.
            • 🌨️ После школы — тёплый чай и спокойный вечер.
        """.trimIndent()

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = winterGlassDrawable(
                topColor = Color.parseColor("#F510223D"),
                bottomColor = Color.parseColor("#FA060A14"),
                strokeColor = Color.parseColor("#66BAE6FD"),
                radiusDp = 22f
            )
            setPadding(dp(18), dp(18), dp(18), dp(18))
            addView(TextView(this@MainActivity).apply {
                this.text = "❄️ iOS 27 Winter · 5В"
                setTextColor(Color.parseColor("#7DD3FC"))
                textSize = 16f
                setTypeface(typeface, Typeface.BOLD)
            })
            addView(TextView(this@MainActivity).apply {
                this.text = text
                setTextColor(Color.parseColor("#E2E8F0"))
                textSize = 13f
                setLineSpacing(dp(4).toFloat(), 1.15f)
                setPadding(0, dp(10), 0, 0)
            })
        }

        AlertDialog.Builder(this)
            .setView(box)
            .setPositiveButton("Погнали ❄️", null)
            .show()
    }

    private fun renderDayTabs() {
        selectedDayHintTv.text = "🧊 Открыт день: ${ScheduleWidgetProvider.dayFullName(selectedDayOfWeek)}"
        updateDayStats()
        dayButtonsContainer.removeAllViews()
        for (dow in daysOrder) {
            val isSelected = dow == selectedDayOfWeek
            val tab = TextView(this).apply {
                text = ScheduleWidgetProvider.dayShortName(dow)
                gravity = Gravity.CENTER
                textSize = 13f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (isSelected) Color.parseColor("#F0F9FF") else Color.parseColor("#94A3B8"))
                background = if (isSelected) {
                    winterGlassDrawable(
                        topColor = Color.parseColor("#F20284C7"),
                        bottomColor = Color.parseColor("#F2075985"),
                        strokeColor = Color.parseColor("#99BAE6FD"),
                        radiusDp = 14f
                    )
                } else {
                    winterGlassDrawable(
                        topColor = Color.parseColor("#C20F1C33"),
                        bottomColor = Color.parseColor("#C2080E1A"),
                        strokeColor = Color.parseColor("#38BAE6FD"),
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
        val allLessons = ScheduleWidgetProvider.getLessonsForDayOfWeek(selectedDayOfWeek)
        updateDayStats()

        val q = searchQuery.lowercase(Locale.getDefault())
        val lessons = allLessons.filter { lesson ->
            val key = "${ScheduleWidgetProvider.KEY_HW_PREFIX}${selectedDayOfWeek}_${lesson.number}"
            val savedHw = prefs.getString(key, "").orEmpty()
            val matchesHwFilter = !onlyWithHomework || savedHw.trim().isNotEmpty()
            val matchesSearch = q.isEmpty() ||
                lesson.subject.lowercase(Locale.getDefault()).contains(q) ||
                savedHw.lowercase(Locale.getDefault()).contains(q) ||
                lesson.roomOrNote.lowercase(Locale.getDefault()).contains(q)
            matchesHwFilter && matchesSearch
        }

        if (lessons.isEmpty()) {
            val emptyCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = winterGlassDrawable(
                    topColor = Color.parseColor("#CC101E36"),
                    bottomColor = Color.parseColor("#E6060A14"),
                    strokeColor = Color.parseColor("#38BAE6FD"),
                    radiusDp = 20f
                )
                setPadding(dp(16), dp(16), dp(16), dp(16))
            }
            emptyCard.addView(TextView(this).apply {
                text = "❄️ Подходящих уроков не найдено — сбрось фильтр или поиск."
                setTextColor(Color.parseColor("#BAE6FD"))
                textSize = 13f
            })
            listContainer.addView(emptyCard)
            return
        }

        for (lesson in lessons) {
            
