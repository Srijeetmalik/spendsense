package com.spendsense.app.util

import com.spendsense.app.data.Category
import com.spendsense.app.data.Transaction
import com.spendsense.app.data.TxType
import java.time.DayOfWeek
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.abs

data class MonthSummary(
    val month: YearMonth,
    val spent: Double,
    val income: Double,
    val txCount: Int
) {
    val saved: Double get() = income - spent
}

data class CategorySpend(
    val category: Category,
    val amount: Double,
    val count: Int,
    val percent: Double
)

data class MerchantSpend(
    val merchant: String,
    val amount: Double,
    val count: Int
)

data class WeekdaySpend(
    val label: String,
    val amount: Double
)

object Analytics {

    fun monthOf(timestamp: Long): YearMonth {
        val date = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
        return YearMonth.of(date.year, date.monthValue)
    }

    fun lastMonths(count: Int, now: Long = System.currentTimeMillis()): List<YearMonth> {
        val current = monthOf(now)
        return (count - 1 downTo 0).map { current.minusMonths(it.toLong()) }
    }

    fun transactionsInMonth(transactions: List<Transaction>, month: YearMonth): List<Transaction> =
        transactions.filter { monthOf(it.timestamp) == month }

    fun summary(transactions: List<Transaction>, month: YearMonth): MonthSummary {
        val inMonth = transactionsInMonth(transactions, month)
        var spent = 0.0
        var income = 0.0
        for (tx in inMonth) {
            if (tx.type == TxType.DEBIT) spent += tx.amount else income += tx.amount
        }
        return MonthSummary(month, spent, income, inMonth.size)
    }

    fun summaries(transactions: List<Transaction>, months: List<YearMonth>): List<MonthSummary> =
        months.map { summary(transactions, it) }

    fun categoryBreakdown(transactions: List<Transaction>, month: YearMonth? = null): List<CategorySpend> {
        val debits = transactions.filter { tx ->
            tx.type == TxType.DEBIT && (month == null || monthOf(tx.timestamp) == month)
        }
        if (debits.isEmpty()) return emptyList()
        val total = debits.sumOf { it.amount }
        val grouped = debits.groupBy { it.category }
        return grouped.map { (category, list) ->
            val amount = list.sumOf { it.amount }
            CategorySpend(
                category = category,
                amount = amount,
                count = list.size,
                percent = if (total > 0) amount / total * 100.0 else 0.0
            )
        }.sortedByDescending { it.amount }
    }

    fun topMerchants(transactions: List<Transaction>, month: YearMonth?, limit: Int = 5): List<MerchantSpend> {
        val debits = transactions.filter { tx ->
            tx.type == TxType.DEBIT && (month == null || monthOf(tx.timestamp) == month)
        }
        return debits
            .groupBy { it.merchant.trim() }
            .map { (merchant, list) -> MerchantSpend(merchant, list.sumOf { it.amount }, list.size) }
            .sortedByDescending { it.amount }
            .take(limit)
    }

    fun weekdaySpending(transactions: List<Transaction>, month: YearMonth): List<WeekdaySpend> {
        val labels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val totals = DoubleArray(7)
        val zone = ZoneId.systemDefault()
        for (tx in transactions) {
            if (tx.type != TxType.DEBIT || monthOf(tx.timestamp) != month) continue
            val date = Instant.ofEpochMilli(tx.timestamp).atZone(zone).toLocalDate()
            totals[date.dayOfWeek.value - 1] += tx.amount
        }
        return labels.mapIndexed { index, label -> WeekdaySpend(label, totals[index]) }
    }

    fun changePercent(current: Double, previous: Double): Double? {
        if (previous <= 0.0) return null
        return (current - previous) / previous * 100.0
    }

    fun averageMonthlySpend(summaries: List<MonthSummary>): Double {
        val active = summaries.filter { it.spent > 0.0 }
        return if (active.isEmpty()) 0.0 else active.sumOf { it.spent } / active.size
    }

    fun dominantWeekday(transactions: List<Transaction>, month: YearMonth): WeekdaySpend? =
        weekdaySpending(transactions, month).maxByOrNull { it.amount }?.takeIf { it.amount > 0.0 }

    fun spentOnWeekday(transactions: List<Transaction>, month: YearMonth, day: DayOfWeek): Double =
        weekdaySpending(transactions, month).getOrNull(day.value - 1)?.amount ?: 0.0

    fun percent(value: Double, total: Double): Double = if (total <= 0.0) 0.0 else abs(value) / total * 100.0
}
