package com.minifinance.tracker.data.local

import androidx.room.TypeConverter
import com.minifinance.tracker.data.model.LoanType
import com.minifinance.tracker.data.model.PaymentMode

class Converters {
    @TypeConverter
    fun fromPaymentMode(mode: PaymentMode): String = mode.name

    @TypeConverter
    fun toPaymentMode(value: String): PaymentMode = PaymentMode.fromStored(value)

    @TypeConverter
    fun fromLoanType(type: LoanType): String = type.name

    @TypeConverter
    fun toLoanType(value: String): LoanType = LoanType.fromStored(value)
}
