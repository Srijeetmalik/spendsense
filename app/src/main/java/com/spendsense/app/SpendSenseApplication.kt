package com.spendsense.app

import android.app.Application
import com.spendsense.app.data.SettingsStore
import com.spendsense.app.data.TransactionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SpendSenseApplication : Application() {

    lateinit var settings: SettingsStore
        private set
    lateinit var repository: TransactionRepository
        private set

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        settings = SettingsStore(this)
        repository = TransactionRepository(this)
        applicationScope.launch { repository.refresh() }
    }
}
