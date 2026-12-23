package com.spendsense.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spendsense.app.data.Category
import com.spendsense.app.data.Transaction
import com.spendsense.app.data.TxType
import com.spendsense.app.ui.theme.CreditGreen
import com.spendsense.app.ui.theme.categoryColor
import com.spendsense.app.util.Formats

private fun sanitizeAmount(input: String): String {
    val filtered = input.filter { it.isDigit() || it == '.' }
    val firstDot = filtered.indexOf('.')
    if (firstDot == -1) return filtered.take(9)
    val whole = filtered.substring(0, firstDot).ifEmpty { "0" }.take(9)
    val decimals = filtered.substring(firstDot + 1).filter { it.isDigit() }.take(2)
    return "$whole.$decimals"
}

@Composable
private fun TypeToggle(
    type: TxType,
    onTypeChange: (TxType) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp)
    ) {
        listOf(TxType.DEBIT to "Expense", TxType.CREDIT to "Income").forEach { (option, label) ->
            val selected = type == option
            val contentColor = if (selected) {
                if (option == TxType.CREDIT) CreditGreen else MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) MaterialTheme.colorScheme.surface else Color.Transparent)
                    .clickable { onTypeChange(option) }
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (option == TxType.DEBIT) Icons.Rounded.NorthEast else Icons.Rounded.SouthWest,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(label, style = MaterialTheme.typography.labelLarge, color = contentColor, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryChips(
    type: TxType,
    selected: Category,
    onSelect: (Category) -> Unit
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Category.forType(type).forEach { option ->
            val color = categoryColor(option)
            FilterChip(
                selected = selected == option,
                onClick = { onSelect(option) },
                label = { Text(option.label, style = MaterialTheme.typography.labelMedium) },
                leadingIcon = {
                    Icon(categoryIcon(option), contentDescription = null, modifier = Modifier.size(16.dp))
                },
                shape = RoundedCornerShape(12.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = color.copy(alpha = 0.20f),
                    selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                    selectedLeadingIconColor = color,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    iconColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                border = null
            )
        }
    }
}

@Composable
private fun SheetHeader(title: String, subtitle: String, onClose: () -> Unit) {
    Row(verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Add transaction
// -------------------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionSheet(
    onDismiss: () -> Unit,
    onSave: (amount: Double, type: TxType, merchant: String, category: Category) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        AddTransactionContent(onDismiss = onDismiss, onSave = onSave)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddTransactionContent(
    onDismiss: () -> Unit,
    onSave: (amount: Double, type: TxType, merchant: String, category: Category) -> Unit
) {
    var type by rememberSaveable { mutableStateOf(TxType.DEBIT) }
    var amountText by rememberSaveable { mutableStateOf("") }
    var merchant by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(Category.FOOD) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        SheetHeader(
            title = "Add transaction",
            subtitle = "Log a cash spend or income manually. It is saved only on this device.",
            onClose = onDismiss
        )
        Spacer(Modifier.height(18.dp))

        TypeToggle(
            type = type,
            onTypeChange = { newType ->
                type = newType
                if (category !in Category.forType(newType)) {
                    category = if (newType == TxType.CREDIT) Category.INCOME else Category.FOOD
                }
                error = null
            }
        )
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = amountText,
            onValueChange = {
                amountText = sanitizeAmount(it)
                error = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Amount") },
            placeholder = { Text("0") },
            prefix = { Text("₹", style = MaterialTheme.typography.titleLarge) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(16.dp),
            textStyle = MaterialTheme.typography.titleLarge
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = merchant,
            onValueChange = {
                merchant = it.take(48)
                error = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(if (type == TxType.CREDIT) "Source" else "Merchant") },
            placeholder = { Text(if (type == TxType.CREDIT) "e.g. Salary, Freelance project" else "e.g. Swiggy, Rent, Local market") },
            leadingIcon = { Icon(Icons.Rounded.Storefront, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp)
        )
        Spacer(Modifier.height(18.dp))

        Text("Category", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(8.dp))
        CategoryChips(type = type, selected = category, onSelect = { category = it })
        Spacer(Modifier.height(12.dp))

        Text(
            text = "Today • " + Formats.time(System.currentTimeMillis()),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (error != null) {
            Spacer(Modifier.height(10.dp))
            Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }

        Spacer(Modifier.height(18.dp))
        Button(
            onClick = {
                val amount = amountText.toDoubleOrNull()
                when {
                    amount == null || amount <= 0.0 -> error = "Enter an amount greater than zero."
                    merchant.isBlank() -> error = "Add a merchant or source."
                    else -> {
                        onSave(amount, type, merchant.trim(), category)
                        onDismiss()
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(if (type == TxType.CREDIT) "Add income" else "Add expense", style = MaterialTheme.typography.titleSmall)
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Transaction detail / editor
// -------------------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailSheet(
    transaction: Transaction,
    onDismiss: () -> Unit,
    onSave: (merchant: String, amount: Double, type: TxType, category: Category) -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        TransactionDetailContent(transaction, onDismiss, onSave, onDelete)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TransactionDetailContent(
    transaction: Transaction,
    onDismiss: () -> Unit,
    onSave: (merchant: String, amount: Double, type: TxType, category: Category) -> Unit,
    onDelete: () -> Unit
) {
    var type by rememberSaveable(transaction.id) { mutableStateOf(transaction.type) }
    var amountText by rememberSaveable(transaction.id) { mutableStateOf(Formats.inputAmount(transaction.amount)) }
    var merchant by rememberSaveable(transaction.id) { mutableStateOf(transaction.merchant) }
    var category by rememberSaveable(transaction.id) { mutableStateOf(transaction.category) }
    var error by remember { mutableStateOf<String?>(null) }
    var showDeleteDialog by rememberSaveable(transaction.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryIcon(category, size = 52.dp, iconSize = 25.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = transaction.merchant,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = Formats.fullDateTime(transaction.timestamp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = Formats.inrSigned(amountText.toDoubleOrNull() ?: transaction.amount, type),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.displaySmall,
            color = if (type == TxType.CREDIT) CreditGreen else MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Pill(
                text = when {
                    transaction.isDemo -> "Sample data"
                    transaction.isManual -> "Added manually"
                    else -> "Auto-tracked from SMS"
                },
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                icon = if (transaction.isManual) Icons.AutoMirrored.Rounded.ReceiptLong else Icons.Rounded.Sms
            )
        }

        Spacer(Modifier.height(20.dp))
        Text("Type", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(8.dp))
        TypeToggle(
            type = type,
            onTypeChange = { newType ->
                type = newType
                if (category !in Category.forType(newType)) {
                    category = if (newType == TxType.CREDIT) Category.INCOME else Category.FOOD
                }
                error = null
            }
        )
        Spacer(Modifier.height(14.dp))

        OutlinedTextField(
            value = amountText,
            onValueChange = {
                amountText = sanitizeAmount(it)
                error = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Amount") },
            prefix = { Text("₹", style = MaterialTheme.typography.titleMedium) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(16.dp)
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = merchant,
            onValueChange = {
                merchant = it.take(48)
                error = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(if (type == TxType.CREDIT) "Source" else "Merchant") },
            leadingIcon = { Icon(Icons.Rounded.Storefront, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp)
        )
        Spacer(Modifier.height(16.dp))

        Text("Category", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(8.dp))
        CategoryChips(type = type, selected = category, onSelect = { category = it })

        val details = buildList {
            add("Date & time" to Formats.fullDateTime(transaction.timestamp))
            transaction.bank?.let { add("Bank" to it) }
            transaction.account?.let { add("Account / card" to "•••• $it") }
            transaction.sender?.let { add("SMS sender" to it) }
        }
        if (details.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    details.forEach { (label, value) ->
                        Row(Modifier.fillMaxWidth()) {
                            Text(
                                text = label,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = value,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.End
                            )
                        }
                    }
                }
            }
        }

        val sms = transaction.originalSms
        if (!sms.isNullOrBlank()) {
            Spacer(Modifier.height(16.dp))
            Text("Original message", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Sms,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "SMS from ${transaction.sender ?: "unknown sender"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = sms,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (error != null) {
            Spacer(Modifier.height(10.dp))
            Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }

        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = { showDeleteDialog = true },
                modifier = Modifier.height(54.dp),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(6.dp))
                Text("Delete", color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull()
                    when {
                        amount == null || amount <= 0.0 -> error = "Enter an amount greater than zero."
                        merchant.isBlank() -> error = "Add a merchant or source."
                        else -> {
                            onSave(merchant.trim(), amount, type, category)
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.weight(1f).height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save changes", style = MaterialTheme.typography.titleSmall)
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Delete this transaction?") },
            text = {
                Text(
                    "It will be removed from your totals and trends. Rescanning SMS will not bring it back.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                        onDismiss()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

// -------------------------------------------------------------------------------------------------
// Budget editor
//
// Implemented as a ModalBottomSheet (hosted in the main composition) rather than an AlertDialog:
// a TextField inside a Dialog/Popup sub-composition never lets the Compose Recomposer go idle
// (Google issue 503993979), which wastes a recomposition every frame on device and hangs
// Robolectric UI tests. The sheet also gives the keyboard more room on small screens.
// -------------------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetSheet(
    currentBudget: Double,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        BudgetSheetContent(currentBudget = currentBudget, onDismiss = onDismiss, onSave = onSave)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BudgetSheetContent(
    currentBudget: Double,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var amountText by rememberSaveable { mutableStateOf(Formats.inputAmount(currentBudget)) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        SheetHeader(
            title = "Monthly budget",
            subtitle = "Set a spending limit to track your progress each month.",
            onClose = onDismiss
        )
        Spacer(Modifier.height(18.dp))

        OutlinedTextField(
            value = amountText,
            onValueChange = {
                amountText = sanitizeAmount(it)
                error = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Budget amount") },
            prefix = { Text("₹", style = MaterialTheme.typography.titleLarge) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(16.dp),
            textStyle = MaterialTheme.typography.titleLarge
        )
        Spacer(Modifier.height(12.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            listOf(25_000.0, 40_000.0, 50_000.0, 75_000.0).forEach { preset ->
                FilterChip(
                    selected = amountText.toDoubleOrNull() == preset,
                    onClick = {
                        amountText = Formats.inputAmount(preset)
                        error = null
                    },
                    label = { Text(Formats.compactInr(preset), style = MaterialTheme.typography.labelMedium) },
                    shape = RoundedCornerShape(12.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = null
                )
            }
        }

        if (error != null) {
            Spacer(Modifier.height(6.dp))
            Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }

        Spacer(Modifier.height(18.dp))
        Button(
            onClick = {
                val value = amountText.toDoubleOrNull()
                if (value == null || value <= 0.0) {
                    error = "Enter an amount greater than zero."
                } else {
                    onSave(value)
                    onDismiss()
                }
            },
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("Save budget", style = MaterialTheme.typography.titleSmall)
        }
    }
}
