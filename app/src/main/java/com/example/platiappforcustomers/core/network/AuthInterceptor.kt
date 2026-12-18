package com.example.platiappforcustomers.core.network

import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class AuthInterceptor @Inject constructor(private val tokenManager: TokenManager): Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val token = runBlocking { tokenManager.getValidToken() }

        val requestWithToken = originalRequest.newBuilder().url(originalRequest.url.newBuilder().addQueryParameter("token", token).build()).build()

        val response = chain.proceed(requestWithToken)

        if (response.code == 401 || response.code == 402) {
                response.close()
                tokenManager.invalidateToken()
                val refreshedToken = runBlocking { tokenManager.getValidToken() }
                val retryRequest = originalRequest.newBuilder().url(originalRequest.url.newBuilder()
                    .addQueryParameter("token", refreshedToken).build()).build()
                return chain.proceed(retryRequest)
        }

        return response
    }
}