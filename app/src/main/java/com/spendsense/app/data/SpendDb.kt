package com.spendsense.app.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class SpendDb(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                amount REAL NOT NULL,
                type TEXT NOT NULL,
                merchant TEXT NOT NULL,
                category TEXT NOT NULL,
                timestamp INTEGER NOT NULL,
                account TEXT,
                bank TEXT,
                original_sms TEXT,
                sender TEXT,
                is_manual INTEGER NOT NULL DEFAULT 0,
                source_key TEXT NOT NULL UNIQUE,
                is_dismissed INTEGER NOT NULL DEFAULT 0,
                user_edited INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_transactions_timestamp ON $TABLE(timestamp DESC)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Version 1 — no migrations yet.
    }

    fun getAll(): List<Transaction> {
        val result = ArrayList<Transaction>()
        readableDatabase.query(
            TABLE,
            null,
            "is_dismissed = 0",
            null,
            null,
            null,
            "timestamp DESC"
        ).use { c ->
            while (c.moveToNext()) result.add(c.toTransaction())
        }
        return result
    }

    /** Inserts transactions, ignoring duplicates by source_key. Returns number of newly inserted rows. */
    fun insertAll(transactions: List<Transaction>): Int {
        if (transactions.isEmpty()) return 0
        val db = writableDatabase
        var inserted = 0
        db.beginTransaction()
        try {
            for (tx in transactions) {
                val values = ContentValues().apply {
                    put("amount", tx.amount)
                    put("type", tx.type.name)
                    put("merchant", tx.merchant)
                    put("category", tx.category.name)
                    put("timestamp", tx.timestamp)
                    put("account", tx.account)
                    put("bank", tx.bank)
                    put("original_sms", tx.originalSms)
                    put("sender", tx.sender)
                    put("is_manual", if (tx.isManual) 1 else 0)
                    put("source_key", tx.sourceKey)
                    put("is_dismissed", 0)
                    put("user_edited", if (tx.userEdited) 1 else 0)
                }
                val rowId = db.insertWithOnConflict(TABLE, null, values, SQLiteDatabase.CONFLICT_IGNORE)
                if (rowId != -1L) inserted++
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return inserted
    }

    fun insert(tx: Transaction): Long {
        val values = ContentValues().apply {
            put("amount", tx.amount)
            put("type", tx.type.name)
            put("merchant", tx.merchant)
            put("category", tx.category.name)
            put("timestamp", tx.timestamp)
            put("account", tx.account)
            put("bank", tx.bank)
            put("original_sms", tx.originalSms)
            put("sender", tx.sender)
            put("is_manual", if (tx.isManual) 1 else 0)
            put("source_key", tx.sourceKey)
            put("is_dismissed", 0)
            put("user_edited", if (tx.userEdited) 1 else 0)
        }
        return writableDatabase.insertWithOnConflict(TABLE, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun update(id: Long, merchant: String, amount: Double, type: TxType, category: Category) {
        val values = ContentValues().apply {
            put("merchant", merchant)
            put("amount", amount)
            put("type", type.name)
            put("category", category.name)
            put("user_edited", 1)
        }
        writableDatabase.update(TABLE, values, "id = ?", arrayOf(id.toString()))
    }

    /** Soft delete so re-scanning the inbox does not bring a removed transaction back. */
    fun dismiss(id: Long) {
        val values = ContentValues().apply { put("is_dismissed", 1) }
        writableDatabase.update(TABLE, values, "id = ?", arrayOf(id.toString()))
    }

    fun deleteAll() {
        writableDatabase.delete(TABLE, null, null)
    }

    fun deleteDemo() {
        writableDatabase.delete(TABLE, "source_key LIKE ?", arrayOf("demo:%"))
    }

    private fun Cursor.toTransaction(): Transaction = Transaction(
        id = getLong(getColumnIndexOrThrow("id")),
        amount = getDouble(getColumnIndexOrThrow("amount")),
        type = if (getString(getColumnIndexOrThrow("type")) == TxType.CREDIT.name) TxType.CREDIT else TxType.DEBIT,
        merchant = getString(getColumnIndexOrThrow("merchant")),
        category = Category.fromName(getString(getColumnIndexOrThrow("category"))),
        timestamp = getLong(getColumnIndexOrThrow("timestamp")),
        account = getStringOrNull("account"),
        bank = getStringOrNull("bank"),
        originalSms = getStringOrNull("original_sms"),
        sender = getStringOrNull("sender"),
        isManual = getInt(getColumnIndexOrThrow("is_manual")) == 1,
        sourceKey = getString(getColumnIndexOrThrow("source_key")),
        isDemo = getString(getColumnIndexOrThrow("source_key")).startsWith("demo:"),
        userEdited = getInt(getColumnIndexOrThrow("user_edited")) == 1
    )

    private fun Cursor.getStringOrNull(column: String): String? {
        val index = getColumnIndexOrThrow(column)
        return if (isNull(index)) null else getString(index)
    }

    companion object {
        private const val DB_NAME = "spendsense.db"
        private const val DB_VERSION = 1
        private const val TABLE = "transactions"
    }
}
