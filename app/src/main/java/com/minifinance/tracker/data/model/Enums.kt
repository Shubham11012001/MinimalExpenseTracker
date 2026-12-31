package com.minifinance.tracker.data.model

import androidx.annotation.DrawableRes
import com.minifinance.tracker.R

enum class PaymentMode(val label: String, val shortLabel: String) {
    UPI("UPI", "UPI"),
    CASH("Cash", "Cash"),
    CREDIT_CARD("Credit Card", "Credit Card"),
    DEBIT_CARD("Debit Card", "Debit Card"),
    BANK_TRANSFER("Bank Transfer", "Bank Transfer");

    companion object {
        fun fromStored(value: String): PaymentMode =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: UPI
    }
}

enum class LoanType(val label: String) {
    LENT("Lent"),
    BORROWED("Borrowed");

    companion object {
        fun fromStored(value: String): LoanType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: LENT
    }
}

enum class ExpenseCategory(val label: String) {
    FOOD("Food"),
    TRAVEL("Travel"),
    BILLS("Bills"),
    SHOPPING("Shopping"),
    HEALTH("Health"),
    EMI("EMI"),
    SAVINGS("Savings"),
    OTHER("Other");

    companion object {
        val allLabels: List<String> = entries.map { it.label }

        @DrawableRes
        fun iconResForLabel(label: String): Int? = when {
            label.equals(EMI.label, ignoreCase = true) -> R.drawable.ic_category_emi
            label.equals(SAVINGS.label, ignoreCase = true) -> R.drawable.ic_category_savings
            else -> null
        }
    }
}

enum class QuickAddTab(val label: String) {
    EXPENSE("Expense"),
    LENT("Lent"),
    BORROWED("Borrowed");

    companion object {
        fun fromName(name: String?): QuickAddTab =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: EXPENSE
    }
}
