package com.spendsense.app.data

import android.content.Context
import com.spendsense.app.sms.SmsScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.UUID

class TransactionRepository(context: Context) {

    private val appContext = context.applicationContext
    private val db = SpendDb(appContext)

    private val _transactions = MutableStateFlow<List<Transaction>>(emptyList())
    val transactions: StateFlow<List<Transaction>> = _transactions.asStateFlow()

    suspend fun refresh() = withContext(Dispatchers.IO) {
        _transactions.value = db.getAll()
    }

    suspend fun insertAll(transactions: List<Transaction>): Int = withContext(Dispatchers.IO) {
        if (transactions.isEmpty()) return@withContext 0
        val count = db.insertAll(transactions)
        _transactions.value = db.getAll()
        count
    }

    suspend fun addManual(
        amount: Double,
        type: TxType,
        merchant: String,
        category: Category,
        timestamp: Long = System.currentTimeMillis()
    ): Long = withContext(Dispatchers.IO) {
        val tx = Transaction(
            amount = amount,
            type = type,
            merchant = merchant.trim(),
            category = category,
            timestamp = timestamp,
            isManual = true,
            sourceKey = "manual:${UUID.randomUUID()}"
        )
        val id = db.insert(tx)
        _transactions.value = db.getAll()
        id
    }

    suspend fun update(id: Long, merchant: String, amount: Double, type: TxType, category: Category) =
        withContext(Dispatchers.IO) {
            db.update(id, merchant.trim(), amount, type, category)
            _transactions.value = db.getAll()
        }

    suspend fun dismiss(id: Long) = withContext(Dispatchers.IO) {
        db.dismiss(id)
        _transactions.value = db.getAll()
    }

    suspend fun deleteAll() = withContext(Dispatchers.IO) {
        db.deleteAll()
        _transactions.value = db.getAll()
    }

    suspend fun deleteDemo() = withContext(Dispatchers.IO) {
        db.deleteDemo()
        _transactions.value = db.getAll()
    }

    /** Scans the last 24 months of SMS and stores any new transaction alerts. */
    suspend fun syncInbox(): SyncResult = withContext(Dispatchers.IO) {
        val since = System.currentTimeMillis() - 730L * 24 * 60 * 60 * 1000
        try {
            val raw = SmsScanner.readInbox(appContext, since)
            val parsed = SmsScanner.parseAll(raw)
            val inserted = db.insertAll(parsed)
            _transactions.value = db.getAll()
            SyncResult(scanned = raw.size, parsed = parsed.size, inserted = inserted)
        } catch (e: SecurityException) {
            SyncResult(0, 0, 0, "SMS permission is required to scan messages.")
        } catch (e: Exception) {
            SyncResult(0, 0, 0, e.message ?: "Could not read messages.")
        }
    }
}
