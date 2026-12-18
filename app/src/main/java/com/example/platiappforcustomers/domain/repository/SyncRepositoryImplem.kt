package com.example.platiappforcustomers.domain.repository

import com.example.platiappforcustomers.core.network.DigisellerApi
import com.example.platiappforcustomers.core.storage.CredentialsStorage
import com.example.platiappforcustomers.data.local.AccountingDao
import com.example.platiappforcustomers.data.local.CurrencyRateEntites
import com.example.platiappforcustomers.data.local.ProductEntites
import com.example.platiappforcustomers.data.local.SaleTransactionEntites
import com.example.platiappforcustomers.data.model.SellerProductsRequest
import com.example.platiappforcustomers.data.model.SellerSellsRequest
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

class SyncRepositoryImplem @Inject constructor(private val api: DigisellerApi, private val dao: AccountingDao, private val credentialsStorage: CredentialsStorage): SyncRepository {

    private val nskZone = ZoneId.of("Asia/Novosibirsk")
    private val apiDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    private val altDateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss")


    override suspend fun syncAll(fullResync: Boolean): Result<Int> = runCatching {
        var credentials = credentialsStorage.getCredentials()
            ?: throw IllegalStateException("Продавец не авторизован")

        val ratesMap = syncCurrencyRates()

        runCatching {
            val existingProducts = dao.getAllProductsOnce().associateBy { it.productId }
            val productsResponse = api.getSellerProducts(request = SellerProductsRequest(sellerId = credentials.sellerId))
            if (productsResponse.retval == 0 && productsResponse.rows.isNotEmpty()) {
                val mergedProducts = productsResponse.rows.map { dto ->
                    val saved = existingProducts[dto.idGoods]
                    val price = dto.priceRub.takeIf { it > 0 } ?: dto.priceRur.takeIf { it > 0 } ?: dto.priceUsd
                    ProductEntites(
                        productId = dto.idGoods,
                        name = dto.nameGoods,
                        basePrice = price,
                        baseCurrency = dto.baseCurrency,
                        costPrice = saved?.costPrice ?: 0.0,
                        costCurrency = saved?.costCurrency ?: "RUB",
                        isActive = dto.inStock > 0
                    )
                }
                dao.upsertProducts(mergedProducts)
            }
        }

        val productsWithCosts = dao.getAllProductsOnce().associateBy { it.productId }

        val nowNovosibirsk = LocalDateTime.now(nskZone)
        val lastTimestamp = if (fullResync) null else dao.getLastSaleTimestamp()
        val startDateTime = if (lastTimestamp != null) {
            Instant.ofEpochMilli(lastTimestamp).atZone(nskZone).toLocalDateTime().minusDays(1)
        } else {
            nowNovosibirsk.minusMonths(6)
        }

        val dateStartStr = startDateTime.format(apiDateFormatter)
        val dateFinishStr = nowNovosibirsk.plusMonths(5).format(apiDateFormatter)

        var currentPage = 1
        var totalPages = 1
        var syncedCount = 0

        while (currentPage <= totalPages) {
            val response = api.getSellerSells(
                SellerSellsRequest(
                    dateStart = dateStartStr,
                    dateFinish = dateFinishStr,
                    page = currentPage,
                    rows = 100
                )
            )

            if (response.retVal != 0) {
                throw IllegalStateException(response.retdesc ?: "Ошибка загрузки продаж")
            }

            totalPages = maxOf(1, response.totalPages)

            val entites = response.rows.map { sale ->
                val timestampMillis = parseDateToMillis(sale.datePay)
                val creditedRub = convertToRub(sale.amountOut, sale.currencyType, ratesMap)
                val product = productsWithCosts[sale.productId]
                val costRub = if (product != null) {
                    convertToRub(product.costPrice, product.costCurrency, ratesMap)
                } else {
                    0.0
                }

                SaleTransactionEntites(
                    invoiceId = sale.invoiceId,
                    productId = sale.productId,
                    productName = sale.productName,
                    saleTimestamp = timestampMillis,
                    saleDateFormatted = sale.datePay,
                    paymentMethod = sale.methodPay,
                    marketplace = sale.owner,
                    paidAmount = sale.amountIn,
                    creditedAmount = sale.amountOut,
                    currency = sale.currencyType,
                    creditedAmountRub = creditedRub,
                    partnerId = sale.agentId,
                    partnerFee = sale.agentFee,
                    promoCode = sale.promoCode,
                    isRefunded = sale.returned == 1,
                    costPriceSnapshotRub = costRub
                )
            }

            dao.upsertTransactions(entites)
            syncedCount += entites.size
            currentPage++
        }

        syncedCount
    }

    private suspend fun syncCurrencyRates(): Map<String, Double> {

        runCatching {
            val response = api.getCurrencyRate(baseCurrency = "USD")
            val now = System.currentTimeMillis()
            if (response.retval == 0 && response.content.isNotEmpty()) {
                val entites = response.content.flatMap { group ->
                    group.currencies.mapNotNull { item ->
                        val actualRate = item.rate?.takeIf { it > 0.0 }  ?: item.officialRate?.takeIf { it > 0.0 } ?: return@mapNotNull null

                        CurrencyRateEntites(
                            baseCurrency = group.baseCurrency.uppercase(),
                            targetCurrency = item.currency.uppercase(),
                            rate = actualRate,
                            updateAt = now
                        )
                    }
                }
                if (entites.isNotEmpty()) dao.upsertRates(entites)
            }
        }

        val allRates = dao.getAllRatesOnce()
        val usdToRub = allRates.firstOrNull { it.baseCurrency == "USD" && it.targetCurrency == "RUB" }?.rate ?: 83.0
        val eurToRub = allRates.firstOrNull { it.baseCurrency == "EUR" && it.targetCurrency == "RUB" }?.rate ?: 90.0

        return mapOf(
            "RUB" to 1.0,
            "RUR" to 1.0,
            "USD" to usdToRub,
            "WMZ" to usdToRub,
            "WMT" to usdToRub,
            "EUR" to eurToRub,
            "WME" to eurToRub
        )
    }

    private fun convertToRub(amount: Double, currency: String, ratesToRub: Map<String, Double>): Double {
        val rate = ratesToRub[currency.uppercase()] ?: 1.0
        return amount * rate
    }

    private fun parseDateToMillis(dateStr: String): Long {
        val clean = dateStr.trim()

        return runCatching {
            LocalDateTime.parse(clean, apiDateFormatter).atZone(nskZone).toInstant().toEpochMilli() }.recoverCatching { LocalDateTime.parse(clean, altDateFormatter).atZone(nskZone).toInstant().toEpochMilli() }.getOrElse { System.currentTimeMillis() }
        }
    }

