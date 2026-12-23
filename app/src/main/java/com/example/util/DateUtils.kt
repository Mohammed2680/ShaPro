package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

object DateUtils {
    private const val DAY_MILLIS = 86_400_000L

    fun formatDate(millis: Long): String {
        val formatter = SimpleDateFormat("yyyy/MM/dd", Locale.US)
        return formatter.format(Date(millis))
    }

    fun addMonths(startMillis: Long, months: Int): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = startMillis
        cal.add(Calendar.MONTH, months)
        return cal.timeInMillis
    }

    fun daysUntil(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): Int {
        val diff = targetMillis - nowMillis
        return ceil(diff.toDouble() / DAY_MILLIS).toInt()
    }

    fun ageInMonths(startMillis: Long, nowMillis: Long = System.currentTimeMillis()): Int {
        val diffDays = ((nowMillis - startMillis).coerceAtLeast(0L)) / DAY_MILLIS
        return (diffDays / 30L).toInt()
    }

    fun warrantyProgress(installedAtMillis: Long, warrantyMonths: Int, nowMillis: Long = System.currentTimeMillis()): Float {
        val endMillis = addMonths(installedAtMillis, warrantyMonths)
        val total = (endMillis - installedAtMillis).coerceAtLeast(1L).toFloat()
        val elapsed = (nowMillis - installedAtMillis).coerceIn(0L, total.toLong()).toFloat()
        return (1f - (elapsed / total)).coerceIn(0f, 1f)
    }

    fun formatMoney(value: Double): String {
        val nf = NumberFormat.getNumberInstance(Locale.US)
        nf.maximumFractionDigits = 0
        return nf.format(value)
    }

    fun formatDecimal(value: Double): String {
        return if (value % 1.0 == 0.0) {
            value.toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", value)
        }
    }

    fun remainingLabel(days: Int): String = when {
        days < 0 -> "متأخر ${-days} يوم"
        days == 0 -> "اليوم"
        days == 1 -> "غداً"
        days <= 30 -> "بعد $days يوم"
        else -> "بعد ${days / 30} شهر"
    }
}
