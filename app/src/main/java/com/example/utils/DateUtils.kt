package com.example.utils

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val isoFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayDayFormat get() = SimpleDateFormat("EEEE, d MMM", Locale.getDefault())
    private val shortDisplayFormat get() = SimpleDateFormat("d MMM", Locale.getDefault())
    private val monthYearFormat get() = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
    private val timeFormat get() = SimpleDateFormat("HH:mm", Locale.getDefault())

    fun todayIso(): String = isoFormat.format(Date())

    fun tomorrowIso(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, 1)
        return isoFormat.format(cal.time)
    }

    fun formatGreetingHeader(): String = displayDayFormat.format(Date())

    fun formatGreetingSalutation(name: String): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val greeting = when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
        return "$greeting, $name"
    }

    fun formatShortDate(iso: String?): String {
        if (iso.isNullOrBlank()) return ""
        return runCatching {
            val date = isoFormat.parse(iso) ?: return iso
            val today = todayIso()
            val tomorrow = tomorrowIso()
            when (iso) {
                today -> "Today"
                tomorrow -> "Tomorrow"
                else -> shortDisplayFormat.format(date)
            }
        }.getOrDefault(iso)
    }

    fun formatTimestamp(millis: Long): String {
        val date = Date(millis)
        val dateIso = isoFormat.format(date)
        return if (dateIso == todayIso()) {
            "Today, ${timeFormat.format(date)}"
        } else {
            "${shortDisplayFormat.format(date)}, ${timeFormat.format(date)}"
        }
    }

    fun monthLabel(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return monthYearFormat.format(cal.time)
    }

    fun daysInMonth(year: Int, monthZeroBased: Int): List<CalendarDay> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // 1=Sun..7=Sat
        val mondayOffset = (firstDayOfWeek + 5) % 7 // Convert to Mon=0..Sun=6
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val list = mutableListOf<CalendarDay>()
        repeat(mondayOffset) {
            list.add(CalendarDay(day = 0, iso = "", inMonth = false))
        }
        for (d in 1..maxDay) {
            cal.set(Calendar.DAY_OF_MONTH, d)
            list.add(CalendarDay(day = d, iso = isoFormat.format(cal.time), inMonth = true))
        }
        return list
    }

    fun parseDateToMillis(iso: String?, timeHHmm: String? = null): Long? {
        if (iso.isNullOrBlank()) return null
        return runCatching {
            val baseDate = isoFormat.parse(iso) ?: return null
            val cal = Calendar.getInstance().apply { time = baseDate }
            if (!timeHHmm.isNullOrBlank() && timeHHmm.contains(":")) {
                val parts = timeHHmm.split(":")
                cal.set(Calendar.HOUR_OF_DAY, parts[0].toIntOrNull() ?: 9)
                cal.set(Calendar.MINUTE, parts[1].toIntOrNull() ?: 0)
            } else {
                cal.set(Calendar.HOUR_OF_DAY, 9)
                cal.set(Calendar.MINUTE, 0)
            }
            cal.set(Calendar.SECOND, 0)
            cal.timeInMillis
        }.getOrNull()
    }
}

data class CalendarDay(
    val day: Int,
    val iso: String,
    val inMonth: Boolean
)
