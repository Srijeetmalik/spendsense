package com.spendsense.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.spendsense.app.SpendSenseApplication
import com.spendsense.app.ui.components.AddTransactionSheet
import com.spendsense.app.ui.components.BrandMark
import com.spendsense.app.ui.components.TransactionDetailSheet
import com.spendsense.app.ui.screens.HomeScreen
import com.spendsense.app.ui.screens.InsightsScreen
import com.spendsense.app.ui.screens.OnboardingScreen
import com.spendsense.app.ui.screens.SettingsScreen
import com.spendsense.app.ui.screens.TransactionsScreen
import com.spendsense.app.ui.theme.SpendSenseTheme

private enum class SpendTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    TRANSACTIONS("Transactions", Icons.AutoMirrored.Rounded.ReceiptLong),
    INSIGHTS("Insights", Icons.Rounded.Insights),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

@Composable
fun SpendSenseRoot(app: SpendSenseApplication) {
    val vm: AppViewModel = viewModel(factory = AppViewModel.Factory(app))
    val state by vm.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(vm) {
        vm.messages.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    // Picks up permission changes made from system settings while the app was in the background.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        vm.refreshPermissionState()
    }

    val darkTheme = state.darkThemeOverride ?: isSystemInDarkTheme()

    SpendSenseTheme(darkTheme = darkTheme) {
        when {
            !state.loaded -> LoadingScreen()
            !state.onboardingDone -> OnboardingScreen(
                onEnableSms = { vm.onSmsPermissionResult(true) },
                onExploreDemo = { vm.loadDemoData() }
            )
            else -> MainScreen(
                state = state,
                vm = vm,
                snackbarHostState = snackbarHostState
            )
        }
    }
}

@Composable
private fun MainScreen(
    state: AppUiState,
    vm: AppViewModel,
    snackbarHostState: SnackbarHostState
) {
    var selectedTab by rememberSaveable { mutableStateOf(0) }
    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    var selectedTransactionId by rememberSaveable { mutableStateOf<Long?>(null) }
    val selectedTransaction = selectedTransactionId?.let { id ->
        state.transactions.firstOrNull { it.id == id }
    }
    val tabStateHolder = rememberSaveableStateHolder()

    // From any other tab, system back returns to Home before leaving the app.
    BackHandler(enabled = selectedTab != SpendTab.HOME.ordinal) {
        selectedTab = SpendTab.HOME.ordinal
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Crossfade(targetState = selectedTab, label = "tabContent") { tab ->
            tabStateHolder.SaveableStateProvider(tab) {
                when (tab) {
                    SpendTab.HOME.ordinal -> HomeScreen(
                        state = state,
                        onOpenTransactions = { selectedTab = SpendTab.TRANSACTIONS.ordinal },
                        onOpenInsights = { selectedTab = SpendTab.INSIGHTS.ordinal },
                        onOpenSettings = { selectedTab = SpendTab.SETTINGS.ordinal },
                        onTransactionClick = { id -> selectedTransactionId = id },
                        onSync = { vm.syncSms(true) },
                        onAddManual = { showAddSheet = true },
                        onLoadDemo = { vm.loadDemoData() }
                    )

                    SpendTab.TRANSACTIONS.ordinal -> TransactionsScreen(
                        transactions = state.transactions,
                        onTransactionClick = { id -> selectedTransactionId = id }
                    )

                    SpendTab.INSIGHTS.ordinal -> InsightsScreen(
                        transactions = state.transactions,
                        monthlyBudget = state.monthlyBudget,
                        onLoadDemo = { vm.loadDemoData() }
                    )

                    else -> SettingsScreen(
                        state = state,
                        onPermissionResult = { granted -> vm.onSmsPermissionResult(granted) },
                        onAutoTrackChange = { enabled -> vm.setAutoTrack(enabled) },
                        onSync = { vm.syncSms(true) },
                        onLoadDemo = { vm.loadDemoData() },
                        onRemoveDemo = { vm.removeDemoData() },
                        onDeleteAll = { vm.deleteAllData() },
                        onSetBudget = { amount -> vm.setBudget(amount) },
                        onDarkThemeChange = { enabled -> vm.setDarkTheme(enabled) }
                    )
                }
            }
        }

        val onTransactionsTab = selectedTab == SpendTab.TRANSACTIONS.ordinal

        if (onTransactionsTab) {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 20.dp, bottom = 96.dp),
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = "Add transaction",
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = if (onTransactionsTab) 164.dp else 92.dp)
        )

        BottomNavBar(
            selected = selectedTab,
            onSelect = { selectedTab = it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp)
        )
    }

    if (showAddSheet) {
        AddTransactionSheet(
            onDismiss = { showAddSheet = false },
            onSave = { amount, type, merchant, category ->
                vm.addManual(amount, type, merchant, category)
            }
        )
    }

    if (selectedTransaction != null) {
        TransactionDetailSheet(
            transaction = selectedTransaction,
            onDismiss = { selectedTransactionId = null },
            onSave = { merchant, amount, type, category ->
                vm.updateTransaction(selectedTransaction.id, merchant, amount, type, category)
            },
            onDelete = {
                vm.deleteTransaction(selectedTransaction.id)
                selectedTransactionId = null
            }
        )
    }
}

// -------------------------------------------------------------------------------------------------
// Floating bottom navigation
// -------------------------------------------------------------------------------------------------

@Composable
private fun BottomNavBar(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth().height(68.dp),
        shape = RoundedCornerShape(26.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.9f)),
        shadowElevation = 14.dp,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 5.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            SpendTab.entries.forEachIndexed { index, tab ->
                val isSelected = selected == index
                val container by animateColorAsState(
                    targetValue = if (isSelected) colors.primary else Color.Transparent,
                    animationSpec = tween(220),
                    label = "tabContainer"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) colors.onPrimary else colors.onSurfaceVariant,
                    animationSpec = tween(220),
                    label = "tabContent"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("tab-${tab.name.lowercase()}")
                        .clip(RoundedCornerShape(20.dp))
                        .background(container)
                        .selectable(
                            selected = isSelected,
                            onClick = { onSelect(index) },
                            role = Role.Tab,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = contentColor,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Loading
// -------------------------------------------------------------------------------------------------

@Composable
private fun LoadingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF0F4637)),
                contentAlignment = Alignment.Center
            ) {
                BrandMark(Modifier.size(52.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "SpendSense",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(20.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.5.dp,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
