package com.example.platiappforcustomers.domain.model

enum class TaxRegime(
    val label: String,
    val ratePercent: Double,
    val isProfitBased: Boolean
) {
    NONE("Без налога", 0.0, false),
    NPD_4("НПД 4% (физлица)", 4.0, false),
    NPD_6("НПД 6% (юрлица)", 6.0, false),
    USN_6("УСН 6% (доходы)", 6.0, false),
    USN_15("УСН 15% (доходы − расходы)", 15.0, true),
    CUSTOM("Своя ставка (%)", 0.0, false)
}

enum class AppThemeMode(val label: String) {
    SYSTEM("Системная"),
    LIGHT("Светлая"),
    DARK("Тёмная")
}

enum class SyncInterval(val label: String, val minutes: Long) {
    MIN_15("15 мин", 15L),
    MIN_30("30 мин", 30L),
    HOUR_1("1 час", 60L),
    OFF("Выкл", 0L)
}

data class AppSettings(
    val taxRegime: TaxRegime = TaxRegime.NONE,
    val customTaxRate: Double = 0.0,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val syncInterval: SyncInterval = SyncInterval.MIN_30
) {
    val effectiveTaxRate: Double
        get() = if (taxRegime == TaxRegime.CUSTOM) {
            customTaxRate.coerceIn(0.0, 100.0)
        } else {
            taxRegime.ratePercent
        }
}

enum class OperationFilter(val label: String) {
    ALL("Все"),
    SUCCESS("Успешные"),
    REFUNDED("Возвраты")
}

enum class AbcClass(val label: String) {
    A("A"),
    B("B"),
    C("C")
}

data class ProductAbcItem(
    val productId: Long,
    val productName: String,
    val soldCount: Int,
    val revenueRub: Double,
    val cogsRub: Double,
    val netProfitRub: Double,
    val marginPercent: Double,
    val profitSharePercent: Double,
    val abcClass: AbcClass
)