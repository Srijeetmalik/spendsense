package com.spendsense.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spendsense.app.data.Category
import com.spendsense.app.data.Transaction
import com.spendsense.app.ui.components.CategoryIcon
import com.spendsense.app.ui.components.EmptyState
import com.spendsense.app.ui.components.ScreenTitle
import com.spendsense.app.ui.components.SpendCard
import com.spendsense.app.ui.components.TransactionRow
import com.spendsense.app.ui.components.categoryIcon
import com.spendsense.app.util.Analytics
import com.spendsense.app.util.Formats
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

private const val TYPE_ALL = "ALL"
private const val TYPE_DEBIT = "DEBIT"
private const val TYPE_CREDIT = "CREDIT"

@Composable
fun TransactionsScreen(
    transactions: List<Transaction>,
    onTransactionClick: (Long) -> Unit
) {
    var search by rememberSaveable { mutableStateOf("") }
    var typeFilter by rememberSaveable { mutableStateOf(TYPE_ALL) }
    var monthFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var categoryFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var monthMenuOpen by remember { mutableStateOf(false) }

    val availableMonths = remember(transactions) {
        transactions.map { Analytics.monthOf(it.timestamp) }.distinct().sortedDescending()
    }
    val categoryOptions = remember(transactions, monthFilter) {
        transactions
            .filter { monthFilter == null || Analytics.monthOf(it.timestamp).toString() == monthFilter }
            .map { it.category }
            .distinct()
            .sortedBy { it.ordinal }
    }

    LaunchedEffect(availableMonths) {
        if (monthFilter != null && availableMonths.none { it.toString() == monthFilter }) monthFilter = null
    }
    LaunchedEffect(categoryOptions) {
        if (categoryFilter != null && categoryOptions.none { it.name == categoryFilter }) categoryFilter = null
    }

    val filtered = remember(transactions, search, typeFilter, monthFilter, categoryFilter) {
        val query = search.trim()
        transactions.filter { tx ->
            val matchesSearch = query.isBlank() ||
                tx.merchant.contains(query, ignoreCase = true) ||
                tx.category.label.contains(query, ignoreCase = true) ||
                (tx.bank?.contains(query, ignoreCase = true) == true)
            val matchesType = when (typeFilter) {
                TYPE_DEBIT -> tx.isDebit
                TYPE_CREDIT -> tx.isCredit
                else -> true
            }
            val matchesMonth = monthFilter == null || Analytics.monthOf(tx.timestamp).toString() == monthFilter
            val matchesCategory = categoryFilter == null || tx.category.name == categoryFilter
            matchesSearch && matchesType && matchesMonth && matchesCategory
        }.sortedByDescending { it.timestamp }
    }

    val grouped = remember(filtered) {
        val zone = ZoneId.systemDefault()
        filtered.groupBy { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() }
    }
    val spent = remember(filtered) { filtered.filter { it.isDebit }.sumOf { it.amount } }
    val received = remember(filtered) { filtered.filter { it.isCredit }.sumOf { it.amount } }

    fun clearFilters() {
        search = ""
        typeFilter = TYPE_ALL
        monthFilter = null
        categoryFilter = null
    }

    val hasActiveFilters = search.isNotBlank() || typeFilter != TYPE_ALL || monthFilter != null || categoryFilter != null
    val selectedMonthLabel = monthFilter?.let { runCatching { Formats.monthYear(YearMonth.parse(it)) }.getOrNull() } ?: "All months"
    val today = LocalDate.now()

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "title") {
            ScreenTitle(
                title = "Transactions",
                subtitle = "${transactions.size} transaction${if (transactions.size == 1) "" else "s"} tracked on this device"
            )
        }

        item(key = "search") {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it.take(48) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search merchant, category or bank") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
            )
        }

        item(key = "filters") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Month dropdown
                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(13.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).clickable { monthMenuOpen = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = selectedMonthLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = monthMenuOpen,
                            onDismissRequest = { monthMenuOpen = false },
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            DropdownMenuItem(
                                text = { Text("All months") },
                                onClick = {
                                    monthFilter = null
                                    monthMenuOpen = false
                                },
                                leadingIcon = {
                                    if (monthFilter == null) Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            )
                            availableMonths.forEach { ym ->
                                val selected = monthFilter == ym.toString()
                                DropdownMenuItem(
                                    text = { Text(Formats.monthYear(ym), fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal) },
                                    onClick = {
                                        monthFilter = ym.toString()
                                        monthMenuOpen = false
                                    },
                                    leadingIcon = {
                                        if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                )
                            }
                        }
                    }

                    // Type segmented filter
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(13.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(3.dp)
                    ) {
                        listOf(TYPE_ALL to "All", TYPE_DEBIT to "Spent", TYPE_CREDIT to "Income").forEach { (value, label) ->
                            val selected = typeFilter == value
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { typeFilter = value }
                                    .padding(horizontal = 11.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                if (categoryOptions.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "cat-all") {
                            FilterChip(
                                selected = categoryFilter == null,
                                onClick = { categoryFilter = null },
                                label = { Text("All categories", style = MaterialTheme.typography.labelMedium) },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                        items(categoryOptions, key = { it.name }) { category ->
                            FilterChip(
                                selected = categoryFilter == category.name,
                                onClick = {
                                    categoryFilter = if (categoryFilter == category.name) null else category.name
                                },
                                label = { Text(category.label, style = MaterialTheme.typography.labelMedium) },
                                leadingIcon = {
                                    Icon(categoryIcon(category), contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }
            }
        }

        item(key = "summary") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${filtered.size} result${if (filtered.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                val summary = buildString {
                    if (spent > 0.0) append("Spent ${Formats.inrWhole(spent)}")
                    if (spent > 0.0 && received > 0.0) append("  •  ")
                    if (received > 0.0) append("Received ${Formats.inrWhole(received)}")
                }
                if (summary.isNotEmpty()) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "empty") {
                SpendCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                    EmptyState(
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        title = if (transactions.isEmpty()) "No transactions yet" else "No matching transactions",
                        message = if (transactions.isEmpty()) {
                            "Tap the + button to add a spend manually, or enable SMS tracking in Settings."
                        } else {
                            "Try a different search, month or category."
                        },
                        actionLabel = if (hasActiveFilters) "Clear filters" else null,
                        onAction = if (hasActiveFilters) ({ clearFilters() }) else null
                    )
                }
            }
        } else {
            grouped.forEach { (date, list) ->
                item(key = "date-$date") {
                    val daySpent = list.filter { it.isDebit }.sumOf { it.amount }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 2.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = Formats.dateHeader(date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(), today),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        if (daySpent > 0.0) {
                            Text(
                                text = "Spent ${Formats.inrWhole(daySpent)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                item(key = "group-$date") {
                    SpendCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                        list.forEachIndexed { index, tx ->
                            TransactionRow(transaction = tx, onClick = { onTransactionClick(tx.id) })
                            if (index < list.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 2.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
