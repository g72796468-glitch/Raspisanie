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
                
