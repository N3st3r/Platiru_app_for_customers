package com.example.platiappforcustomers.domain.model

enum class PeriodFilter(val label: String, val days: Long) {
    TODAY("Сегодня", 1),
    WEEK("7 дней", 7),
    MONTH("30 дней", 30),
    QUARTER("90 дней", 90)
}

data class FinancialSummary(
    val totalOrderCount: Int = 0,
    val successfulOrdersCount: Int = 0,
    val refundedOrderCount: Int = 0,
    val netRevenueRub: Double = 0.0,
    val refundedAmountRub: Double = 0.0,
    val totalCogsRub: Double = 0.0,
    val otherExpensesRub: Double = 0.0,
    val netProfitRub: Double = 0.0,
    val taxAmountRub: Double = 0.0,
    val netProfitAfterTaxRub: Double = 0.0,
    val taxRatePercent: Double = 0.0,
    val taxRegimeLabel: String = TaxRegime.NONE.label,
    val marginPercent: Double = 0.0,
    val partnerSalesCount: Int = 0,
    val byMarketplace: Map<String, Double> = emptyMap(),
    val byPaymentMethod: Map<String, Double> = emptyMap()
)

