package com.spendsense.app.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.spendsense.app.SpendSenseApplication
import com.spendsense.app.data.Category
import com.spendsense.app.data.DemoData
import com.spendsense.app.data.SettingsStore
import com.spendsense.app.data.Transaction
import com.spendsense.app.data.TxType
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AppUiState(
    val loaded: Boolean = false,
    val onboardingDone: Boolean = false,
    val transactions: List<Transaction> = emptyList(),
    val monthlyBudget: Double = SettingsStore.DEFAULT_BUDGET,
    val autoTrack: Boolean = true,
    val lastScanAt: Long = 0L,
    val isSyncing: Boolean = false,
    val hasSmsPermission: Boolean = false,
    /** Explicit dark-mode override; `null` means follow the system theme. */
    val darkThemeOverride: Boolean? = null
) {
    val hasDemoData: Boolean get() = transactions.any { it.isDemo }
}

class AppViewModel(private val app: SpendSenseApplication) : ViewModel() {

    private val settings = app.settings
    private val repository = app.repository

    private val _uiState = MutableStateFlow(
        AppUiState(
            onboardingDone = settings.onboardingDone,
            monthlyBudget = settings.monthlyBudget,
            autoTrack = settings.autoTrack,
            lastScanAt = settings.lastScanAt,
            hasSmsPermission = hasSmsPermission(),
            darkThemeOverride = settings.darkThemeOverride
        )
    )
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.transactions.collect { transactions ->
                _uiState.update { it.copy(transactions = transactions) }
            }
        }
        viewModelScope.launch {
            repository.refresh()
            refreshFromSettings()
            _uiState.update { it.copy(loaded = true) }
            maybeAutoSync()
        }
    }

    private fun hasSmsPermission(): Boolean {
        val read = ContextCompat.checkSelfPermission(app, Manifest.permission.READ_SMS)
        val receive = ContextCompat.checkSelfPermission(app, Manifest.permission.RECEIVE_SMS)
        return read == PackageManager.PERMISSION_GRANTED && receive == PackageManager.PERMISSION_GRANTED
    }

    private fun refreshFromSettings() {
        _uiState.update {
            it.copy(
                onboardingDone = settings.onboardingDone,
                monthlyBudget = settings.monthlyBudget,
                autoTrack = settings.autoTrack,
                lastScanAt = settings.lastScanAt,
                hasSmsPermission = hasSmsPermission(),
                darkThemeOverride = settings.darkThemeOverride
            )
        }
    }

    private fun maybeAutoSync() {
        val state = _uiState.value
        val stale = state.lastScanAt == 0L || System.currentTimeMillis() - state.lastScanAt > 6 * 60 * 60 * 1000L
        if (state.onboardingDone && state.autoTrack && state.hasSmsPermission && stale) {
            syncSms(showResult = false)
        }
    }

    /** Called when the activity resumes, e.g. after the user returns from system settings. */
    fun refreshPermissionState() {
        val wasGranted = _uiState.value.hasSmsPermission
        val granted = hasSmsPermission()
        refreshFromSettings()
        if (granted && !wasGranted && _uiState.value.onboardingDone && settings.autoTrack) {
            syncSms(showResult = true)
        }
    }

    fun onSmsPermissionResult(granted: Boolean) {
        refreshPermissionState()
        if (granted) {
            settings.onboardingDone = true
            settings.autoTrack = true
            refreshFromSettings()
            syncSms(showResult = true)
        } else {
            _messages.tryEmit("SMS access was denied. You can still explore with sample data.")
        }
    }

    fun completeOnboarding() {
        settings.onboardingDone = true
        _uiState.update { it.copy(onboardingDone = true) }
    }

    fun setAutoTrack(enabled: Boolean) {
        settings.autoTrack = enabled
        _uiState.update { it.copy(autoTrack = enabled) }
        if (enabled) {
            if (_uiState.value.hasSmsPermission) syncSms(showResult = true)
            else _messages.tryEmit("Allow SMS access to turn on auto-tracking.")
        } else {
            _messages.tryEmit("Auto-tracking paused. Existing transactions are kept.")
        }
    }

    fun syncSms(showResult: Boolean = true) {
        if (_uiState.value.isSyncing) return
        if (!hasSmsPermission()) {
            refreshPermissionState()
            if (!hasSmsPermission()) {
                if (showResult) _messages.tryEmit("Allow SMS access to scan bank messages.")
                return
            }
        }
        _uiState.update { it.copy(isSyncing = true) }
        viewModelScope.launch {
            val result = repository.syncInbox()
            if (result.error == null) settings.lastScanAt = System.currentTimeMillis()
            _uiState.update {
                it.copy(
                    isSyncing = false,
                    lastScanAt = settings.lastScanAt,
                    hasSmsPermission = hasSmsPermission()
                )
            }
            if (showResult) {
                val text = when {
                    result.error != null -> result.error
                    result.scanned == 0 -> "No messages found in the last 24 months."
                    result.inserted > 0 -> "Found ${result.inserted} new transaction${if (result.inserted == 1) "" else "s"} from ${result.scanned} messages."
                    result.parsed > 0 -> "You're all caught up — ${result.parsed} transactions already tracked."
                    else -> "Scanned ${result.scanned} messages — no new bank alerts found."
                }
                _messages.tryEmit(text)
            }
        }
    }

    fun loadDemoData() {
        viewModelScope.launch {
            val inserted = repository.insertAll(DemoData.generate())
            settings.onboardingDone = true
            _uiState.update { it.copy(onboardingDone = true) }
            _messages.tryEmit(
                if (inserted > 0) "Sample data added — explore your dashboard!"
                else "Sample data is already loaded."
            )
        }
    }

    fun removeDemoData() {
        viewModelScope.launch {
            repository.deleteDemo()
            _messages.tryEmit("Sample data removed.")
        }
    }

    fun deleteAllData() {
        viewModelScope.launch {
            repository.deleteAll()
            _messages.tryEmit("All transactions deleted.")
        }
    }

    /** Pass `true`/`false` to force a theme, or `null` to follow the system setting again. */
    fun setDarkTheme(enabled: Boolean?) {
        settings.darkThemeOverride = enabled
        _uiState.update { it.copy(darkThemeOverride = enabled) }
    }

    fun setBudget(amount: Double) {
        if (amount <= 0.0) return
        settings.monthlyBudget = amount
        _uiState.update { it.copy(monthlyBudget = amount) }
        _messages.tryEmit("Monthly budget updated.")
    }

    fun addManual(amount: Double, type: TxType, merchant: String, category: Category) {
        if (amount <= 0.0 || merchant.isBlank()) return
        viewModelScope.launch {
            repository.addManual(amount, type, merchant, category)
            _messages.tryEmit("Transaction added.")
        }
    }

    fun updateTransaction(id: Long, merchant: String, amount: Double, type: TxType, category: Category) {
        if (amount <= 0.0 || merchant.isBlank()) return
        viewModelScope.launch {
            repository.update(id, merchant, amount, type, category)
            _messages.tryEmit("Transaction updated.")
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            repository.dismiss(id)
            _messages.tryEmit("Transaction deleted.")
        }
    }

    class Factory(private val app: SpendSenseApplication) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AppViewModel::class.java)) return AppViewModel(app) as T
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
