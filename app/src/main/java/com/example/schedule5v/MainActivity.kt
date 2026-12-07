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
                val sway = (kotlin.math.sin((elapsedSec * 1.4f + flake.phase).toDouble()).toFloat()) * dp(flake.driftAmpDp.toInt())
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
            setPadding(dp(12), dp(12), dp(1
