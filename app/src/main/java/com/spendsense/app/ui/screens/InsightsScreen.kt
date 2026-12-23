package com.spendsense.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spendsense.app.data.Transaction
import com.spendsense.app.ui.components.Avatar
import com.spendsense.app.ui.components.CategoryBarRow
import com.spendsense.app.ui.components.EmptyState
import com.spendsense.app.ui.components.ScreenTitle
import com.spendsense.app.ui.components.SectionHeader
import com.spendsense.app.ui.components.SpendCard
import com.spendsense.app.ui.components.SpendingBarChart
import com.spendsense.app.ui.components.WeekdayBarChart
import com.spendsense.app.ui.components.categoryIcon
import com.spendsense.app.ui.theme.Amber
import com.spendsense.app.ui.theme.CreditGreen
import com.spendsense.app.ui.theme.Indigo
import com.spendsense.app.ui.theme.WarningAmber
import com.spendsense.app.ui.theme.categoryColor
import com.spendsense.app.util.Analytics
import com.spendsense.app.util.CategorySpend
import com.spendsense.app.util.Formats
import com.spendsense.app.util.MerchantSpend
import com.spendsense.app.util.MonthSummary
import com.spendsense.app.util.WeekdaySpend
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun InsightsScreen(
    transactions: List<Transaction>,
    monthlyBudget: Double,
    onLoadDemo: () -> Unit
) {
    val now = System.currentTimeMillis()
    val currentMonth = remember(now / 60_000) { Analytics.monthOf(now) }
    val months = remember(currentMonth) { Analytics.lastMonths(6, now) }
    val summaries = remember(transactions, months) { Analytics.summaries(transactions, months) }
    var selectedIndex by rememberSaveable { mutableStateOf(5) }
    val index = selectedIndex.coerceIn(0, summaries.lastIndex)
    val selected = summaries[index]
    val previous = summaries.getOrNull(index - 1)

    val breakdown = remember(transactions, selected.month) { Analytics.categoryBreakdown(transactions, selected.month) }
    val merchants = remember(transactions, selected.month) { Analytics.topMerchants(transactions, selected.month, 5) }
    val weekdays = remember(transactions, selected.month) { Analytics.weekdaySpending(transactions, selected.month) }
    val average = remember(summaries) { Analytics.averageMonthlySpend(summaries) }
    val dominantDay = remember(weekdays) { weekdays.maxByOrNull { it.amount }?.takeIf { it.amount > 0.0 } }

    val primary = MaterialTheme.colorScheme.primary
    val error = MaterialTheme.colorScheme.error
    val observations = remember(
        transactions, selected, previous, breakdown, merchants, weekdays, monthlyBudget, currentMonth, primary, error
    ) {
        buildObservations(
            transactions = transactions,
            selected = selected,
            previous = previous,
            breakdown = breakdown,
            merchants = merchants,
            weekdays = weekdays,
            monthlyBudget = monthlyBudget,
            currentMonth = currentMonth,
            primaryColor = primary,
            errorColor = error
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        ScreenTitle(
            title = "Insights",
            subtitle = "Patterns and habits across your spending"
        )
        Spacer(Modifier.height(18.dp))

        if (transactions.isEmpty()) {
            SpendCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                EmptyState(
                    icon = Icons.AutoMirrored.Rounded.ShowChart,
                    title = "No insights yet",
                    message = "Once you have a few transactions, you'll see monthly trends, category breakdowns, weekday patterns and smart observations here.",
                    actionLabel = "Explore with sample data",
                    onAction = onLoadDemo
                )
            }
            Spacer(Modifier.height(124.dp))
            return@Column
        }

        SectionHeader(title = "Monthly trend")
        Spacer(Modifier.height(10.dp))
        TrendCard(
            summaries = summaries,
            selectedIndex = index,
            onSelect = { selectedIndex = it },
            selected = selected,
            previous = previous
        )
        Spacer(Modifier.height(16.dp))

        HighlightsCard(
            month = selected.month,
            average = average,
            topCategory = breakdown.firstOrNull(),
            topMerchant = merchants.firstOrNull(),
            dominantDay = dominantDay
        )
        Spacer(Modifier.height(24.dp))

        if (observations.isNotEmpty()) {
            SectionHeader(title = "Smart observations")
            Spacer(Modifier.height(10.dp))
            ObservationsCard(observations = observations)
            Spacer(Modifier.height(24.dp))
        }

        SectionHeader(title = "Category breakdown")
        Spacer(Modifier.height(10.dp))
        SpendCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Where it went in ${Formats.monthShort(selected.month)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "${Formats.inrWhole(selected.spent)} across ${breakdown.size} categor${if (breakdown.size == 1) "y" else "ies"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            if (breakdown.isEmpty()) {
                Text(
                    "No spending was recorded in ${Formats.monthYear(selected.month)}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                breakdown.forEach { item ->
                    CategoryBarRow(item = item)
                }
            }
        }
        Spacer(Modifier.height(24.dp))

        SectionHeader(title = "Spending by day of week")
        Spacer(Modifier.height(10.dp))
        SpendCard {
            Text(
                Formats.monthYear(selected.month),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "Debit spending grouped by weekday",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            WeekdayBarChart(data = weekdays, height = 128.dp)
            if (dominantDay != null && selected.spent > 0.0) {
                Spacer(Modifier.height(12.dp))
                val share = (dominantDay.amount / selected.spent * 100.0).roundToInt()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${fullDayName(dominantDay.label)} is your biggest spending day — ${Formats.inrWhole(dominantDay.amount)} ($share% of the month)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
        Spacer(Modifier.height(24.dp))

        SectionHeader(title = "Top merchants")
        Spacer(Modifier.height(10.dp))
        if (merchants.isEmpty()) {
            SpendCard {
                Text(
                    "No merchant spending recorded in ${Formats.monthYear(selected.month)}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            TopMerchantsCard(merchants = merchants, totalSpent = selected.spent, month = selected.month)
        }

        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Rounded.Lightbulb,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "All insights are calculated on this device",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
            )
        }
        Spacer(Modifier.height(124.dp))
    }
}

// -------------------------------------------------------------------------------------------------
// Trend
// -------------------------------------------------------------------------------------------------

@Composable
private fun TrendCard(
    summaries: List<MonthSummary>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    selected: MonthSummary,
    previous: MonthSummary?
) {
    val delta = previous?.let { Analytics.changePercent(selected.spent, it.spent) }
    SpendCard {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(
                    Formats.monthYear(selected.month),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    Formats.inrWhole(selected.spent),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (delta != null && selected.spent > 0.0) {
                val improved = delta <= 0.0
                Text(
                    text = "${if (improved) "↓" else "↑"} ${abs(delta).roundToInt()}% vs prev",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (improved) CreditGreen else MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        SpendingBarChart(
            data = summaries,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            height = 168.dp,
            highlightIndex = summaries.lastIndex
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            MonthStat(
                label = "Income",
                value = Formats.inrWhole(selected.income),
                valueColor = CreditGreen,
                modifier = Modifier.weight(1f)
            )
            MonthStat(
                label = "Saved",
                value = Formats.inrWhole(selected.saved),
                valueColor = if (selected.saved >= 0.0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f)
            )
            MonthStat(
                label = "Activity",
                value = "${selected.txCount} txn${if (selected.txCount == 1) "" else "s"}",
                valueColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Tap a bar to explore a different month",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
        )
    }
}

@Composable
private fun MonthStat(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Text(
            value,
            style = MaterialTheme.typography.titleSmall,
            color = valueColor,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// -------------------------------------------------------------------------------------------------
// Highlights
// -------------------------------------------------------------------------------------------------

@Composable
private fun HighlightsCard(
    month: YearMonth,
    average: Double,
    topCategory: CategorySpend?,
    topMerchant: MerchantSpend?,
    dominantDay: WeekdaySpend?
) {
    SpendCard(contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Highlights for ${Formats.monthYear(month)}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HighlightTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Category,
                label = "Top category",
                value = topCategory?.category?.label ?: "—",
                caption = topCategory?.let { "${Formats.inrWhole(it.amount)} • ${it.percent.roundToInt()}%" } ?: "No spending"
            )
            HighlightTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Storefront,
                label = "Top merchant",
                value = topMerchant?.merchant ?: "—",
                caption = topMerchant?.let { "${Formats.inrWhole(it.amount)} • ${it.count} payment${if (it.count == 1) "" else "s"}" } ?: "No spending"
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HighlightTile(
                modifier = Modifier.weight(1f),
                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                label = "Avg / month",
                value = Formats.inrWhole(average),
                caption = "Across active months"
            )
            HighlightTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.CalendarMonth,
                label = "Busiest day",
                value = dominantDay?.let { fullDayName(it.label) } ?: "—",
                caption = dominantDay?.let { Formats.inrWhole(it.amount) } ?: "No spending"
            )
        }
    }
}

@Composable
private fun HighlightTile(
    icon: ImageVector,
    label: String,
    value: String,
    caption: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            caption,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// -------------------------------------------------------------------------------------------------
// Smart observations
// -------------------------------------------------------------------------------------------------

private data class Observation(
    val icon: ImageVector,
    val accent: Color,
    val title: String,
    val body: String
)

private fun fullDayName(short: String): String = when (short) {
    "Mon" -> "Monday"
    "Tue" -> "Tuesday"
    "Wed" -> "Wednesday"
    "Thu" -> "Thursday"
    "Fri" -> "Friday"
    "Sat" -> "Saturday"
    "Sun" -> "Sunday"
    else -> short
}

private fun buildObservations(
    transactions: List<Transaction>,
    selected: MonthSummary,
    previous: MonthSummary?,
    breakdown: List<CategorySpend>,
    merchants: List<MerchantSpend>,
    weekdays: List<WeekdaySpend>,
    monthlyBudget: Double,
    currentMonth: YearMonth,
    primaryColor: Color,
    errorColor: Color
): List<Observation> {
    val result = mutableListOf<Observation>()
    val monthName = Formats.monthYear(selected.month)
    val monthShort = Formats.monthShort(selected.month)

    // Month-over-month change
    if (previous != null && previous.spent > 0.0 && selected.spent > 0.0) {
        val delta = Analytics.changePercent(selected.spent, previous.spent)
        if (delta != null) {
            val difference = abs(selected.spent - previous.spent)
            val pct = abs(delta).roundToInt()
            if (delta > 0.0) {
                result += Observation(
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    accent = WarningAmber,
                    title = "Spending rose $pct% vs ${Formats.monthShort(previous.month)}",
                    body = "You spent ${Formats.inrWhole(selected.spent)} in $monthName — about ${Formats.inrWhole(difference)} more than the month before."
                )
            } else if (delta < 0.0) {
                result += Observation(
                    icon = Icons.AutoMirrored.Rounded.TrendingDown,
                    accent = CreditGreen,
                    title = "Spending fell $pct% vs ${Formats.monthShort(previous.month)}",
                    body = "You spent ${Formats.inrWhole(selected.spent)} in $monthName — about ${Formats.inrWhole(difference)} less than the month before."
                )
            } else {
                result += Observation(
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    accent = WarningAmber,
                    title = "Spending held steady",
                    body = "You spent exactly the same as ${Formats.monthShort(previous.month)} — ${Formats.inrWhole(selected.spent)}."
                )
            }
        }
    } else if (previous != null && previous.spent <= 0.0 && selected.spent > 0.0) {
        result += Observation(
            icon = Icons.AutoMirrored.Rounded.TrendingUp,
            accent = Indigo,
            title = "First spending in a while",
            body = "No spending was recorded in ${Formats.monthShort(previous.month)}. In $monthName you spent ${Formats.inrWhole(selected.spent)}."
        )
    }

    // Budget check
    if (monthlyBudget > 0.0 && selected.spent > 0.0) {
        val used = (selected.spent / monthlyBudget * 100.0).roundToInt()
        if (selected.spent > monthlyBudget) {
            val over = selected.spent - monthlyBudget
            result += Observation(
                icon = Icons.Rounded.Warning,
                accent = errorColor,
                title = "Over budget in $monthShort",
                body = "Spending is ${Formats.inrWhole(over)} above your ${Formats.inrWhole(monthlyBudget)} monthly budget ($used% used)."
            )
        } else {
            val left = monthlyBudget - selected.spent
            val body = if (selected.month == currentMonth) {
                "You've used $used% of your ${Formats.inrWhole(monthlyBudget)} budget — ${Formats.inrWhole(left)} left for the rest of the month."
            } else {
                "You used $used% of your ${Formats.inrWhole(monthlyBudget)} monthly budget and stayed within it."
            }
            result += Observation(
                icon = Icons.Rounded.Savings,
                accent = primaryColor,
                title = "Within budget in $monthShort",
                body = body
            )
        }
    }

    // Top category
    val top = breakdown.firstOrNull()
    if (top != null) {
        val perTx = if (top.count > 0) top.amount / top.count else 0.0
        result += Observation(
            icon = categoryIcon(top.category),
            accent = categoryColor(top.category),
            title = "${top.category.label} led your spending",
            body = "${Formats.inrWhole(top.amount)} across ${top.count} transaction${if (top.count == 1) "" else "s"} — ${top.percent.roundToInt()}% of $monthName spending, about ${Formats.inrWhole(perTx)} per payment."
        )
    }

    // Top merchant
    val merchant = merchants.firstOrNull()
    if (merchant != null) {
        result += if (merchant.count > 1) {
            Observation(
                icon = Icons.Rounded.Storefront,
                accent = Amber,
                title = "${merchant.merchant} was your biggest merchant",
                body = "${Formats.inrWhole(merchant.amount)} over ${merchant.count} payments in $monthShort."
            )
        } else {
            Observation(
                icon = Icons.Rounded.Storefront,
                accent = Amber,
                title = "Biggest single purchase",
                body = "${merchant.merchant} — ${Formats.inrWhole(merchant.amount)} in $monthShort."
            )
        }
    }

    // Busiest weekday
    val busiest = weekdays.maxByOrNull { it.amount }?.takeIf { it.amount > 0.0 }
    if (busiest != null && selected.spent > 0.0) {
        val share = (busiest.amount / selected.spent * 100.0).roundToInt()
        val dayName = fullDayName(busiest.label)
        result += Observation(
            icon = Icons.Rounded.CalendarMonth,
            accent = Indigo,
            title = "$dayName is your biggest spending day",
            body = "${Formats.inrWhole(busiest.amount)} was spent on ${dayName}s in $monthShort — $share% of the month's total."
        )
    }

    // Savings rate
    if (selected.income > 0.0) {
        val saved = selected.income - selected.spent
        if (saved >= 0.0) {
            val rate = (saved / selected.income * 100.0).roundToInt()
            result += Observation(
                icon = Icons.Rounded.Payments,
                accent = CreditGreen,
                title = "You kept $rate% of your income",
                body = "Income of ${Formats.inrWhole(selected.income)} minus spending of ${Formats.inrWhole(selected.spent)} left ${Formats.inrWhole(saved)} in $monthShort."
            )
        } else {
            result += Observation(
                icon = Icons.Rounded.Warning,
                accent = errorColor,
                title = "Spending outpaced income",
                body = "You spent ${Formats.inrWhole(-saved)} more than the ${Formats.inrWhole(selected.income)} received in $monthShort."
            )
        }
    }

    // Small spends
    val smallSpends = transactions.filter {
        it.isDebit && Analytics.monthOf(it.timestamp) == selected.month && it.amount <= 200.0
    }
    if (smallSpends.size >= 3) {
        result += Observation(
            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
            accent = Amber,
            title = "Small spends add up",
            body = "${smallSpends.size} payments of ₹200 or less totalled ${Formats.inrWhole(smallSpends.sumOf { it.amount })} in $monthShort."
        )
    }

    return result
}

@Composable
private fun ObservationsCard(observations: List<Observation>) {
    SpendCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Lightbulb,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    "What stands out",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Generated on-device for the selected month",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        observations.forEachIndexed { index, item ->
            if (index > 0) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 2.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(item.accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        item.icon,
                        contentDescription = null,
                        tint = item.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        item.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        item.body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Top merchants
// -------------------------------------------------------------------------------------------------

@Composable
private fun TopMerchantsCard(
    merchants: List<MerchantSpend>,
    totalSpent: Double,
    month: YearMonth
) {
    SpendCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Biggest places you paid",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    Formats.monthYear(month),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.Rounded.Storefront,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        merchants.forEachIndexed { index, merchant ->
            if (index > 0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            }
            val share = if (totalSpent > 0.0) (merchant.amount / totalSpent).toFloat() else 0f
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Avatar(merchant.merchant, size = 38.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        merchant.merchant,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(share.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.78f))
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        Formats.inrWhole(merchant.amount),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "${merchant.count} payment${if (merchant.count == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
