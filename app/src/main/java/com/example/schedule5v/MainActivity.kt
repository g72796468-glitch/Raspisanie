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

class MainActivity : Activity() {

    private var selectedDayOfWeek: Int = Calendar.MONDAY
    private lateinit var listContainer: LinearLayout
    private lateinit var dayButtonsContainer: LinearLayout
    private lateinit var selectedDayHintTv: TextView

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
            setPadding(dp(16), dp(24), dp(16), dp(24))
        }

        val headerCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = winterGlassDrawable(
                topColor = Color.parseColor("#E6152B4A"),
                bottomColor = Color.parseColor("#F5070C18"),
                strokeColor = Color.parseColor("#5CB8ECFF"),
                radiusDp = 26f
            )
            setPadding(dp(18), dp(16), dp(18), dp(16))
        }

        val titleTv = TextView(this).apply {
            text = "❄️ Schedule 5V · iOS 27 Winter"
            setTextColor(Color.parseColor("#F0F9FF"))
            textSize = 21f
            setTypeface(typeface, Typeface.BOLD)
        }

        val subtitleTv = TextView(this).apply {
            text = "🌨️ Ледяное стекло · Допиши «??» в конце ДЗ для пошагового ИИ-разбора"
            setTextColor(Color.parseColor("#93C5FD"))
            textSize = 12f
            setPadding(0, dp(4), 0, 0)
        }

        val topActionsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        }

        val winterChecklistBtn = Button(this).apply {
            text = "🧤 Чек-лист зимы"
            setTextColor(Color.parseColor("#E0F2FE"))
            textSize = 12f
            background = winterGlassDrawable(
                topColor = Color.parseColor("#CC17365E"),
                bottomColor = Color.parseColor("#CC0C1D36"),
                strokeColor = Color.parseColor("#4D7DD3FC"),
                radiusDp = 14f
            )
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setOnClickListener { showWinterChecklistDialog() }
        }

        val nextDayBtn = Button(this).apply {
            text = "⏭️ След. день"
            setTextColor(Color.parseColor("#BAE6FD"))
            textSize = 12f
            background = winterGlassDrawable(
                topColor = Color.parseColor("#CC112A46"),
                bottomColor = Color.parseColor("#CC081526"),
                strokeColor = Color.parseColor("#4D38BDF8"),
                radiusDp = 14f
            )
            setPadding(dp(12), dp(8), dp(12), dp(8))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(8) }
            setOnClickListener {
                val idx = daysOrder.indexOf(selectedDayOfWeek)
                val nextIdx = if (idx == -1) 0 else (idx + 1) % daysOrder.size
                selectedDayOfWeek = daysOrder[nextIdx]
                renderDayTabs()
                renderLessonsForSelectedDay()
            }
        }

        topActionsRow.addView(winterChecklistBtn)
        topActionsRow.addView(nextDayBtn)

        selectedDayHintTv = TextView(this).apply {
            setTextColor(Color.parseColor("#7DD3FC"))
            textSize = 12f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(10), 0, 0)
        }

        headerCard.addView(titleTv)
        headerCard.addView(subtitleTv)
        headerCard.addView(topActionsRow)
        headerCard.addView(selectedDayHintTv)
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
            text = "❄️ Обновить виджет на экране"
            setTextColor(Color.parseColor("#F0F9FF"))
            background = winterGlassDrawable(
                topColor = Color.parseColor("#E60284C7"),
                bottomColor = Color.parseColor("#E60369A1"),
                strokeColor = Color.parseColor("#77BAE6FD"),
                radiusDp = 18f
            )
            setPadding(dp(16), dp(14), dp(16), dp(14))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
            setOnClickListener {
                ScheduleWidgetProvider.refreshAll(this@MainActivity)
                Toast.makeText(this@MainActivity, "❄️ Виджет обновлён", Toast.LENGTH_SHORT).show()
            }
        }
        root.addView(syncBtn)

        setContentView(root)
        renderDayTabs()
        renderLessonsForSelectedDay()
    }

    private fun showWinterChecklistDialog() {
        val text = """
            ❄️ Зимний чек-лист ученика 5В:
            • 🧤 Тёплая одежда и выход вовремя к 07:40.
            • 🥿 Сменка, тетради и зарядка в рюкзаке.
            • 📝 Допиши «??» в конце задания и нажми «Сохранить» — откроется пошаговый разбор.
            • 🌨️ После школы — тёплый чай и спокойный вечер.
        """.trimIndent()

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = winterGlassDrawable(
                topColor = Color.parseColor("#F20E1E36"),
                bottomColor = Color.parseColor("#F7060A14"),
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
                        topColor = Color.parseColor("#E60284C7"),
                        bottomColor = Color.parseColor("#E6075985"),
                        strokeColor = Color.parseColor("#88BAE6FD"),
                        radiusDp = 14f
                    )
                } else {
                    winterGlassDrawable(
                        topColor = Color.parseColor("#B80E1A2E"),
                        bottomColor = Color.parseColor("#B8080E1A"),
                        strokeColor = Color.parseColor("#2EBAE6FD"),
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
                background = winterGlassDrawable(
                    topColor = Color.parseColor("#D6111F38"),
                    bottomColor = Color.parseColor("#E6070C17"),
                    strokeColor = Color.parseColor("#42BAE6FD"),
                    radiusDp = 22f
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
                text = "🌨️ ${lesson.timeLabel}"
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
                background = winterGlassDrawable(
                    topColor = Color.parseColor("#B30A1322"),
                    bottomColor = Color.parseColor("#CC050811"),
                    strokeColor = Color.parseColor("#2E7DD3FC"),
                    radiusDp = 13f
                )
                setPadding(dp(11), dp(8), dp(11), dp(8))
            }

            val buttonsRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(8) }
            }

            val saveBtn = Button(this).apply {
                text = "Сохранить"
                setTextColor(Color.parseColor("#7DD3FC"))
                textSize = 12f
                background = winterGlassDrawable(
                    topColor = Color.parseColor("#B313365E"),
                    bottomColor = Color.parseColor("#B30A1D36"),
                    strokeColor = Color.parseColor("#447DD3FC"),
                    radiusDp = 12f
                )
                setPadding(dp(11), dp(8), dp(11), dp(8))
                setOnClickListener {
                    val rawText = hwInput.text.toString().trim()
                    prefs.edit().putString(key, rawText).apply()
                    ScheduleWidgetProvider.refreshAll(this@MainActivity)
                    Toast.makeText(this@MainActivity, "❄️ ДЗ сохранено", Toast.LENGTH_SHORT).show()
                    maybeTriggerSmartGdz(lesson, rawText)
                }
            }

            val gdzBtn = Button(this).apply {
                text = "⚡ ИИ-ГДЗ"
                setTextColor(Color.parseColor("#BAE6FD"))
                textSize = 12f
                background = winterGlassDrawable(
                    topColor = Color.parseColor("#B30C3B5E"),
                    bottomColor = Color.parseColor("#B3072238"),
                    strokeColor = Color.parseColor("#4438BDF8"),
                    radiusDp = 12f
                )
                setPadding(dp(11), dp(8), dp(11), dp(8))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginStart = dp(6) }
                setOnClickListener {
                    val currentText = hwInput.text.toString().removeSuffix("??").trim()
                    if (currentText.isEmpty()) {
                        Toast.makeText(this@MainActivity, "Сначала впиши задание", Toast.LENGTH_SHORT).show()
                    } else {
                        showStepByStepGdzDialog(lesson, currentText)
                    }
                }
            }

            val copyBtn = Button(this).apply {
                text = "📋"
                setTextColor(Color.parseColor("#E0F2FE"))
                textSize = 12f
                background = winterGlassDrawable(
                    topColor = Color.parseColor("#B3162842"),
                    bottomColor = Color.parseColor("#B30C1526"),
                    strokeColor = Color.parseColor("#33BAE6FD"),
                    radiusDp = 12f
                )
                setPadding(dp(10), dp(8), dp(10), dp(8))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginStart = dp(6) }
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
                text = "🧹"
                setTextColor(Color.parseColor("#CBD5E1"))
                textSize = 12f
                background = winterGlassDrawable(
                    topColor = Color.parseColor("#B3162842"),
                    bottomColor = Color.parseColor("#B30C1526"),
                    strokeColor = Color.parseColor("#33BAE6FD"),
                    radiusDp = 12f
                )
                setPadding(dp(10), dp(8), dp(10), dp(8))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginStart = dp(6) }
                setOnClickListener {
                    hwInput.setText("")
                    prefs.edit().remove(key).apply()
                    ScheduleWidgetProvider.refreshAll(this@MainActivity)
                    Toast.makeText(this@MainActivity, "🧹 Очищено", Toast.LENGTH_SHORT).show()
                }
            }

            buttonsRow.addView(saveBtn)
            buttonsRow.addView(gdzBtn)
            buttonsRow.addView(copyBtn)
            buttonsRow.addView(clearBtn)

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
            text = "❄️ ИИ-Разбор · ${ScheduleWidgetProvider.subjectEmoji(lesson.subject)} ${lesson.subject}"
            setTextColor(Color.parseColor("#7DD3FC"))
            textSize = 16f
            setTypeface(typeface, Typeface.BOLD)
        }

        val taskTv = TextView(this).apply {
            text = "Задание: $task"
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
            hint = "Вставь Gemini API ключ (AIza...)..."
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
            text = "⚡ Спросить ИИ по шагам"
            setTextColor(Color.parseColor("#F0F9FF"))
            background = winterGlassDrawable(
                topColor = Color.parseColor("#E60284C7"),
                bottomColor = Color.parseColor("#E60369A1"),
                strokeColor = Color.parseColor("#77BAE6FD"),
                radiusDp = 14f
            )
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        }

        val dialogBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = winterGlassDrawable(
                topColor = Color.parseColor("#F50D1B30"),
                bottomColor = Color.parseColor("#FA060A14"),
                strokeColor = Color.parseColor("#55BAE6FD"),
                radiusDp = 22f
            )
            setPadding(dp(18), dp(18), dp(18), dp(18))
            addView(header)
            addView(taskTv)
            addView(stepsTv)
            addView(keyInput)
            addView(aiAskBtn)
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
            val apiKey = keyInput.text.toString().trim()
            prefs.edit().putString("gemini_api_key", apiKey).apply()
            if (apiKey.isEmpty()) {
                Toast.makeText(this, "Добавь API-ключ, чтобы ИИ решил задачу онлайн", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            stepsTv.text = "❄️ ИИ разбирает задание по шагам..."
            Thread {
                val answer = fetchGeminiStepByStep(apiKey, lesson.subject, task)
                runOnUiThread {
                    stepsTv.text = answer
                }
            }.start()
        }

        dialog.show()
    }

    private fun buildLocalStepGuide(subject: String, task: String): String {
        return """
            Шаг 1. Пойми цель: что именно нужно найти, доказать или запомнить по теме «$task» ($subject).
            Шаг 2. Выпиши данные: определи условия, правила, формулы или ключевые термины из параграфа.
            Шаг 3. Реши по действиям: выполни задание последовательно, не пропуская промежуточные шаги.
            Шаг 4. Сделай проверку: подставь ответ обратно или перескажи вывод своими словами.

            ❄️ Подсказка: введи ключ Gemini ниже и нажми «Спросить ИИ по шагам», чтобы получить подробное решение именно под это условие.
        """.trimIndent()
    }

    private fun fetchGeminiStepByStep(apiKey: String, subject: String, task: String): String {
        return try {
            val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"
            val url = URL(endpoint)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                doOutput = true
                connectTimeout = 15000
                readTimeout = 25000
            }

            val prompt = "Ученик 5 класса по предмету '$subject' записал домашнее задание: '$task'. " +
                "Объясни решение максимально понятно и поочерёдно: Шаг 1, Шаг 2, Шаг 3, Итоговый ответ и короткая проверка. Без воды."

            val escapedPrompt = prompt
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")

            val body = """{"contents":[{"parts":[{"text":"$escapedPrompt"}]}]}"""
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            conn.disconnect()

            if (code !in 200..299) {
                return "Не удалось получить ответ от ИИ (код $code). Проверь ключ Gemini и сеть/VPN."
            }

            val marker = "\"text\":"
            var searchFrom = 0
            while (true) {
                val idx = raw.indexOf(marker, searchFrom)
                if (idx == -1) break
                val firstQuote = raw.indexOf("\"", idx + marker.length)
                if (firstQuote != -1) {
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
                    val text = sb.toString().trim()
                    if (text.isNotEmpty()) {
                        return text
                    }
                    searchFrom = i + 1
                } else {
                    break
                }
            }
            "ИИ ответил, но не удалось прочитать текст ответа."
        } catch (e: Exception) {
            "Ошибка запроса к ИИ: ${e.localizedMessage ?: "проверь сеть и VPN"}"
        }
    }

    private fun winterBackdropDrawable(): GradientDrawable {
        return GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(
                Color.parseColor("#0C1930"),
                Color.parseColor("#060A14"),
                Color.parseColor("#04060C")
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
