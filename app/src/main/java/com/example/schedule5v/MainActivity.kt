package com.example.schedule5v

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.URL
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import kotlin.math.sin
import kotlin.random.Random

class MainActivity : Activity() {

    private data class Snowflake(
        var xRatio: Float,
        var yRatio: Float,
        val radiusDp: Float,
        val speedPerSec: Float,
        val driftAmpDp: Float,
        val phase: Float,
        val alpha: Int
    )

    private inner class SnowfallOverlayView(ctx: Context) : View(ctx) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        private val flakes = List(34) { idx ->
            Snowflake(
                xRatio = Random.nextFloat(),
                yRatio = Random.nextFloat(),
                radiusDp = Random.nextFloat() * 2.4f + 1.4f,
                speedPerSec = Random.nextFloat() * 0.08f + 0.045f,
                driftAmpDp = Random.nextFloat() * 10f + 4f,
                phase = idx * 0.65f,
                alpha = Random.nextInt(75, 165)
            )
        }
        private val handler = Handler(Looper.getMainLooper())
        private var lastFrameMs = 0L
        private var elapsedSec = 0f
        var snowEnabled: Boolean = true
            set(value) {
                field = value
                visibility = if (value) VISIBLE else GONE
                if (value) {
                    lastFrameMs = System.currentTimeMillis()
                    handler.removeCallbacks(tickRunnable)
                    handler.post(tickRunnable)
                } else {
                    handler.removeCallbacks(tickRunnable)
                }
            }

        private val tickRunnable = object : Runnable {
            override fun run() {
                if (!snowEnabled) return
                val now = System.currentTimeMillis()
                val dt = if (lastFrameMs == 0L) 0.033f else ((now - lastFrameMs).coerceAtMost(80L)) / 1000f
                lastFrameMs = now
                elapsedSec += dt
                for (flake in flakes) {
                    flake.yRatio += flake.speedPerSec * dt
                    if (flake.yRatio > 1.05f) {
                        flake.yRatio = -0.05f
                        flake.xRatio = Random.nextFloat()
                    }
                }
                invalidate()
                handler.postDelayed(this, 33L)
            }
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            if (snowEnabled) {
                lastFrameMs = System.currentTimeMillis()
                handler.post(tickRunnable)
            }
        }

        override fun onDetachedFromWindow() {
            super.onDetachedFromWindow()
            handler.removeCallbacks(tickRunnable)
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (!snowEnabled || width == 0 || height == 0) return
            for (flake in flakes) {
                val sway = sin((elapsedSec * 1.4f + flake.phase).toDouble()).toFloat() * dp(flake.driftAmpDp.toInt())
                val cx = flake.xRatio * width + sway
                val cy = flake.yRatio * height
                paint.color = Color.argb(flake.alpha, 224, 242, 254)
                canvas.drawCircle(cx, cy, dp(flake.radiusDp.toInt()).toFloat().coerceAtLeast(2f), paint)
            }
        }
    }

    private var selectedDayOfWeek: Int = Calendar.MONDAY
    private var onlyWithHomework: Boolean = false
    private var snowEnabled: Boolean = true
    private var searchQuery: String = ""

    private lateinit var snowOverlay: SnowfallOverlayView
    private lateinit var listContainer: LinearLayout
    private lateinit var dayButtonsContainer: LinearLayout
    private lateinit var selectedDayHintTv: TextView
    private lateinit var dayStatsTv: TextView
    private lateinit var liveLessonBannerTv: TextView
    private lateinit var streakTv: TextView
    private lateinit var departureBtn: Button
    private lateinit var snowToggleBtn: Button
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

    private fun hwStorageKey(dayOfWeek: Int, lessonNumber: Int): String {
        val targetHwDay = nextSchoolDay(dayOfWeek)
        return "${ScheduleWidgetProvider.KEY_HW_PREFIX}${targetHwDay}_${lessonNumber}"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences(ScheduleWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
        snowEnabled = prefs.getBoolean("snow_enabled", true)

        val todayDow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        selectedDayOfWeek = if (todayDow in daysOrder) todayDow else Calendar.MONDAY

        val frameRoot = FrameLayout(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = winterBackdropDrawable()
            setPadding(dp(16), dp(22), dp(16), dp(22))
            layoutParams = FrameLayout.LayoutParams(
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
            text = "🌨️ iOS 27 Winter Glass · ДЗ на завтра и GigaChat без VPN"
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
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.05f)
            setOnClickListener { showDepartureTimeDialog() }
        }

        snowToggleBtn = Button(this).apply {
            setTextColor(Color.parseColor("#E0F2FE"))
            textSize = 11f
            background = winterGlassDrawable(
                topColor = Color.parseColor("#D916375E"),
                bottomColor = Color.parseColor("#D90B1B33"),
                strokeColor = Color.parseColor("#557DD3FC"),
                radiusDp = 14f
            )
            setPadding(dp(8), dp(8), dp(8), dp(8))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f).apply {
                marginStart = dp(6)
            }
            setOnClickListener {
                snowEnabled = !snowEnabled
                prefs.edit().putBoolean("snow_enabled", snowEnabled).apply()
                snowOverlay.snowEnabled = snowEnabled
                updateSnowButtonLabel()
            }
        }

        val allHwBtn = Button(this).apply {
            text = "📚 ДЗ завтра"
            setTextColor(Color.parseColor("#BAE6FD"))
            textSize = 11f
            background = winterGlassDrawable(
                topColor = Color.parseColor("#D9123354"),
                bottomColor = Color.parseColor("#D908182B"),
                strokeColor = Color.parseColor("#5538BDF8"),
                radiusDp = 14f
            )
            setPadding(dp(8), dp(8), dp(8), dp(8))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f).apply {
                marginStart = dp(6)
            }
            setOnClickListener { showAllHomeworkForDayDialog() }
        }

        topActionsRow.addView(departureBtn)
        topActionsRow.addView(snowToggleBtn)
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
            text = "❄️ Только ДЗ"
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
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.7f)
            setOnClickListener { showWinterChecklistDialog() }
        }

        val syncBtn = Button(this).apply {
            text = "❄️ Обновить виджет"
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
                Toast.makeText(this@MainActivity, "❄️ Виджет обновлён", Toast.LENGTH_SHORT).show()
            }
        }

        bottomActionsRow.addView(checklistBtn)
        bottomActionsRow.addView(syncBtn)
        root.addView(bottomActionsRow)

        snowOverlay = SnowfallOverlayView(this).apply {
            isClickable = false
            isFocusable = false
            snowEnabled = this@MainActivity.snowEnabled
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        frameRoot.addView(root)
        frameRoot.addView(snowOverlay)

        setContentView(frameRoot)
        recordDailyFlame(showToastOnIncrease = false)
        updateDepartureButtonLabel()
        updateSnowButtonLabel()
        updateFilterButtonStyle()
        updateLiveLessonBanner()
        renderDayTabs()
        renderLessonsForSelectedDay()
    }

    private fun updateSnowButtonLabel() {
        snowToggleBtn.text = if (snowEnabled) "❄️ Снег: ВКЛ" else "🌨️ Снег: ВЫКЛ"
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
                "❄️ Сейчас идёт: ${ScheduleWidgetProvider.subjectEmoji(active.subject)} ${active.subject} · осталось $left мин"
            }
            next != null -> {
                val until = (next.startMin - nowMin).coerceAtLeast(0)
                "🌨️ Следующий урок: ${ScheduleWidgetProvider.subjectEmoji(next.subject)} ${next.subject} через $until мин (${next.timeLabel.substringBefore("–")})"
            }
            todayLessons.isEmpty() -> "❄️ Сегодня выходной — снегопад и отдых"
            else -> "✨ Уроки на сегодня завершены · можно готовить ДЗ на завтра"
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
            • Заходи в Schedule 5V или записывай ДЗ на завтра каждый день.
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
        val hwDayName = ScheduleWidgetProvider.dayShortName(nextSchoolDay(selectedDayOfWeek))
        val hwCount = lessons.count { lesson ->
            prefs.getString(hwStorageKey(selectedDayOfWeek, lesson.number), "").orEmpty().trim().isNotEmpty()
        }
        val pct = if (lessons.isEmpty()) 0 else (hwCount * 100) / lessons.size
        dayStatsTv.text = "🌨️ Уроков: ${lessons.size} · ДЗ на завтра ($hwDayName): $hwCount ($pct%)"
    }

    private fun showAllHomeworkForDayDialog() {
        val prefs = getSharedPreferences(ScheduleWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
        val lessons = ScheduleWidgetProvider.getLessonsForDayOfWeek(selectedDayOfWeek)
        val hwDay = nextSchoolDay(selectedDayOfWeek)
        val hwDayTitle = ScheduleWidgetProvider.dayFullName(hwDay)

        val lines = lessons.mapNotNull { lesson ->
            val hw = prefs.getString(hwStorageKey(selectedDayOfWeek, lesson.number), "").orEmpty().trim()
            if (hw.isNotEmpty()) {
                val em = ScheduleWidgetProvider.subjectEmoji(lesson.subject)
                "${lesson.number}. $em ${lesson.subject}: $hw"
            } else {
                null
            }
        }

        val summaryText = if (lines.isEmpty()) {
            "❄️ На завтра («$hwDayTitle») пока нет записанных домашних заданий."
        } else {
            "❄️ ДЗ на завтра («$hwDayTitle»):\n\n" + lines.joinToString("\n")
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
                text = "📚 ДЗ на завтра · $hwDayTitle"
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
                cm.setPrimaryClip(ClipData.newPlainText("ДЗ на завтра 5В", summaryText))
                Toast.makeText(this, "📋 Сводка скопирована", Toast.LENGTH_SHORT).show()
            }
            .setNeutralButton("Очистить ДЗ завтра") { _, _ ->
                val editor = prefs.edit()
                for (lesson in lessons) {
                    editor.remove(hwStorageKey(selectedDayOfWeek, lesson.number))
                }
                editor.apply()
                ScheduleWidgetProvider.refreshAll(this)
                updateDayStats()
                renderLessonsForSelectedDay()
                Toast.makeText(this, "🧹 ДЗ на завтра очищены", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Закрыть", null)
            .show()
    }

    private fun showWinterChecklistDialog() {
        val prefs = getSharedPreferences(ScheduleWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
        val depStr = ScheduleWidgetProvider.formatMinutes(ScheduleWidgetProvider.getDepartureMinutes(prefs))
        val text = """
            ❄️ Зимний чек-лист ученика 5В:
            • 🔥 Заходи каждый день, чтобы не погас огонёк серии.
            • 🧤 Тёплая одежда и выход вовремя к $depStr.
            • 📚 Поля в уроках хранят ДЗ на завтра — так удобнее готовиться заранее.
            • ⚡ Указывай точного автора и задание, нажми «ИИ-ГДЗ» или допиши «??».
            • ❄️ Снегопад в приложении можно включать и выключать одной кнопкой.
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
        val hwDayShort = ScheduleWidgetProvider.dayShortName(nextSchoolDay(selectedDayOfWeek))
        selectedDayHintTv.text = "🧊 День: ${ScheduleWidgetProvider.dayFullName(selectedDayOfWeek)} · ДЗ на завтра ($hwDayShort)"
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
        val hwDayShort = ScheduleWidgetProvider.dayShortName(nextSchoolDay(selectedDayOfWeek))
        updateDayStats()

        val q = searchQuery.lowercase(Locale.getDefault())
        val lessons = allLessons.filter { lesson ->
            val savedHw = prefs.getString(hwStorageKey(selectedDayOfWeek, lesson.number), "").orEmpty()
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
            val em = ScheduleWidgetProvider.subjectEmoji(lesson.subject)
            val key = hwStorageKey(selectedDayOfWeek, lesson.number)
            val savedHw = prefs.getString(key, "").orEmpty()

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = winterGlassDrawable(
                    topColor = Color.parseColor("#E8172C4E"),
                    bottomColor = Color.parseColor("#F2070C17"),
                    strokeColor = Color.parseColor("#77C7EEFF"),
                    radiusDp = 24f
                )
                setPadding(dp(14), dp(12), dp(14), dp(12))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(10) }
            }

            val topRow = TextView(this).apply {
                val roomPart = if (lesson.roomOrNote.isNotBlank()) " · ${lesson.roomOrNote}" else ""
                text = "❄️ ${lesson.number}. $em ${lesson.subject}$roomPart"
                setTextColor(Color.parseColor("#F0F9FF"))
                textSize = 15f
                setTypeface(typeface, Typeface.BOLD)
            }

            val timeRow = TextView(this).apply {
                text = "🌨️ ${lesson.timeLabel} · ДЗ на завтра ($hwDayShort)"
                setTextColor(Color.parseColor("#94A3B8"))
                textSize = 12f
                setPadding(0, dp(2), 0, dp(8))
            }

            val hwInput = EditText(this).apply {
                hint = "ДЗ на завтра ($hwDayShort)... (допиши ?? для ИИ)"
                setText(savedHw)
                setTextColor(Color.parseColor("#E2E8F0"))
                setHintTextColor(Color.parseColor("#64748B"))
                textSize = 13f
                background = winterGlassDrawable(
                    topColor = Color.parseColor("#BD0B1526"),
                    bottomColor = Color.parseColor("#D6050811"),
                    strokeColor = Color.parseColor("#447DD3FC"),
                    radiusDp = 14f
                )
                setPadding(dp(11), dp(8), dp(11), dp(8))
            }

            val primaryRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(8) }
            }

            val saveBtn = Button(this).apply {
                text = "💾 Сохранить"
                setTextColor(Color.parseColor("#E0F2FE"))
                textSize = 12f
                background = winterGlassDrawable(
                    topColor = Color.parseColor("#CC143A66"),
                    bottomColor = Color.parseColor("#CC0A1F38"),
                    strokeColor = Color.parseColor("#557DD3FC"),
                    radiusDp = 12f
                )
                setPadding(dp(10), dp(8), dp(10), dp(8))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener {
                    val rawText = hwInput.text.toString().trim()
                    prefs.edit().putString(key, rawText).apply()
                    recordDailyFlame(showToastOnIncrease = true)
                    ScheduleWidgetProvider.refreshAll(this@MainActivity)
                    updateDayStats()
                    Toast.makeText(this@MainActivity, "❄️ ДЗ на завтра сохранено", Toast.LENGTH_SHORT).show()
                    maybeTriggerSmartGdz(lesson, rawText)
                }
            }

            val templateBtn = Button(this).apply {
                text = "⚡ Шаблон"
                setTextColor(Color.parseColor("#E0F2FE"))
                textSize = 11f
                background = winterGlassDrawable(
                    topColor = Color.parseColor("#CC173D66"),
                    bottomColor = Color.parseColor("#CC0A1E36"),
                    strokeColor = Color.parseColor("#557DD3FC"),
                    radiusDp = 12f
                )
                setPadding(dp(8), dp(8), dp(8), dp(8))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f).apply {
                    marginStart = dp(6)
                }
                setOnClickListener {
                    val tpl = subjectTemplate(lesson.subject)
                    hwInput.setText(tpl)
                    hwInput.setSelection(tpl.length)
                }
            }

            val gdzBtn = Button(this).apply {
                text = "⚡ ИИ-ГДЗ"
                setTextColor(Color.parseColor("#BAE6FD"))
                textSize = 12f
                background = winterGlassDrawable(
                    topColor = Color.parseColor("#CC0D3F66"),
                    bottomColor = Color.parseColor("#CC07243B"),
                    strokeColor = Color.parseColor("#5538BDF8"),
                    radiusDp = 12f
                )
                setPadding(dp(10), dp(8), dp(10), dp(8))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(6)
                }
                setOnClickListener {
                    val currentText = hwInput.text.toString().removeSuffix("??").trim()
                    if (currentText.isEmpty()) {
                        Toast.makeText(this@MainActivity, "Сначала впиши задание", Toast.LENGTH_SHORT).show()
                    } else {
                        showStepByStepGdzDialog(lesson, currentText)
                    }
                }
            }

            val secondaryRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(6) }
            }

            val addTriggerBtn = Button(this).apply {
                text = "＋ ??"
                setTextColor(Color.parseColor("#93C5FD"))
                textSize = 11f
                background = winterGlassDrawable(
                    topColor = Color.parseColor("#B8132742"),
                    bottomColor = Color.parseColor("#B80A1424"),
                    strokeColor = Color.parseColor("#447DD3FC"),
                    radiusDp = 12f
                )
                setPadding(dp(10), dp(7), dp(10), dp(7))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener {
                    val cur = hwInput.text.toString().trimEnd()
                    if (!cur.endsWith("??")) {
                        val updated = if (cur.isEmpty()) "??" else "$cur ??"
                        hwInput.setText(updated)
                        hwInput.setSelection(updated.length)
                    }
                }
            }

            val copyBtn = Button(this).apply {
                text = "📋 Копировать"
                setTextColor(Color.parseColor("#E0F2FE"))
                textSize = 11f
                background = winterGlassDrawable(
                    topColor = Color.parseColor("#B8132742"),
                    bottomColor = Color.parseColor("#B80A1424"),
                    strokeColor = Color.parseColor("#44BAE6FD"),
                    radiusDp = 12f
                )
                setPadding(dp(10), dp(7), dp(10), dp(7))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(6)
                }
                setOnClickListener {
                    val textToCopy = hwInput.text.toString().trim()
                    if (textToCopy.isEmpty()) {
                        Toast.makeText(this@MainActivity, "Поле пустое", Toast.LENGTH_SHORT).show()
                    } else {
                        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("ДЗ 5В", textToCopy))
                        Toast.makeText(this@MainActivity, "📋 Скопировано", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            val clearBtn = Button(this).apply {
                text = "🧹 Очистить"
                setTextColor(Color.parseColor("#F8FAFC"))
                textSize = 11f
                setTypeface(typeface, Typeface.BOLD)
                background = winterGlassDrawable(
                    topColor = Color.parseColor("#CC1E3A5F"),
                    bottomColor = Color.parseColor("#CC101D33"),
                    strokeColor = Color.parseColor("#66BAE6FD"),
                    radiusDp = 12f
                )
                setPadding(dp(10), dp(7), dp(10), dp(7))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(6)
                }
                setOnClickListener {
                    hwInput.setText("")
                    prefs.edit().remove(key).apply()
                    ScheduleWidgetProvider.refreshAll(this@MainActivity)
                    updateDayStats()
                    Toast.makeText(this@MainActivity, "🧹 ДЗ очищено", Toast.LENGTH_SHORT).show()
                }
            }

            primaryRow.addView(saveBtn)
            primaryRow.addView(templateBtn)
            primaryRow.addView(gdzBtn)

            secondaryRow.addView(addTriggerBtn)
            secondaryRow.addView(copyBtn)
            secondaryRow.addView(clearBtn)

            card.addView(topRow)
            card.addView(timeRow)
            card.addView(hwInput)
            card.addView(primaryRow)
            card.addView(secondaryRow)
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
        val savedKey = prefs.getString("gigachat_auth_key", "").orEmpty()
        val hwDayName = ScheduleWidgetProvider.dayShortName(nextSchoolDay(selectedDayOfWeek))

        val header = TextView(this).apply {
            text = "❄️ GigaChat Разбор · ${ScheduleWidgetProvider.subjectEmoji(lesson.subject)} ${lesson.subject}"
            setTextColor(Color.parseColor("#7DD3FC"))
            textSize = 16f
            setTypeface(typeface, Typeface.BOLD)
        }

        val taskTv = TextView(this).apply {
            text = "Задание на завтра ($hwDayName): $task"
            setTextColor(Color.parseColor("#F0F9FF"))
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
            hint = "Вставь Authorization Key из Studio Sber..."
            setText(savedKey)
            setTextColor(Color.parseColor("#F0F9FF"))
            setHintTextColor(Color.parseColor("#64748B"))
            textSize = 12f
            setPadding(dp(10), dp(8), dp(10), dp(8))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
        }

        val aiAskBtn = Button(this).apply {
            text = "⚡ Спросить GigaChat по шагам"
            setTextColor(Color.parseColor("#F0F9FF"))
            background = winterGlassDrawable(
                topColor = Color.parseColor("#F20284C7"),
                bottomColor = Color.parseColor("#F20369A1"),
                strokeColor = Color.parseColor("#88BAE6FD"),
                radiusDp = 14f
            )
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        }

        val localPlanBtn = Button(this).apply {
            text = "❄️ Офлайн-план по шагам"
            setTextColor(Color.parseColor("#BAE6FD"))
            textSize = 12f
            background = winterGlassDrawable(
                topColor = Color.parseColor("#CC112947"),
                bottomColor = Color.parseColor("#CC081526"),
                strokeColor = Color.parseColor("#4D7DD3FC"),
                radiusDp = 14f
            )
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }
            setOnClickListener {
                stepsTv.text = buildLocalStepGuide(lesson.subject, task)
            }
        }

        val dialogBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = winterGlassDrawable(
                topColor = Color.parseColor("#F70F203B"),
                bottomColor = Color.parseColor("#FC060A14"),
                strokeColor = Color.parseColor("#66BAE6FD"),
                radiusDp = 24f
            )
            setPadding(dp(18), dp(18), dp(18), dp(18))
            addView(header)
            addView(taskTv)
            addView(stepsTv)
            addView(keyInput)
            addView(aiAskBtn)
            addView(localPlanBtn)
        }

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#050811"))
            addView(dialogBox)
        }

        val dialog = AlertDialog.Builder(this)
            .setView(scroll)
            .setPositiveButton("Понятно", null)
            .create()

        aiAskBtn.setOnClickListener {
            val authKey = keyInput.text.toString().trim()
            prefs.edit().putString("gigachat_auth_key", authKey).apply()
            if (authKey.isEmpty()) {
                Toast.makeText(this, "Вставь Authorization Key из developers.sber.ru/studio", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            stepsTv.text = "❄️ GigaChat разбирает именно твоё задание: «$task»..."
            Thread {
                val answer = fetchGigaChatStepByStep(authKey, lesson.subject, task)
                runOnUiThread {
                    stepsTv.text = answer
                }
            }.start()
        }

        dialog.show()
    }

    private fun buildLocalStepGuide(subject: String, task: String): String {
        return """
            Задание для разбора: «$task» ($subject)

            Шаг 1. Пойми цель: проверь точного автора, тему и что именно нужно сделать по «$task».
            Шаг 2. Выпиши данные: запиши исходные числа, номера или факты именно из этого задания.
            Шаг 3. Реши по действиям: выполни шаги последовательно по заданному условию.
            Шаг 4. Сделай проверку: проверь ответ или вывод строго по этому же заданию.
        """.trimIndent()
    }

    private fun openSberConnection(urlStr: String): HttpsURLConnection {
        val trustAll = arrayOf<TrustManager>(object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        })
        val sslContext = SSLContext.getInstance("TLS").apply {
            init(null, trustAll, SecureRandom())
        }
        return (URL(urlStr).openConnection() as HttpsURLConnection).apply {
            sslSocketFactory = sslContext.socketFactory
            connectTimeout = 15000
            readTimeout = 25000
        }
    }

    private fun extractJsonStringField(raw: String, fieldName: String): String? {
        val marker = "\"$fieldName\":"
        var searchFrom = 0
        while (true) {
            val idx = raw.indexOf(marker, searchFrom)
            if (idx == -1) return null
            val firstQuote = raw.indexOf("\"", idx + marker.length)
            if (firstQuote == -1) return null
            var i = firstQuote + 1
            val sb = StringBuilder()
            while (i < raw.length) {
                val c = raw[i]
                if (c == '\\' && i + 1 < raw.length) {
                    when (raw[i + 1]) {
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        else -> sb.append(raw[i + 1])
                    }
                    i += 2
                } else if (c == '"') {
                    break
                } else {
                    sb.append(c)
                    i++
                }
            }
            val value = sb.toString().trim()
            if (value.isNotEmpty()) return value
            searchFrom = i + 1
        }
    }

    private fun escapeJson(value: String): String {
        return value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
    }

    private fun fetchGigaChatStepByStep(authKey: String, subject: String, task: String): String {
        return try {
            val cleanAuth = authKey.removePrefix("Basic ").trim()
            val oauthConn = openSberConnection("https://ngw.devices.sberbank.ru:9443/api/v2/oauth").apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("RqUID", UUID.randomUUID().toString())
                setRequestProperty("Authorization", "Basic $cleanAuth")
                doOutput = true
            }
            oauthConn.outputStream.use { it.write("scope=GIGACHAT_API_PERS".toByteArray(Charsets.UTF_8)) }

            val oauthCode = oauthConn.responseCode
            val oauthStream = if (oauthCode in 200..299) oauthConn.inputStream else oauthConn.errorStream
            val oauthRaw = BufferedReader(InputStreamReader(oauthStream, Charsets.UTF_8)).use { it.readText() }
            oauthConn.disconnect()

            if (oauthCode !in 200..299) {
                return "Ошибка авторизации GigaChat (код $oauthCode). Проверь Authorization Key из Studio Sber."
            }

            val accessToken = extractJsonStringField(oauthRaw, "access_token")
                ?: return "Не удалось получить access_token от GigaChat."

            val chatConn = openSberConnection("https://gigachat.devices.sberbank.ru/api/v1/chat/completions").apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Authorization", "Bearer $accessToken")
                doOutput = true
            }

            val systemMsg = escapeJson(
                "Ты помощник для ученика 5 класса. Разбирай СТРОГО то задание, автора, произведение и тему, " +
                    "которые указаны в запросе. Никогда не заменяй автора на другого и не подменяй задание другим. " +
                    "Если в задании не указан автор или номер — прямо напиши, что именно нужно уточнить. " +
                    "Ответ оформляй по шагам: Шаг 1, Шаг 2, Шаг 3, Итоговый ответ и проверка."
            )
            val userMsg = escapeJson("Предмет: $subject. Задание: $task")

            val body = """{"model":"GigaChat","messages":[{"role":"system","content":"$systemMsg"},{"role":"user","content":"$userMsg"}]}"""
            chatConn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }

            val chatCode = chatConn.responseCode
            val chatStream = if (chatCode in 200..299) chatConn.inputStream else chatConn.errorStream
            val chatRaw = BufferedReader(InputStreamReader(chatStream, Charsets.UTF_8)).use { it.readText() }
            chatConn.disconnect()

            if (chatCode !in 200..299) {
                return "Ошибка ответа GigaChat (код $chatCode). Проверь остаток бесплатных токенов в кабинете."
            }

            extractJsonStringField(chatRaw, "content")
                ?: "GigaChat ответил, но не удалось прочитать текст ответа."
        } catch (e: Exception) {
            "Ошибка запроса к GigaChat: ${e.localizedMessage ?: "проверь интернет"}"
        }
    }

    private fun winterBackdropDrawable(): GradientDrawable {
        return GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(
                Color.parseColor("#16315C"),
                Color.parseColor("#081224"),
                Color.parseColor("#04060D")
            )
        )
    }

    private fun winterGlassDrawable(
        topColor: Int,
        bottomColor: Int,
        strokeColor: Int,
        radiusDp: Float
    ): GradientDrawable {
        return GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(topColor, bottomColor)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            setStroke(dp(1), strokeColor)
            cornerRadius = dp(radiusDp.toInt()).toFloat()
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
