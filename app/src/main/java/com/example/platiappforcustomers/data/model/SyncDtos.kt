package com.example.platiappforcustomers.data.model


import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@Serializable
data class SellerSellsRequest(
    @SerialName("product_ids") val productIds: List<Long> = emptyList(),
    @SerialName("date_start") val dateStart: String,
    @SerialName("date_finish") val dateFinish: String,
    @SerialName("page") val page: Int = 1,
    @SerialName("rows") val rows: Int = 100
)

@Serializable
data class SellerSellsResponse(
    @SerialName("retval") val retVal: Int = 0,
    @SerialName("retdesc") val retdesc: String? = null,
    @SerialName("total_rows") val totalRows: Int = 0,
    @SerialName("pages") val totalPages: Int = 0,
    @SerialName("rows") val rows: List<SaleItemDto> = emptyList()
)

@Serializable
data class SaleItemDto(
    @SerialName("invoice_id") val invoiceId: Long,
    @SerialName("product_id") val productId: Long = 0L,
    @SerialName("product_name") val productName: String = "",
    @SerialName("date_put") val datePut: String? = null,
    @SerialName("date_pay") val datePay: String = "",
    @SerialName("email") val email: String? = null,
    @SerialName("amount_in") val amountIn: Double = 0.0,
    @SerialName("amount_out") val amountOut: Double = 0.0,
    @JsonNames("currency_type", "currency", "amount_currency")
    val currencyType: String = "WMT",
    @SerialName("method_pay") val methodPay: String = "",
    @SerialName("owner") val owner: String = "Plati",
    @SerialName("agent_id") val agentId: Long? = null,
    @SerialName("agent_fee") val agentFee: Double = 0.0,
    @SerialName("promo_code") val promoCode: String? = null,
    @SerialName("returned") val returned: Int = 0
)

@Serializable
data class SellerProductsRequest(
    @SerialName("id_seller") val sellerId: Long,
    @SerialName("page") val page: Int = 1,
    @SerialName("rows") val rows: Int = 200,
    @SerialName("currency") val currency: String = "RUR"
)
@Serializable
data class SellerProductsResponse(
    @SerialName("retval") val retval: Int,
    @SerialName("desc") val desc: String? = null,
    @SerialName("rows") val rows: List<ProductDto> = emptyList()
)

@Serializable
data class ProductDto(
    @SerialName("id_goods") val idGoods: Long,
    @SerialName("name_goods") val nameGoods: String,
    @SerialName("price_usd") val priceUsd: Double = 0.0,
    @SerialName("price_rub") val priceRub: Double = 0.0,
    @SerialName("price_rur") val priceRur: Double = 0.0,
    @SerialName("price_eur") val priceEur: Double = 0.0,
    @SerialName("base_currency") val baseCurrency: String = "RUB",
    @SerialName("in_stock") val inStock: Int = 1
)

@Serializable
data class CurrencyRatesResponse(
    @SerialName("retval") val retval: Int = 0,
    @SerialName("retdesc") val retdesc: String? = null,
    @SerialName("content") val content: List<CurrencyBaseGroupDto> = emptyList()
)

@Serializable
data class CurrencyBaseGroupDto(
    @SerialName("base_currency") val baseCurrency: String = "USD",
    @SerialName("currencies") val currencies: List<CurrencyRateItemDto> = emptyList()
)

@Serializable
data class CurrencyRateItemDto(
    @SerialName("currency") val currency: String = "",
    @SerialName("rate") val rate: Double? = null,
    @SerialName("official_rate") val officialRate: Double? = null
)

@Serializable
data class AccountBalanceResponse(
    @SerialName("retval") val retval: Int,
    @SerialName("retdesc") val retdesc: String? = null,
    @SerialName("content") val content: AccountBalanceContentDto? = null
) {
    val wmz: Double get() = content?.amountZFree ?: 0.0
    val wmzLock: Double get() = content?.amountZLock ?: 0.0
    val wmt: Double get() = content?.amountTFree ?: 0.0
    val wmtLock: Double get() = content?.amountTLock ?: 0.0
    val wme: Double get() = content?.amountEFree ?: 0.0
    val wmeLock: Double get() = content?.amountELock ?: 0.0
    val wmx: Double get() = content?.amountXFree ?: 0.0
    val wmxLock: Double get() = content?.amountXLock ?: 0.0

    val wml: Double get() = content?.amountLFree ?: 0.0
    val wmlLock: Double get() = content?.amountLLock ?: 0.0
}

@Serializable
data class AccountBalanceContentDto(
    @SerialName("amount_z_free") val amountZFree: Double = 0.0,
    @SerialName("amount_z_lock") val amountZLock: Double = 0.0,
    @SerialName("amount_t_free") val amountTFree: Double = 0.0,
    @SerialName("amount_t_lock") val amountTLock: Double = 0.0,
    @SerialName("amount_e_free") val amountEFree: Double = 0.0,
    @SerialName("amount_e_lock") val amountELock: Double = 0.0,
    @SerialName("amount_x_free") val amountXFree: Double = 0.0,
    @SerialName("amount_x_lock") val amountXLock: Double = 0.0,
    @SerialName("amount_l_free") val amountLFree: Double = 0.0,
    @SerialName("amount_l_lock") val amountLLock: Double = 0.0
)


