package com.example.platiappforcustomers.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.crypto.tink.shaded.protobuf.Timestamp

@Entity("products")
data class ProductEntites(
    @PrimaryKey val productId: Long,
    val name: String,
    val basePrice: Double,
    val baseCurrency: String,
    val costPrice: Double = 0.0,
    val costCurrency: String = "Rub",
    val isActive: Boolean = true
)

@Entity("transactions")
data class SaleTransactionEntites(
    @PrimaryKey val invoiceId: Long,
    val productId: Long,
    val productName: String,
    val saleTimestamp: Long,
    val saleDateFormatted: String,
    val paymentMethod: String,
    val marketplace: String,
    val paidAmount: Double,
    val creditedAmount: Double,
    val currency: String,
    val creditedAmountRub: Double,
    val partnerId: Long?,
    val partnerFee: Double,
    val promoCode: String?,
    val isRefunded: Boolean,
    val costPriceSnapshotRub: Double
)

@Entity(tableName = "CurrencyRate", primaryKeys = ["baseCurrency", "targetCurrency"])
data class CurrencyRateEntites(
    val baseCurrency: String,
    val targetCurrency: String,
    val rate: Double,
    val updateAt: Long
)

@Entity("expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val amountRub: Double,
    val expenseTimestamp: Long,
    val dateFormatted: String
)