package com.example.platiappforcustomers.core.network

import com.example.platiappforcustomers.core.storage.CredentialsStorage
import com.example.platiappforcustomers.data.model.ApiLoginRequest
import com.example.platiappforcustomers.domain.model.SellerCredentials
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.security.MessageDigest
import javax.inject.Inject

class TokenManager @Inject constructor(private val authApi: DigisellerAuthApi, private val storage: CredentialsStorage) {

    private val mutex = Mutex()

    @Volatile
    private var cachedToken: String? = null

    private var tokenExpiredAtMillis: Long = 0L

    suspend fun verifyAndSave(credentials: SellerCredentials): String {
        val cleanCreds = credentials.copy(apiKey = credentials.apiKey.trim())
        val token = requestNewToken(cleanCreds)
        storage.saveCredentials(cleanCreds)
        cachedToken = token

        tokenExpiredAtMillis = System.currentTimeMillis() + 110 * 60 * 1000L

        return token
    }

    suspend fun getValidToken(): String = mutex.withLock {
        val now = System.currentTimeMillis()
        val current = cachedToken

        if (current != null && now < tokenExpiredAtMillis) {
            return@withLock current
        }

        val creds = storage.getCredentials() ?: throw IllegalStateException("Учётные данные продавца не найдены")

        val newToken = requestNewToken(creds)
        cachedToken = newToken
        tokenExpiredAtMillis = now + 110 * 60 * 1000L
        newToken
    }

    private suspend fun requestNewToken(credentials: SellerCredentials): String {
        val timestampSeconds = System.currentTimeMillis() / 1000L
        val rawSignature = "${credentials.apiKey.trim()}$timestampSeconds"
        val sign = sha256Hex(rawSignature)

        val response = authApi.login(
            ApiLoginRequest(
                sellerId = credentials.sellerId,
                timestamp = timestampSeconds,
                sign = sign
            )
        )

        if (response.retval != 0 || response.token.isNullOrBlank()) {
            throw IllegalStateException(response.desc ?: "Ошибка авторизации Digiseller (код ${response.retval})")
        }

        return response.token
    }

    fun invalidateToken() {
        cachedToken = null
        tokenExpiredAtMillis = 0L
    }


    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}