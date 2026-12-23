package com.spendsense.app.util

import com.spendsense.app.data.TxType
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

object Formats {

    // ---------------------------------------------------------------------------------------------
    // Currency (Indian digit grouping: 12,34,567)
    // ---------------------------------------------------------------------------------------------

    private fun groupIndian(digits: String): String {
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        val rest = digits.dropLast(3)
        val sb = StringBuilder()
        for ((index, ch) in rest.reversed().withIndex()) {
            if (index > 0 && index % 2 == 0) sb.append(',')
            sb.append(ch)
        }
        return sb.reverse().toString() + "," + lastThree
    }

    fun inr(amount: Double, decimals: Boolean = amount % 1.0 != 0.0, withSymbol: Boolean = true): String {
        val negative = amount < 0
        val formatted = String.format(Locale.US, if (decimals) "%.2f" else "%.0f", abs(amount))
        val parts = formatted.split(".")
        val grouped = groupIndian(parts[0]) + if (parts.size > 1) "." + parts[1] else ""
        val symbol = if (withSymbol) "₹" else ""
        return (if (negative) "-" else "") + symbol + grouped
    }

    fun inrWhole(amount: Double): String = inr(amount, decimals = false)

    fun inrSigned(amount: Double, type: TxType): String {
        val sign = if (type == TxType.CREDIT) "+" else "-"
        return sign + inr(abs(amount))
    }

    fun inrDecimal(amount: Double): String = inr(amount, decimals = true)

    fun compactInr(amount: Double): String {
        val absValue = abs(amount)
        val sign = if (amount < 0) "-" else ""
        fun trim(value: Double): String =
            if (abs(value - Math.round(value)) < 0.05) Math.round(value).toString()
            else String.format(Locale.US, "%.1f", value)

        return when {
            absValue >= 10_000_000 -> sign + "₹" + trim(absValue / 10_000_000) + "Cr"
            absValue >= 100_000 -> sign + "₹" + trim(absValue / 100_000) + "L"
            absValue >= 1_000 -> sign + "₹" + trim(absValue / 1_000) + "k"
            else -> sign + "₹" + Math.round(absValue)
        }
    }

    fun inputAmount(amount: Double): String =
        if (amount % 1.0 == 0.0) String.format(Locale.US, "%.0f", amount)
        else String.format(Locale.US, "%.2f", amount)

    // ---------------------------------------------------------------------------------------------
    // Dates & months
    // ---------------------------------------------------------------------------------------------

    private fun toDate(timestamp: Long): LocalDate =
        Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()

    fun monthShort(month: YearMonth): String =
        month.format(DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH))

    fun monthYear(month: YearMonth): String =
        month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))

    fun monthShortYear(month: YearMonth): String =
        month.format(DateTimeFormatter.ofPattern("MMM yy", Locale.ENGLISH))

    fun dateHeader(timestamp: Long, today: LocalDate = LocalDate.now()): String {
        val date = toDate(timestamp)
        val sameYear = date.year == today.year
        return when (date) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            else -> date.format(
                DateTimeFormatter.ofPattern(if (sameYear) "EEE, d MMM" else "d MMM yyyy", Locale.ENGLISH)
            )
        }
    }

    fun shortDate(timestamp: Long): String =
        toDate(timestamp).format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH))

    fun time(timestamp: Long): String =
        Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH))

    fun fullDateTime(timestamp: Long): String =
        toDate(timestamp).format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)) + " • " + time(timestamp)

    fun relativeSync(timestamp: Long, now: Long = System.currentTimeMillis()): String {
        if (timestamp <= 0L) return "Never"
        val diff = now - timestamp
        val minutes = diff / 60_000
        val hours = diff / 3_600_000
        val days = diff / 86_400_000
        return when {
            diff < 60_000 -> "Just now"
            minutes < 60 -> "$minutes min ago"
            hours < 24 -> "$hours hr ago"
            days < 2 -> "Yesterday"
            days < 7 -> "$days days ago"
            else -> shortDate(timestamp) + ", " + time(timestamp)
        }
    }

    fun initials(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.isEmpty()) return "?"
        return parts.take(2).map { it.first().uppercaseChar() }.joinToString("")
    }

    fun dayOfMonth(timestamp: Long): Int = toDate(timestamp).dayOfMonth
}
