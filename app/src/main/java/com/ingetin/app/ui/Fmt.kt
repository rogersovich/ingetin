package com.ingetin.app.ui

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

object Fmt {
    private val id = Locale.forLanguageTag("id-ID")
    private val shortDate = DateTimeFormatter.ofPattern("EEE, d MMM", id)
    private val longDate = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", id)
    private val month = DateTimeFormatter.ofPattern("MMMM", id)
    private val monthYear = DateTimeFormatter.ofPattern("MMMM yyyy", id)
    private val dayMonth = DateTimeFormatter.ofPattern("d MMM", id)

    fun rupiah(amount: Long): String = "Rp" + group(amount)

    fun group(amount: Long): String {
        val s = abs(amount).toString()
        val out = StringBuilder()
        s.forEachIndexed { i, c ->
            if (i > 0 && (s.length - i) % 3 == 0) out.append('.')
            out.append(c)
        }
        return (if (amount < 0) "-" else "") + out
    }

    fun date(d: LocalDate): String = d.format(shortDate)
    fun longDate(d: LocalDate): String = d.format(longDate)
    fun month(d: LocalDate): String = d.format(month).replaceFirstChar { it.uppercase() }

    /** Compact amount for chart labels: 950rb, 4,3 jt. */
    fun short(amount: Long): String = when {
        amount >= 1_000_000 -> {
            val tenths = (amount + 50_000) / 100_000
            if (tenths % 10 == 0L) "${tenths / 10} jt" else "${tenths / 10},${tenths % 10} jt"
        }
        amount >= 1_000 -> "${(amount + 500) / 1_000}rb"
        else -> amount.toString()
    }

    fun dayMonth(d: LocalDate): String = d.format(dayMonth)

    fun monthYear(d: LocalDate): String = d.format(monthYear).replaceFirstChar { it.uppercase() }

    fun time(minute: Int): String = "%02d.%02d".format(minute / 60, minute % 60)

    fun relative(days: Long): String = when {
        days < -1 -> "Telat ${-days} hari"
        days == -1L -> "Telat sejak kemarin"
        days == 0L -> "Hari ini"
        days == 1L -> "Besok"
        days < 7 -> "$days hari lagi"
        days < 14 -> "Minggu depan"
        else -> "$days hari lagi"
    }

    fun offset(d: Int): String = if (d == 0) "Hari H" else "H-$d"
}
