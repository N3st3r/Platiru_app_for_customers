package com.example.platiappforcustomers.domain.useCase

import com.example.platiappforcustomers.data.local.ExpenseEntity
import com.example.platiappforcustomers.data.local.SaleTransactionEntites
import com.example.platiappforcustomers.domain.model.AppSettings
import com.example.platiappforcustomers.domain.model.FinancialSummary
import com.example.platiappforcustomers.domain.model.ProductAbcItem
import com.example.platiappforcustomers.domain.model.AbcClass
import javax.inject.Inject

class CalculateFinancialSummaryUseCase @Inject constructor() {

    operator fun invoke(transactions: List<SaleTransactionEntites>, expenses: List<ExpenseEntity> = emptyList(), settings: AppSettings = AppSettings()): FinancialSummary {

        val successful = transactions.filter { !it.isRefunded }
        val refunded = transactions.filter { it.isRefunded }

        val netRevenue = successful.sumOf { it.creditedAmountRub }
        val refundedAmount = refunded.sumOf { it.creditedAmountRub }
        val totalCogs = successful.sumOf { it.costPriceSnapshotRub }
        val otherExpenses = expenses.sumOf { it.amountRub }

        val profitBeforeTax = netRevenue - totalCogs - otherExpenses

        val taxRate = settings.effectiveTaxRate
        val taxBase = if (settings.taxRegime.isProfitBased) {
            profitBeforeTax.coerceAtLeast(0.0)
        } else {
            netRevenue.coerceAtLeast(0.0)
        }

        val taxAmount = taxBase * (taxRate / 100.0)
        val netProfitAfterTax = profitBeforeTax - taxAmount

        val profitMargin = if (netRevenue > 0.0) {
            (netProfitAfterTax / netRevenue) * 100.0
        } else {
            0.0
        }


        val byMarketplace = successful.groupBy { it.marketplace.ifBlank { "Другое" } }.mapValues { (_, items) -> items.sumOf { it.creditedAmountRub } }

        val byPaymentMethod = successful.groupBy { it.paymentMethod.ifBlank { "Не указан" } }.mapValues { (_, items) -> items.sumOf { it.creditedAmountRub } }

        return FinancialSummary(
            totalOrderCount = transactions.size,
            successfulOrdersCount = successful.size,
            refundedOrderCount = refunded.size,
            netRevenueRub = netRevenue,
            refundedAmountRub = refundedAmount,
            totalCogsRub = totalCogs,
            otherExpensesRub = otherExpenses,
            netProfitRub = profitBeforeTax,
            taxAmountRub = taxAmount,
            netProfitAfterTaxRub = netProfitAfterTax,
            taxRatePercent = taxRate,
            taxRegimeLabel = settings.taxRegime.label,
            marginPercent = profitMargin,
            partnerSalesCount = successful.count { (it.partnerId ?: 0L) > 0L },
            byMarketplace = byMarketplace,
            byPaymentMethod = byPaymentMethod
        )
    }

    fun calculateAbcAnalytics(transactions: List<SaleTransactionEntites>): List<ProductAbcItem> {
        val successful = transactions.filter { !it.isRefunded }
        if (successful.isEmpty()) return emptyList()

        data class RawStats(
            val productId: Long,
            val productName: String,
            val soldCount: Int,
            val revenueRub: Double,
            val cogsRub: Double,
            val netProfitRub: Double,
            val marginPercent: Double
        )

        val stats = successful.groupBy { it.productId }.map { (productId, items) ->
            val revenue = items.sumOf { it.creditedAmountRub }
            val cogs = items.sumOf { it.costPriceSnapshotRub }
            val profit = revenue - cogs
            val margin = if (revenue > 0.0) (profit / revenue) * 100.0 else 0.0
            RawStats(productId = productId,
                productName = items.first().productName,
                soldCount = items.size,
                revenueRub = revenue,
                cogsRub = cogs,
                netProfitRub = profit,
                marginPercent = margin
                )
        }.sortedByDescending { it.netProfitRub }

        val totalPositiveProfit = stats.filter { it.netProfitRub > 0.0 }.sumOf { it.netProfitRub }
        var cumulativeShare = 0.0

        return stats.map { items ->
            val share = if (totalPositiveProfit > 0.0 && items.netProfitRub > 0.0) {
                (items.netProfitRub / totalPositiveProfit) * 100.0
            } else {
                0.0
            }

            val abcClass = when {
                items.netProfitRub <= 0.0 || totalPositiveProfit <= 0.0 -> AbcClass.C
                cumulativeShare < 80.0 -> AbcClass.A
                cumulativeShare < 95.0 -> AbcClass.B
                else -> AbcClass.C
            }
            cumulativeShare += share

            ProductAbcItem(
                productId = items.productId,
                productName = items.productName,
                soldCount = items.soldCount,
                revenueRub = items.revenueRub,
                cogsRub = items.cogsRub,
                netProfitRub = items.netProfitRub,
                marginPercent = items.marginPercent,
                profitSharePercent = share,
                abcClass = abcClass
            )
        }

    }

}