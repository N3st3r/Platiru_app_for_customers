package com.example.platiappforcustomers.core.network

import com.example.platiappforcustomers.data.model.ApiLoginRequest
import com.example.platiappforcustomers.data.model.ApiLoginResponse
import retrofit2.http.Body
import retrofit2.http.Headers
import retrofit2.http.POST

interface DigisellerAuthApi {
    @Headers("Accept: application/json", "Content-Type: application/json")
    @POST("apilogin")
    suspend fun login(@Body request: ApiLoginRequest): ApiLoginResponse
}