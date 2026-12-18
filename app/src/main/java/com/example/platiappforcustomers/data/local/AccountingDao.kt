package com.example.platiappforcustomers.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountingDao {

    @Upsert
    suspend fun upsertTransactions(items: List<SaleTransactionEntites>)

    @Query("SELECT MAX(saleTimestamp) From transactions")
    suspend fun getLastSaleTimestamp(): Long?

    @Query("SELECT * FROM transactions WHERE saleTimestamp BETWEEN :from AND :to ORDER BY saleTimestamp DESC")
    fun observeTransactions(from: Long, to: Long): Flow<List<SaleTransactionEntites>>

    @Query("SELECT * FROM  products")
    suspend fun getAllProductsOnce(): List<ProductEntites>

    @Query("SELECT * FROM products ORDER BY name ASC")
    fun observeProducts(): Flow<List<ProductEntites>>

    @Upsert
    suspend fun upsertProducts(products: List<ProductEntites>)

    @Query("UPDATE products SET costPrice = :costPrice, costCurrency = :costCurrency WHERE productId = :productId")
    suspend fun updateProductCost(productId: Long, costPrice: Double, costCurrency: String)

    @Upsert
    suspend fun upsertRates(rates: List<CurrencyRateEntites>)

    @Query("SELECT * FROM CurrencyRate")
    suspend fun getAllRatesOnce(): List<CurrencyRateEntites>

    @Query("UPDATE transactions SET costPriceSnapshotRub = :costRub WHERE productId = :productId")
    suspend fun UpdateTransactionsCostForProduct(productId: Long, costRub: Double)

    @Query("SELECT * FROM transactions")
    fun observeAllTransactions(): Flow<List<SaleTransactionEntites>>

    @Query("SELECT * FROM expenses WHERE expenseTimestamp BETWEEN :from AND :to ORDER by expenseTimestamp DESC")
    fun observeExpenses(from: Long, to: Long): Flow<List<ExpenseEntity>>

    @Insert
    suspend fun insertExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :expenseId")
    suspend fun deleteExpense(expenseId: Long)

}