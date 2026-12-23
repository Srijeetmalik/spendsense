package com.spendsense.app.data

enum class TxType { DEBIT, CREDIT }

enum class Category(val label: String) {
    FOOD("Food & Dining"),
    GROCERIES("Groceries"),
    SHOPPING("Shopping"),
    TRANSPORT("Transport"),
    BILLS("Bills & Utilities"),
    ENTERTAINMENT("Entertainment"),
    HEALTH("Health"),
    TRAVEL("Travel"),
    EDUCATION("Education"),
    INVESTMENTS("Investments"),
    CASH("Cash & ATM"),
    TRANSFERS("Transfers"),
    INCOME("Income & Refunds"),
    OTHER("Other");

    companion object {
        fun fromName(name: String?): Category = entries.firstOrNull { it.name == name } ?: OTHER

        fun forType(type: TxType): List<Category> =
            if (type == TxType.CREDIT) listOf(INCOME, TRANSFERS, OTHER)
            else entries.filter { it != INCOME }
    }
}

data class Transaction(
    val id: Long = 0L,
    val amount: Double,
    val type: TxType,
    val merchant: String,
    val category: Category,
    val timestamp: Long,
    val account: String? = null,
    val bank: String? = null,
    val originalSms: String? = null,
    val sender: String? = null,
    val isManual: Boolean = false,
    val isDemo: Boolean = false,
    val sourceKey: String = "",
    val userEdited: Boolean = false
) {
    val isDebit: Boolean get() = type == TxType.DEBIT
    val isCredit: Boolean get() = type == TxType.CREDIT
}

data class SyncResult(
    val scanned: Int,
    val parsed: Int,
    val inserted: Int,
    val error: String? = null
)
