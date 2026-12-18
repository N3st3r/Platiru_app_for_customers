package com.example.platiappforcustomers.core.network

import com.example.platiappforcustomers.data.model.AccountBalanceResponse
import com.example.platiappforcustomers.data.model.CurrencyRatesResponse
import com.example.platiappforcustomers.data.model.SellerProductsRequest
import com.example.platiappforcustomers.data.model.SellerProductsResponse
import com.example.platiappforcustomers.data.model.SellerSellsRequest
import com.example.platiappforcustomers.data.model.SellerSellsResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Query

interface DigisellerApi {

    @Headers("Accept: application/json")
    @GET("token/perms")
    suspend fun getPermission(): List<String>

    @Headers("Accept: application/json", "Content-type: application/json")
    @POST("seller-sells/v2")
    suspend fun getSellerSells(@Body request: SellerSellsRequest): SellerSellsResponse

    @Headers("Accept: application/json", "Content-type: application/json")
    @POST("seller-goods")
    suspend fun getSellerProducts(@Body request: SellerProductsRequest): SellerProductsResponse

    @Headers("Accept: application/json")
    @GET("sellers/currency")
    suspend fun getCurrencyRate(@Query("base_currency") baseCurrency: String = "USD"): CurrencyRatesResponse

    @Headers("Accept: application/json")
    @GET("sellers/account/balance/info")
    suspend fun getAccountBalance(): AccountBalanceResponse

}