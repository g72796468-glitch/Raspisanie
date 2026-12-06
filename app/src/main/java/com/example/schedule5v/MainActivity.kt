package com.example.schedule5v

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Calendar

class MainActivity : Activity() {

    data class LessonItem(
        val number: Int,
        val subject: String,
        val startMinutes: Int,
        val endMinutes: Int
    )

    private val departureMinutes = ScheduleWidgetProvider.DEPARTURE_MINUTES // 07:40
    private val keyDepartureEnabled = ScheduleWidgetProvider.KEY_DEPARTURE_ENABLED

    private val dayNames = mapOf(
        1 to "Понедельник",
        2 to "Вторник",
        3 to "Среда",
        4 to "Четверг",
        5 to "Пятница",
        6 to "Суббота",
        7 to "Воскресенье"
    )

    private val scheduleByDay: Map<Int, List<LessonItem>> = mapOf(
        1 to listOf(
            LessonItem(1, "Разговоры о важном", 8 * 60 + 15, 8 * 60 + 55),
            LessonItem(2, "Математика", 9 * 60 + 5, 9 * 60 + 45),
            LessonItem(3, "Русский язык", 10 * 60, 10 * 60 + 40),
            LessonItem(4, "Литература", 10 * 60 + 55, 11 * 60 + 35),
            LessonItem(5, "Английский язык", 11 * 60 + 50, 12 * 60 + 30),
            LessonItem(6, "Физкультура", 12 * 60 + 40, 13 * 60 + 20),
            LessonItem(7, "Технология", 13 * 60 + 30, 14 * 60 + 10)
        ),
        2 to listOf(
            LessonItem(1, "Математика", 8 * 60 + 15, 8 * 60 + 55),
            LessonItem(2, "Окружающий мир", 9 * 60 + 5, 9 * 60 + 45),
            LessonItem(3, "Русский язык", 10 * 60, 10 * 60 + 40),
            LessonItem(4, "ИЗО", 10 * 60 + 55, 11 * 60 + 35),
            LessonItem(5, "Технология", 11 * 60 + 50, 12 * 60 + 30),
            LessonItem(6, "Физкультура", 12 * 60 + 40, 13 * 60 + 20)
        ),
        3 to listOf(
            LessonItem(1, "Русский язык", 8 * 60 + 15, 8 * 60 + 55),
            LessonItem(2, "Математика", 9 * 60 + 5, 9 * 60 + 45),
            LessonItem(3, "Литература", 10 * 60, 10 * 60 + 40),
            LessonItem(4, "Английский язык", 10 * 60 + 55, 11 * 60 + 35),
            LessonItem(5, "Музыка", 11
