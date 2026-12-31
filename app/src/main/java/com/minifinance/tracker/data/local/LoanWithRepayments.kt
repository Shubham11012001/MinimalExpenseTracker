package com.minifinance.tracker.data.local

import androidx.room.Embedded
import androidx.room.Relation

data class LoanWithRepayments(
    @Embedded val loan: LoanEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "loanId"
    )
    val repayments: List<RepaymentEntity>
)
