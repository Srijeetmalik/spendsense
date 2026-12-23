package com.spendsense.app.data

import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Generates six months of realistic Indian spending data relative to today,
 * so the app can be explored before SMS permission is granted.
 */
object DemoData {

    private data class Template(
        val category: Category,
        val merchants: List<String>,
        val min: Int,
        val max: Int,
        val weight: Int
    )

    private val TEMPLATES = listOf(
        Template(Category.FOOD, listOf("Swiggy", "Zomato", "Third Wave Coffee", "Haldiram's", "Local Restaurant"), 180, 1200, 6),
        Template(Category.GROCERIES, listOf("BigBasket", "Blinkit", "Zepto", "DMart", "Reliance Fresh"), 250, 2500, 4),
        Template(Category.SHOPPING, listOf("Amazon", "Flipkart", "Myntra", "Nykaa", "Decathlon"), 450, 3500, 3),
        Template(Category.TRANSPORT, listOf("Uber", "Ola", "Rapido", "Indian Oil", "Namma Metro"), 100, 1500, 3),
        Template(Category.ENTERTAINMENT, listOf("BookMyShow", "PVR Cinemas", "Spotify", "JioHotstar"), 119, 900, 2),
        Template(Category.HEALTH, listOf("Apollo Pharmacy", "PharmEasy", "Cult.fit"), 250, 2400, 1),
        Template(Category.TRANSFERS, listOf("Rahul Sharma", "Priya Nair", "Mom"), 300, 2000, 2)
    )

    private val TOTAL_WEIGHT = TEMPLATES.sumOf { it.weight }

    fun generate(now: Long = System.currentTimeMillis()): List<Transaction> {
        val zone = ZoneId.systemDefault()
        val nowDate = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val currentMonth = YearMonth.from(nowDate)
        val result = ArrayList<Transaction>()

        for (offset in 5 downTo 0) {
            val ym = currentMonth.minusMonths(offset.toLong())
            val isCurrent = offset == 0
            val maxDay = if (isCurrent) nowDate.dayOfMonth else ym.lengthOfMonth()
            val rng = Random(ym.year * 100 + ym.monthValue)
            var index = 0

            fun add(day: Int, hour: Int, minute: Int, type: TxType, amount: Double, merchant: String, category: Category) {
                val key = "demo:${ym.year}-${ym.monthValue}-${index++}"
                if (day > maxDay) return
                val ts = ym.atDay(day.coerceIn(1, ym.lengthOfMonth()))
                    .atTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
                    .atZone(zone).toInstant().toEpochMilli()
                if (ts > now) return
                result.add(
                    Transaction(
                        amount = amount,
                        type = type,
                        merchant = merchant,
                        category = category,
                        timestamp = ts,
                        account = "4821",
                        bank = "HDFC Bank",
                        isManual = false,
                        isDemo = true,
                        sourceKey = key
                    )
                )
            }

            // Recurring income & commitments
            add(1, 9, 30, TxType.CREDIT, 72_000.0, "Acme Technologies", Category.INCOME)
            add(1, 11, 15, TxType.DEBIT, 11_000.0, "Rent", Category.BILLS)
            add(5, 8, 45, TxType.DEBIT, 5_000.0, "Zerodha", Category.INVESTMENTS)
            add(7, 6, 0, TxType.DEBIT, 649.0, "Netflix", Category.ENTERTAINMENT)
            add(10, 19, 20, TxType.DEBIT, 1_150.0 + rng.nextInt(6) * 100.0, "BESCOM", Category.BILLS)
            add(12, 20, 10, TxType.DEBIT, 799.0, "Airtel", Category.BILLS)
            add(14, 18, 30, TxType.DEBIT, 2_000.0, "ATM Withdrawal", Category.CASH)

            // Occasional income and larger purchases to make trends interesting
            if (offset != 1 && offset != 4) {
                add(18, 16, 0, TxType.CREDIT, 8_000.0 + rng.nextInt(5) * 1_000.0, "Freelance Project", Category.INCOME)
            }
            if (offset == 2) add(20, 12, 0, TxType.DEBIT, 4_200.0, "MakeMyTrip", Category.TRAVEL)
            if (offset == 3) add(21, 14, 0, TxType.DEBIT, 2_399.0, "Coursera", Category.EDUCATION)
            if (offset == 5) add(19, 13, 0, TxType.DEBIT, 2_899.0, "Myntra", Category.SHOPPING)

            // Day-to-day variable spending
            val variableCount = if (isCurrent) 18 + rng.nextInt(3) else 20 + rng.nextInt(5)
            for (i in 0 until variableCount) {
                val template = pickTemplate(rng)
                val merchant = template.merchants[rng.nextInt(template.merchants.size)]
                val raw = template.min + rng.nextDouble() * (template.max - template.min)
                val amount = maxOf(49.0, (raw / 10.0).roundToInt() * 10.0 - 1.0)
                val day = 1 + rng.nextInt(maxDay)
                val hour = 8 + rng.nextInt(14)
                val minute = rng.nextInt(60)
                add(day, hour, minute, TxType.DEBIT, amount, merchant, template.category)
            }
        }
        return result.sortedByDescending { it.timestamp }
    }

    private fun pickTemplate(rng: Random): Template {
        var roll = rng.nextInt(TOTAL_WEIGHT)
        for (template in TEMPLATES) {
            roll -= template.weight
            if (roll < 0) return template
        }
        return TEMPLATES.first()
    }
}
