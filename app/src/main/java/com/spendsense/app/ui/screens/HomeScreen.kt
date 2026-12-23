package com.spendsense.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spendsense.app.data.Category
import com.spendsense.app.data.Transaction
import com.spendsense.app.ui.AppUiState
import com.spendsense.app.ui.components.Avatar
import com.spendsense.app.ui.components.DonutSlice
import com.spendsense.app.ui.components.EmptyState
import com.spendsense.app.ui.components.LegendDot
import com.spendsense.app.ui.components.Pill
import com.spendsense.app.ui.components.SectionHeader
import com.spendsense.app.ui.components.SpendCard
import com.spendsense.app.ui.components.SpendingBarChart
import com.spendsense.app.ui.components.SpendingDonut
import com.spendsense.app.ui.components.TransactionRow
import com.spendsense.app.ui.theme.CreditGreen
import com.spendsense.app.ui.theme.Gold
import com.spendsense.app.ui.theme.categoryColor
import com.spendsense.app.ui.theme.heroBrush
import com.spendsense.app.util.Analytics
import com.spendsense.app.util.CategorySpend
import com.spendsense.app.util.Formats
import com.spendsense.app.util.MonthSummary
import java.time.LocalTime
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    state: AppUiState,
    onOpenTransactions: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenSettings: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    onSync: () -> Unit,
    onAddManual: () -> Unit,
    onLoadDemo: () -> Unit
) {
    val transactions = state.transactions
    val now = System.currentTimeMillis()
    val currentMonth = remember(now / 60_000) { Analytics.monthOf(now) }
    val months = remember(currentMonth) { Analytics.lastMonths(6, now) }
    val summaries = remember(transactions, months) { Analytics.summaries(transactions, months) }
    val current = summaries.lastOrNull() ?: MonthSummary(currentMonth, 0.0, 0.0, 0)
    val breakdown = remember(transactions, currentMonth) { Analytics.categoryBreakdown(transactions, currentMonth) }
    val previous = summaries.getOrNull(summaries.lastIndex - 1)

    var selectedCategoryName by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedMonthIndex by rememberSaveable { mutableStateOf(5) }
    val activeCategory = selectedCategoryName?.let { name ->
        breakdown.firstOrNull { it.category.name == name }?.category
    }
    LaunchedEffect(breakdown) {
        if (selectedCategoryName != null && activeCategory == null) selectedCategoryName = null
    }

    val greeting = remember {
        when (LocalTime.now().hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(8.dp))

        // Header
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(greeting, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.height(2.dp))
                Text(
                    "Here's your money story for ${Formats.monthYear(currentMonth)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (state.hasSmsPermission) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    IconButton(onClick = onSync, enabled = !state.isSyncing, modifier = Modifier.size(42.dp)) {
                        if (state.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = "Scan bank messages",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.width(10.dp))
            }
            Box(Modifier.clip(CircleShape).clickable(onClick = onOpenSettings)) {
                Avatar("You")
            }
        }

        Spacer(Modifier.height(18.dp))

        if (transactions.isEmpty()) {
            if (state.isSyncing) {
                SyncingCard()
            } else {
                HomeEmptyCard(
                    hasSmsPermission = state.hasSmsPermission,
                    onAllowSms = onOpenSettings,
                    onScan = onSync,
                    onAddManual = onAddManual,
                    onLoadDemo = onLoadDemo
                )
            }
        } else {
            if (state.hasDemoData) {
                DemoBanner(onManage = onOpenSettings)
                Spacer(Modifier.height(12.dp))
            }

            HeroSpendCard(current = current, previous = previous, budget = state.monthlyBudget)
            Spacer(Modifier.height(24.dp))

            SectionHeader(title = "Spending trend", actionLabel = "Insights", onAction = onOpenInsights)
            Spacer(Modifier.height(10.dp))
            TrendCard(
                summaries = summaries,
                selectedIndex = selectedMonthIndex,
                onSelect = { selectedMonthIndex = it }
            )
            Spacer(Modifier.height(24.dp))

            SectionHeader(title = "Where your money went")
            Spacer(Modifier.height(10.dp))
            CategoryCard(
                breakdown = breakdown,
                total = current.spent,
                activeCategory = activeCategory,
                onSelect = { selectedCategoryName = it?.name }
            )
            Spacer(Modifier.height(24.dp))

            SectionHeader(title = "Recent transactions", actionLabel = "See all", onAction = onOpenTransactions)
            Spacer(Modifier.height(10.dp))
            RecentCard(transactions = transactions.take(5), onTransactionClick = onTransactionClick)
        }

        Spacer(Modifier.height(124.dp))
    }
}

// -------------------------------------------------------------------------------------------------
// Header helpers
// -------------------------------------------------------------------------------------------------

@Composable
private fun DemoBanner(onManage: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "You're exploring with sample data",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            TextButton(onClick = onManage) {
                Text("Manage", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun SyncingCard() {
    SpendCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 3.dp)
            Spacer(Modifier.height(16.dp))
            Text("Reading your bank messages…", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Finding debits, credits and merchants on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun HomeEmptyCard(
    hasSmsPermission: Boolean,
    onAllowSms: () -> Unit,
    onScan: () -> Unit,
    onAddManual: () -> Unit,
    onLoadDemo: () -> Unit
) {
    SpendCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
        EmptyState(
            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
            title = "No transactions yet",
            message = if (hasSmsPermission) {
                "Scan your bank messages, add a spend manually, or explore with sample data first."
            } else {
                "Allow SMS access to scan bank alerts automatically, add a spend manually, or try the app with sample data."
            }
        )
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (hasSmsPermission) {
                Button(onClick = onScan, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Scan bank messages")
                }
            } else {
                Button(onClick = onAllowSms, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Allow SMS tracking")
                }
            }
            OutlinedButton(onClick = onAddManual, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(50.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Add a transaction")
            }
            TextButton(onClick = onLoadDemo) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Explore with sample data")
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Hero card
// -------------------------------------------------------------------------------------------------

@Composable
private fun HeroSpendCard(current: MonthSummary, previous: MonthSummary?, budget: Double) {
    val shape = RoundedCornerShape(28.dp)
    val spent = current.spent
    val safeBudget = budget.coerceAtLeast(1.0)
    val rawProgress = (spent / safeBudget).toFloat().coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label = "budgetProgress"
    )
    val overBudget = spent > safeBudget
    val usedPercent = (spent / safeBudget * 100.0).roundToInt()
    val remaining = safeBudget - spent
    val progressColor = if (overBudget) Color(0xFFFF9B8A) else Gold
    val delta = previous?.let { Analytics.changePercent(spent, it.spent) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(heroBrush())
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.055f),
                radius = size.width * 0.46f,
                center = Offset(size.width * 0.95f, -size.height * 0.04f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.04f),
                radius = size.width * 0.32f,
                center = Offset(size.width * 0.05f, size.height * 1.02f)
            )
        }
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Text(
                text = "Spent in ${Formats.monthYear(current.month)}",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.78f)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = Formats.inrWhole(spent),
                style = MaterialTheme.typography.displayMedium,
                color = Color.White,
                maxLines = 1
            )
            if (delta != null && spent > 0.0) {
                Spacer(Modifier.height(10.dp))
                val improved = delta <= 0.0
                Pill(
                    text = "${if (improved) "↓" else "↑"} ${abs(delta).roundToInt()}% vs last month",
                    containerColor = Color.White.copy(alpha = 0.13f),
                    contentColor = if (improved) Color(0xFFA7F3D0) else Gold
                )
            }

            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Monthly budget",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.74f),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${Formats.inrWhole(spent)} of ${Formats.inrWhole(safeBudget)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(progressColor)
                )
            }
            Spacer(Modifier.height(7.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (overBudget) "${Formats.inrWhole(-remaining)} over budget" else "${Formats.inrWhole(remaining)} left this month",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (overBudget) Color(0xFFFFC1B6) else Color.White.copy(alpha = 0.82f),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "$usedPercent% used",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.82f)
                )
            }

            Spacer(Modifier.height(18.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HeroStat(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.SouthWest,
                    iconTint = Color(0xFFA7F3D0),
                    label = "Income",
                    value = Formats.inrWhole(current.income)
                )
                HeroStat(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Savings,
                    iconTint = Gold,
                    label = "Saved",
                    value = Formats.inrWhole(current.saved)
                )
            }
        }
    }
}

@Composable
private fun HeroStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(30.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(8.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
            Text(
                value,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Trend card
// -------------------------------------------------------------------------------------------------

@Composable
private fun TrendCard(
    summaries: List<MonthSummary>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    if (summaries.isEmpty()) return
    val index = selectedIndex.coerceIn(0, summaries.lastIndex)
    val selected = summaries[index]
    val previous = summaries.getOrNull(index - 1)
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
            selectedIndex = index,
            onSelect = onSelect,
            height = 160.dp,
            highlightIndex = summaries.lastIndex
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Tap a bar to see that month's spending",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
        )
    }
}

// -------------------------------------------------------------------------------------------------
// Category donut card
// -------------------------------------------------------------------------------------------------

private fun donutItems(breakdown: List<CategorySpend>): List<CategorySpend> {
    if (breakdown.size <= 5) return breakdown
    val top = breakdown.take(5).toMutableList()
    val rest = breakdown.drop(5)
    val restAmount = rest.sumOf { it.amount }
    val restCount = rest.sumOf { it.count }
    val otherIndex = top.indexOfFirst { it.category == Category.OTHER }
    if (otherIndex >= 0) {
        val existing = top[otherIndex]
        top[otherIndex] = existing.copy(amount = existing.amount + restAmount, count = existing.count + restCount)
    } else {
        top.add(CategorySpend(Category.OTHER, restAmount, restCount, 0.0))
    }
    return top
}

@Composable
private fun CategoryCard(
    breakdown: List<CategorySpend>,
    total: Double,
    activeCategory: Category?,
    onSelect: (Category?) -> Unit
) {
    val items = remember(breakdown) { donutItems(breakdown) }
    val safeTotal = if (total > 0.0) total else 1.0
    val slices = items.map {
        DonutSlice(
            category = it.category,
            amount = it.amount,
            fraction = (it.amount / safeTotal).toFloat(),
            color = categoryColor(it.category)
        )
    }

    SpendCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp)) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            SpendingDonut(
                slices = slices,
                total = total,
                selected = activeCategory,
                onSelect = onSelect,
                size = 214.dp
            )
        }
        if (breakdown.isEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                "No spending yet this month. Your categories will appear here.",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        } else {
            Spacer(Modifier.height(14.dp))
            items.forEach { item ->
                val isSelected = activeCategory == item.category
                val color = categoryColor(item.category)
                val fraction = item.amount / safeTotal
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) color.copy(alpha = 0.12f) else Color.Transparent)
                        .clickable { onSelect(if (isSelected) null else item.category) }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(color = color, size = 10.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = item.category.label,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        text = "${(fraction * 100).roundToInt()}%",
                        modifier = Modifier.width(38.dp),
                        textAlign = TextAlign.End,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = Formats.inrWhole(item.amount),
                        modifier = Modifier.widthIn(min = 72.dp),
                        textAlign = TextAlign.End,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Recent transactions
// -------------------------------------------------------------------------------------------------

@Composable
private fun RecentCard(transactions: List<Transaction>, onTransactionClick: (Long) -> Unit) {
    SpendCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
        transactions.forEachIndexed { index, tx ->
            TransactionRow(transaction = tx, onClick = { onTransactionClick(tx.id) })
            if (index < transactions.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 2.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                )
            }
        }
    }
}
