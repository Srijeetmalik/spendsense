package com.spendsense.app.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spendsense.app.BuildConfig
import com.spendsense.app.ui.AppUiState
import com.spendsense.app.ui.components.BudgetSheet
import com.spendsense.app.ui.components.ScreenTitle
import com.spendsense.app.ui.components.SectionHeader
import com.spendsense.app.ui.components.SpendCard
import com.spendsense.app.ui.theme.CreditGreen
import com.spendsense.app.ui.theme.WarningAmber
import com.spendsense.app.util.Formats

@Composable
fun SettingsScreen(
    state: AppUiState,
    onPermissionResult: (Boolean) -> Unit,
    onAutoTrackChange: (Boolean) -> Unit,
    onSync: () -> Unit,
    onLoadDemo: () -> Unit,
    onRemoveDemo: () -> Unit,
    onDeleteAll: () -> Unit,
    onSetBudget: (Double) -> Unit,
    onDarkThemeChange: (Boolean?) -> Unit
) {
    val context = LocalContext.current
    var showBudgetSheet by rememberSaveable { mutableStateOf(false) }
    var showDeleteAllDialog by rememberSaveable { mutableStateOf(false) }
    var showSettingsHint by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.READ_SMS] == true &&
            result[Manifest.permission.RECEIVE_SMS] == true
        showSettingsHint = !granted
        onPermissionResult(granted)
    }

    fun requestSmsPermission() {
        permissionLauncher.launch(
            arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)
        )
    }

    fun openAppSettings() {
        val intent = Intent(
            AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        context.startActivity(intent)
    }

    LaunchedEffect(state.hasSmsPermission) {
        if (state.hasSmsPermission) showSettingsHint = false
    }

    val colors = MaterialTheme.colorScheme
    val smsReady = state.hasSmsPermission

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        ScreenTitle(
            title = "Settings",
            subtitle = "Tracking, appearance, budget, data and privacy"
        )
        Spacer(Modifier.height(18.dp))

        // -----------------------------------------------------------------------------------------
        // Tracking
        // -----------------------------------------------------------------------------------------
        SectionHeader(title = "Tracking")
        Spacer(Modifier.height(10.dp))
        SpendCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
            // Auto-track
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SettingsBadge(icon = Icons.Rounded.Sms)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Auto-track from SMS",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Detect spends from bank & UPI alerts as they arrive",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = state.autoTrack && smsReady,
                    onCheckedChange = { checked ->
                        if (checked && !smsReady) requestSmsPermission()
                        else onAutoTrackChange(checked)
                    }
                )
            }

            SettingsDivider()

            // Permission status
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SettingsBadge(
                    icon = if (smsReady) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                    tint = if (smsReady) CreditGreen else WarningAmber,
                    container = if (smsReady) CreditGreen.copy(alpha = 0.16f) else WarningAmber.copy(alpha = 0.16f)
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (smsReady) "SMS access granted" else "SMS access needed",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (smsReady) {
                            "Bank alerts are read and stored only on this device."
                        } else {
                            "Allow access so SpendSense can find spends in your bank messages."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            if (!smsReady) {
                Button(
                    onClick = { requestSmsPermission() },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Allow SMS access", style = MaterialTheme.typography.titleSmall)
                }
                if (showSettingsHint) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "No prompt? SMS permission may be switched off for SpendSense in system settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    TextButton(
                        onClick = { openAppSettings() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open app settings")
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            SettingsDivider()

            // Scan now
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SettingsBadge(icon = Icons.Rounded.Refresh)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Scan bank messages",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Last scan: ${Formats.relativeSync(state.lastScanAt)} • last 24 months",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onSync,
                    enabled = !state.isSyncing,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    if (state.isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = colors.primary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Scanning", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Text("Scan now", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // -----------------------------------------------------------------------------------------
        // Appearance
        // -----------------------------------------------------------------------------------------
        SectionHeader(title = "Appearance")
        Spacer(Modifier.height(10.dp))
        SpendCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
            val systemDark = isSystemInDarkTheme()
            val darkTheme = state.darkThemeOverride ?: systemDark
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SettingsBadge(icon = Icons.Rounded.DarkMode)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Dark mode",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        when (state.darkThemeOverride) {
                            true -> "On — a dimmer palette that's easy on the eyes at night."
                            false -> "Off — using the light palette."
                            null -> "Following your phone's setting (currently ${if (systemDark) "dark" else "light"})."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = darkTheme,
                    onCheckedChange = onDarkThemeChange,
                    modifier = Modifier.testTag("dark-mode-switch")
                )
            }
            if (state.darkThemeOverride != null) {
                SettingsDivider()
                TextButton(
                    onClick = { onDarkThemeChange(null) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Match system setting", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // -----------------------------------------------------------------------------------------
        // Budget
        // -----------------------------------------------------------------------------------------
        SectionHeader(title = "Budget")
        Spacer(Modifier.height(10.dp))
        SpendCard(onClick = { showBudgetSheet = true }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SettingsBadge(icon = Icons.Rounded.Savings)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Monthly budget",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "${Formats.inrWhole(state.monthlyBudget)} per month • tap to change",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = "Edit budget",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        // -----------------------------------------------------------------------------------------
        // Data
        // -----------------------------------------------------------------------------------------
        SectionHeader(title = "Your data")
        Spacer(Modifier.height(10.dp))
        SpendCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
            // Sample data
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SettingsBadge(
                    icon = Icons.Rounded.AutoAwesome,
                    tint = colors.onSecondaryContainer,
                    container = colors.secondaryContainer
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (state.hasDemoData) "Sample data is loaded" else "Explore with sample data",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (state.hasDemoData) {
                            "Remove the demo transactions whenever you're ready. Real entries are untouched."
                        } else {
                            "Add six months of realistic spends to see every chart in action."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            if (state.hasDemoData) {
                OutlinedButton(
                    onClick = onRemoveDemo,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Remove sample data", style = MaterialTheme.typography.titleSmall)
                }
            } else {
                Button(
                    onClick = onLoadDemo,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Add sample data", style = MaterialTheme.typography.titleSmall)
                }
            }
            Spacer(Modifier.height(8.dp))

            SettingsDivider()

            // Delete all
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SettingsBadge(
                    icon = Icons.Rounded.Delete,
                    tint = colors.error,
                    container = colors.errorContainer.copy(alpha = 0.65f)
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Delete all transactions",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Removes ${state.transactions.size} transaction${if (state.transactions.size == 1) "" else "s"} from this device. This can't be undone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showDeleteAllDialog = true },
                enabled = state.transactions.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error)
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                Text("Delete all data", style = MaterialTheme.typography.titleSmall)
            }
            Spacer(Modifier.height(8.dp))
        }

        Spacer(Modifier.height(24.dp))

        // -----------------------------------------------------------------------------------------
        // Privacy
        // -----------------------------------------------------------------------------------------
        SectionHeader(title = "Privacy")
        Spacer(Modifier.height(10.dp))
        SpendCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        "Private by design",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                    Text(
                        "Your money data never leaves this phone",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            PrivacyPoint(
                icon = Icons.Rounded.WifiOff,
                title = "No internet permission",
                body = "SpendSense has no network access, so nothing can be uploaded, synced or sold."
            )
            PrivacyPoint(
                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                title = "Stored on this device",
                body = "Transactions and settings live in a local database with cloud backup disabled."
            )
            PrivacyPoint(
                icon = Icons.Rounded.CheckCircle,
                title = "You're in control",
                body = "Edit or delete any transaction, or wipe everything at once from this screen."
            )
        }

        Spacer(Modifier.height(22.dp))
        Text(
            text = "SpendSense ${BuildConfig.VERSION_NAME}",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "Made for India • No accounts, no ads, no tracking",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant.copy(alpha = 0.85f)
        )
        Spacer(Modifier.height(124.dp))
    }

    if (showBudgetSheet) {
        BudgetSheet(
            currentBudget = state.monthlyBudget,
            onDismiss = { showBudgetSheet = false },
            onSave = onSetBudget
        )
    }

    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            containerColor = colors.surface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Delete all transactions?") },
            text = {
                Text(
                    "This permanently removes ${state.transactions.size} transaction${if (state.transactions.size == 1) "" else "s"} and clears your charts. Your budget and other settings are kept.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteAllDialog = false
                        onDeleteAll()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error)
                ) {
                    Text("Delete all")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllDialog = false }) { Text("Cancel") }
            }
        )
    }
}

// -------------------------------------------------------------------------------------------------
// Helpers
// -------------------------------------------------------------------------------------------------

@Composable
private fun SettingsBadge(
    icon: ImageVector,
    tint: Color = MaterialTheme.colorScheme.primary,
    container: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(container),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
}

@Composable
private fun PrivacyPoint(
    icon: ImageVector,
    title: String,
    body: String
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 2.dp).size(17.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(1.dp))
            Text(
                body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
