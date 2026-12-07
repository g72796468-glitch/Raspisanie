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
    private var hwForNextSchoolDay: Boolean = true
    private var onlyWithHomework: Boolean = false
    private var searchQuery: String = ""

    private lateinit var listContainer: LinearLayout
    private lateinit var dayButtonsContainer: LinearLayout
    private lateinit var selectedDayHintTv: TextView
    private lateinit var dayStatsTv: TextView
    private lateinit var liveLessonBannerTv: TextView
    private lateinit var streakTv: TextView
    private lateinit var departureBtn: Button
    private lateinit var hwModeToggleBtn: Button
    private lateinit var filterHwBtn: Button

    private val daysOrder = listOf(
        Calendar.MONDAY,
        Calendar.TUESDAY,
        Calendar.WEDNESDAY,
        Calendar.THURSDAY,
        Calendar.FRIDAY
    )

    private fun nextSchoolDay(dayOfWeek: Int): Int {
        return when (dayOfWeek) {
            Calendar.MONDAY -> Calendar.TUESDAY
            Calendar.TUESDAY -> Calendar.WEDNESDAY
            Calendar.WEDNESDAY -> Calendar.THURSDAY
            Calendar.THURSDAY -> Calendar.FRIDAY
            else -> Calendar.MONDAY
        }
    }

    private fun targetHwDay(dayOfWeek: Int): Int {
        return if (hwForNextSchoolDay) nextSchoolDay(dayOfWeek) else dayOfWeek
    }

    private fun hwStorageKey(dayOfWeek: Int, lessonNumber: Int): String {
        val hwDay = targetHwDay(dayOfWeek)
        return "${ScheduleWidgetProvider.KEY_HW_PREFIX}${hwDay}_${lessonNumber}"
    }

    private fun hwDoneKey(dayOfWeek: Int, lessonNumber: Int): String {
        val hwDay = targetHwDay(dayOfWeek)
        return "hw_done_${hwDay}_${lessonNumber}"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences(ScheduleWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
        hwForNextSchoolDay = prefs.getBoolean("hw_for_next_day", true)

        val todayDow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        selectedDayOfWeek = if (todayDow in daysOrder) todayDow else Calendar.MONDAY

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = winterBackdropDrawable()
            setPadding(dp(16), dp(22), dp(16), dp(22))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val headerCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = winterGlassDrawable(
                topColor = Color.parseColor("#F2254E85"),
                bottomColor = Color.parseColor("#FA070D1A"),
                strokeColor = Color.parseColor("#99D6F3FF"),
                radiusDp = 28f
            )
            setPadding(dp(18), dp(16), dp(18), dp(16))
        }

        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val titleTv = TextView(this).apply {
            text = "🧊 Schedule 5V · iOS 27"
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
                topColor = Color.parseColor("#E64A1E0A"),
                bottomColor = Color.parseColor("#E6240E05"),
                strokeColor = Color.parseColor("#99FB923C"),
                radiusDp = 14f
            )
            setPadding(dp(10), dp(6), dp(10), dp(6))
            setOnClickListener { showStreakInfoDialog() }
        }

        titleRow.addView(titleTv)
        titleRow.addView(streakTv)

        val subtitleTv = TextView(this).apply {
            text = "⚡ iOS 27 Glass · ДЗ на завтра и Алиса ИИ"
            setTextColor(Color.parseColor("#BAE6FD"))
            textSize = 12f
            setPadding(0, dp(4), 0, 0)
        }

        liveLessonBannerTv = TextView(this).apply {
            setTextColor(Color.parseColor("#E0F2FE"))
            textSize = 11f
            setTypeface(typeface, Typeface.BOLD)
            background = winterGlassDrawable(
                topColor = Color.parseColor("#CC173D69"),
                bottomColor = Color.parseColor("#CC0A1B30"),
                strokeColor = Color.parseColor("#66BAE6FD"),
                radiusDp = 12f
            )
            setPadding(dp(10), dp(6), dp(10), dp(6))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        }

        val topActionsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        }

        departureBtn = Button(this).apply {
            setTextColor(Color.parseColor("#F0F9FF"))
            textSize = 11f
            setTypeface(typeface, Typeface.BOLD)
            background = winterGlassDrawable(
                topColor = Color.parseColor("#E01B4675"),
                bottomColor = Color.parseColor("#E00D223D"),
                strokeColor = Color.parseColor("#77BAE6FD"),
                radiusDp = 14f
            )
            setPadding(dp(8), dp(8), dp(8), dp(8))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.95f)
            setOnClickListener { showDepartureTimeDialog() }
        }

        hwModeToggleBtn = Button(this).apply {
            setTextColor(Color.parseColor("#E0F2FE"))
            textSize = 11f
            background = winterGlassDrawable(
                topColor = Color.parseColor("#D916375E"),
                bottomColor = Color.parseColor("#D90B1B33"),
                strokeColor = Color.parseColor("#557DD3FC"),
                radiusDp = 14f
            )
            setPadding(dp(8), dp(8), dp(8), dp(8))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.05f).apply {
                marginStart = dp(6)
            }
            setOnClickListener {
                hwForNextSchoolDay = !hwForNextSchoolDay
                prefs.edit().putBoolean("hw_for_next_day", hwForNextSchoolDay).apply()
                updateHwModeButtonLabel()
                renderDayTabs()
                renderLessonsForSelectedDay()
            }
        }

        val allHwBtn = Button(this).apply {
            text = "📚 Сводка ДЗ"
            setTextColor(Color.parseColor("#BAE6FD"))
            textSize = 11f
            background = winterGlassDrawable(
                topColor = Color.parseColor("#D9123354"),
                bottomColor = Color.parseColor("#D908182B"),
                strokeColor = Color.parseColor("#5538BDF8"),
                radiusDp = 14f
            )
            setPadding(dp(8), dp(8), dp(8), dp(8))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.95f).apply {
                marginStart = dp(6)
            }
            setOnClickListener { showAllHomeworkForDayDialog() }
        }

        topActionsRow.addView(departureBtn)
        topActionsRow.addView(hwModeToggleBtn)
        topActionsRow.addView(allHwBtn)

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
        headerCard.addView(liveLessonBannerTv)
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
                topColor = Color.parseColor("#CC0E1C33"),
                bottomColor = Color.parseColor("#E0060A14"),
                strokeColor = Color.parseColor("#557DD3FC"),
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
            text = "📌 Только ДЗ"
            setTextColor(Color.parseColor("#BAE6FD"))
            textSize = 11f
            background = winterGlassDrawable(
                topColor = Color.parseColor("#C211243D"),
                bottomColor = Color.parseColor("#C2081120"),
                strokeColor = Color.parseColor("#557DD3FC"),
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

        val bottomActionsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        }

        val checklistBtn = Button(this).apply {
            text = "🧤 Чек-лист"
            setTextColor(Color.parseColor("#E0F2FE"))
            textSize = 12f
            background = winterGlassDrawable(
                topColor = Color.parseColor("#D916385E"),
                bottomColor = Color.parseColor("#D90A192E"),
                strokeColor = Color.parseColor("#667DD3FC"),
                radiusDp = 16f
            )
            setPadding(dp(12), dp(12), dp(12), dp(12))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.75f)
            setOnClickListener { showChecklistDialog() }
        }

        val syncBtn = Button(this).apply {
            text = "🔄 Обновить виджет"
            setTextColor(Color.parseColor("#F0F9FF"))
            textSize = 12f
            setTypeface(typeface, Typeface.BOLD)
            background = winterGlassDrawable(
                topColor = Color.parseColor("#F20284C7"),
                bottomColor = Color.parseColor("#F20369A1"),
                strokeColor = Color.parseColor("#99BAE6FD"),
                radiusDp = 16f
            )
            setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(8)
            }
            setOnClickListener {
                ScheduleWidgetProvider.refreshAll(this@MainActivity)
                Toast.makeText(this@MainActivity, "🔄 Виджет обновлён", Toast.LENGTH_SHORT).show()
            }
        }

        bottomActionsRow.addView(checklistBtn)
        bottomActionsRow.addView(syncBtn)
        root.addView(bottomActionsRow)

        setContentView(root)
        recordDailyFlame(showToastOnIncrease = false)
        updateDepartureButtonLabel()
        updateHwModeButtonLabel()
        updateFilterButtonStyle()
        updateLiveLessonBanner()
        renderDayTabs()
        renderLessonsForSelectedDay()
    }

    private fun updateHwModeButtonLabel() {
        hwModeToggleBtn.text = if (hwForNextSchoolDay) "📅 ДЗ: На завтра" else "📅 ДЗ: Выб. день"
    }

    private fun updateLiveLessonBanner() {
        val nowCal = Calendar.getInstance()
        val nowMin = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
        val todayDow = nowCal.get(Calendar.DAY_OF_WEEK)
        val todayLessons = ScheduleWidgetProvider.getLessonsForDayOfWeek(todayDow)

        val active = todayLessons.firstOrNull { nowMin in it.startMin..it.endMin }
        val next = if (active == null) todayLessons.firstOrNull { nowMin < it.startMin } else null

        liveLessonBannerTv.text = when {
            active != null -> {
                val left = (active.endMin - nowMin).coerceAtLeast(0)
                "⚡ Сейчас идёт: ${ScheduleWidgetProvider.subjectEmoji(active.subject)} ${active.subject} · осталось $left мин"
            }
            next != null -> {
                val until = (next.startMin - nowMin).coerceAtLeast(0)
                "🕒 Следующий урок: ${ScheduleWidgetProvider.subjectEmoji(next.subject)}${next.subject} через $until мин (${next.timeLabel.substringBefore("–")})"
            }
            todayLessons.isEmpty() -> "✨ Сегодня выходной — можно спокойно подготовиться заранее"
            else -> "✨ Уроки на сегодня завершены · время готовить ДЗ на завтра"
        }
    }

    private fun subjectTemplate(subject: String): String {
        val s = subject.lowercase(Locale.getDefault())
        return when {
            "истор" in s -> "Параграф —, прочитать и ответить на вопросы"
            "матем" in s || "алгеб" in s || "геом" in s -> "№ —, выполнить примеры и задачу"
            "русск" in s -> "Упр. —, выучить правило"
            "литер" in s -> "Автор — произведение, прочитать и подготовить пересказ"
            "англ" in s || "иностр" in s -> "Слова и упр. в рабочей тетради"
            "биол" in s || "окруж" in s || "геогр" in s -> "Параграф —, сделать краткий конспект"
            else -> "Проверить задание по теме урока"
        }
    }

    private fun updateDepartureButtonLabel() {
        val prefs = getSharedPreferences(ScheduleWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
        val depMin = ScheduleWidgetProvider.getDepartureMinutes(prefs)
        departureBtn.text = "🧤 ${ScheduleWidgetProvider.formatMinutes(depMin)}"
    }

    private fun parseTimeToMinutes(raw: String): Int? {
        val cleaned = raw.trim().replace(".", ":")
        val parts = cleaned.split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour * 60 + minute
    }

    private fun showDepartureTimeDialog() {
        val prefs = getSharedPreferences(ScheduleWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
        val currentMin = ScheduleWidgetProvider.getDepartureMinutes(prefs)

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = winterGlassDrawable(
                topColor = Color.parseColor("#F7102442"),
                bottomColor = Color.parseColor("#FC060A14"),
                strokeColor = Color.parseColor("#77BAE6FD"),
                radiusDp = 24f
            )
            setPadding(dp(18), dp(18), dp(18), dp(18))
        }

        box.addView(TextView(this).apply {
            text = "🧤 Время выхода из дома"
            setTextColor(Color.parseColor("#7DD3FC"))
            textSize = 16f
            setTypeface(typeface, Typeface.BOLD)
        })

        box.addView(TextView(this).apply {
            text = "Выбери быстрый вариант или введи своё время (например 07:35):"
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 12f
            setPadding(0, dp(6), 0, dp(10))
        })

        val timeInput = EditText(this).apply {
            hint = "ЧЧ:ММ (например 07:40)"
            setText(ScheduleWidgetProvider.formatMinutes(currentMin))
            setTextColor(Color.parseColor("#F0F9FF"))
            setHintTextColor(Color.parseColor("#64748B"))
            textSize = 14f
            background = winterGlassDrawable(
                topColor = Color.parseColor("#D90B1526"),
                bottomColor = Color.parseColor("#E6050811"),
                strokeColor = Color.parseColor("#557DD3FC"),
                radiusDp = 12f
            )
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        box.addView(timeInput)

        val presets = listOf("07:20", "07:30", "07:40", "07:50")
        val presetsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        }

        for ((index, preset) in presets.withIndex()) {
            val pBtn = Button(this).apply {
                text = preset
                setTextColor(Color.parseColor("#E0F2FE"))
                textSize = 11f
                background = winterGlassDrawable(
                    topColor = Color.parseColor("#CC163861"),
                    bottomColor = Color.parseColor("#CC0A192E"),
                    strokeColor = Color.parseColor("#557DD3FC"),
                    radiusDp = 10f
                )
                setPadding(dp(6), dp(6), dp(6), dp(6))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (index > 0) marginStart = dp(6)
                }
                setOnClickListener { timeInput.setText(preset) }
            }
            presetsRow.addView(pBtn)
        }
        box.addView(presetsRow)

        AlertDialog.Builder(this)
            .setView(box)
            .setPositiveButton("Сохранить") { _, _ ->
                val parsed = parseTimeToMinutes(timeInput.text.toString())
                if (parsed == null) {
                    Toast.makeText(this, "Введи время в формате ЧЧ:ММ (00:00–23:59)", Toast.LENGTH_SHORT).show()
                } else {
                    prefs.edit().putInt(ScheduleWidgetProvider.KEY_DEPARTURE_MIN, parsed).apply()
                    updateDepartureButtonLabel()
                    ScheduleWidgetProvider.refreshAll(this)
                    Toast.makeText(
                        this,
                        "🧤 Время выхода обновлено: ${ScheduleWidgetProvider.formatMinutes(parsed)}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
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
            filterHwBtn.text = "📌 С ДЗ: ВКЛ"
            filterHwBtn.setTextColor(Color.parseColor("#F0F9FF"))
            filterHwBtn.background = winterGlassDrawable(
                topColor = Color.parseColor("#E60284C7"),
                bottomColor = Color.parseColor("#E6075985"),
                strokeColor = Color.parseColor("#99BAE6FD"),
                radiusDp = 14f
            )
        } else {
            filterHwBtn.text = "📌 Только ДЗ"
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
        val hwDayName = ScheduleWidgetProvider.dayShortName(targetHwDay(selectedDayOfWeek))
        val hwCount = lessons.count { lesson ->
            prefs.getString(hwStorageKey(selectedDayOfWeek, lesson.number), "").orEmpty().trim().isNotEmpty()
        }
        val doneCount = lessons.count { lesson ->
            val hasText = prefs.getString(hwStorageKey(selectedDayOfWeek, lesson.number), "").orEmpty().trim().isNotEmpty()
            hasText && prefs.getBoolean(hwDoneKey(selectedDayOfWeek, lesson.number), false)
        }
        val pct = if (lessons.isEmpty()) 0 else (hwCount * 100) / lessons.size
        dayStatsTv.text = "📊 Уроков: ${lessons.size} · ДЗ ($hwDayName):$hwCount ($pct\%) · Сделано: $doneCount"
    }

    private fun showAllHomeworkForDayDialog() {
        val prefs = getSharedPreferences(ScheduleWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
        val lessons = ScheduleWidgetProvider.getLessonsForDayOfWeek(selectedDayOfWeek)
        val hwDay = targetHwDay(selectedDayOfWeek)
        val hwDayTitle = ScheduleWidgetProvider.dayFullName(hwDay)
        val prefixLabel = if (hwForNextSchoolDay) "на завтра" else "на день"

        val lines = lessons.mapNotNull { lesson ->
            val hw = prefs.getString(hwStorageKey(selectedDayOfWeek, lesson.number), "").orEmpty().trim()
            if (hw.isNotEmpty()) {
                val isDone = prefs.getBoolean(hwDoneKey(selectedDayOfWeek, lesson.number), false)
                val status = if (isDone) "✅" else "⬜"
                val em = ScheduleWidgetProvider.subjectEmoji(lesson.subject)
                "$status ${lesson.number}.$em ${lesson.subject}:$hw"
            } else {
                null
            }
        }

        val summaryText = if (lines.isEmpty()) {
            "На $prefixLabel («$hwDayTitle») пока нет записанных домашних заданий."
        } else {
            "ДЗ $prefixLabel («$hwDayTitle»):\n\n" + lines.joinToString("\n")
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
                text = "📚 Сводка ДЗ · $hwDayTitle"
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
                cm.setPrimaryClip(ClipData.newPlainText("ДЗ 5В", summaryText))
                Toast.makeText(this, "📋 Сводка скопирована", Toast.LENGTH_SHORT).show()
            }
            .setNeutralButton("Очистить ДЗ") { _, _ ->
                val editor = prefs.edit()
                for (lesson in lessons) {
                    editor.remove(hwStorageKey(selectedDayOfWeek, lesson.number))
                    editor.remove(hwDoneKey(selectedDayOfWeek, lesson.number))
                }
                editor.apply()
                ScheduleWidgetProvider.refreshAll(this)
                updateDayStats()
                renderLessonsForSelectedDay()
                Toast.makeText(this, "🧹 ДЗ очищены", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Закрыть", null)
            .show()
    }

    private fun showChecklistDialog() {
        val prefs = getSharedPreferences(ScheduleWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
        val depStr = ScheduleWidgetProvider.formatMinutes(ScheduleWidgetProvider.getDepartureMinutes(prefs))
        val text = """
            🧤 Чек-лист ученика 5В:
            • 🔥 Заходи каждый день, чтобы не погас огонёк серии.
            • 🧤 Выход из дома вовремя к $depStr.
            • 📅 По умолчанию ДЗ записывается на следующий учебный день (завтра).
            • ✅ Отмечай выполненные задания, чтобы видеть прогресс.
            • ⚡ Указывай точного автора и задание, жми «Алиса ИИ» или дописывай «??».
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
                text = "🧤 iOS 27 Glass · 5В"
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
            .setPositiveButton("Понятно", null)
            .show()
    }

    private fun renderDayTabs() {
        val hwDayShort = ScheduleWidgetProvider.dayShortName(targetHwDay(selectedDayOfWeek))
        val modeSuffix = if (hwForNextSchoolDay) "на завтра ($hwDayShort)" else "на день ($hwDayShort)"
        selectedDayHintTv.text = "📅 День
