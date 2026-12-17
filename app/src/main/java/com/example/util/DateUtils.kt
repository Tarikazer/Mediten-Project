package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object DateUtils {
    private val isoFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }

    private val displayFormat: SimpleDateFormat
        get() = SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE)

    private val shortDisplayFormat: SimpleDateFormat
        get() = SimpleDateFormat("dd/MM", Locale.FRANCE)

    fun todayIso(): String {
        val cal = Calendar.getInstance()
        return isoFormat.format(cal.time)
    }

    fun millisToIso(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return isoFormat.format(cal.time)
    }

    fun isoToMillis(iso: String): Long? {
        if (iso.isBlank()) return null
        return try {
            isoFormat.parse(iso.trim())?.time
        } catch (_: Exception) {
            null
        }
    }

    fun formatDisplay(iso: String): String {
        if (iso.isBlank()) return ""
        return try {
            val d = isoFormat.parse(iso.trim()) ?: return iso
            displayFormat.format(d)
        } catch (_: Exception) {
            iso
        }
    }

    fun formatRange(duIso: String, auIso: String): String {
        val d1 = isoToCalendar(duIso)
        val d2 = isoToCalendar(auIso)
        return if (d1 != null && d2 != null) {
            val sameYear = d1.get(Calendar.YEAR) == d2.get(Calendar.YEAR)
            val s1 = if (sameYear) shortDisplayFormat.format(d1.time) else displayFormat.format(d1.time)
            val s2 = displayFormat.format(d2.time)
            "$s1 – $s2"
        } else {
            listOf(formatDisplay(duIso), formatDisplay(auIso)).filter { it.isNotBlank() }.joinToString(" – ")
        }
    }

    fun addDaysIso(iso: String, days: Int): String? {
        val cal = isoToCalendar(iso) ?: return null
        cal.add(Calendar.DAY_OF_MONTH, days)
        return isoFormat.format(cal.time)
    }

    /**
     * Compares two ISO "yyyy-MM-dd" strings lexicographically after validating format.
     */
    fun isDateBetweenInclusive(dateIso: String, startIso: String, endIso: String): Boolean {
        if (dateIso.length < 10 || startIso.length < 10 || endIso.length < 10) return false
        val d = dateIso.trim().take(10)
        val s = startIso.trim().take(10)
        val e = endIso.trim().take(10)
        return d >= s && d <= e
    }

    private fun isoToCalendar(iso: String): Calendar? {
        val ms = isoToMillis(iso) ?: return null
        return Calendar.getInstance().apply {
            timeInMillis = ms
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
}
