package com.example.platiappforcustomers.domain.repository

import com.example.platiappforcustomers.core.network.DigisellerApi
import com.example.platiappforcustomers.core.network.TokenManager
import com.example.platiappforcustomers.core.storage.CredentialsStorage
import com.example.platiappforcustomers.domain.model.SellerCredentials
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(private val tokenManager: TokenManager, private val digisellerApi: DigisellerApi, private val storage: CredentialsStorage): AuthRepository {

    override suspend fun loginAndCheckPermission(credentials: SellerCredentials): Result<List<String>> = runCatching {
        tokenManager.verifyAndSave(credentials)
        runCatching { digisellerApi.getPermission() }.getOrDefault(emptyList())
    }.onFailure {
        storage.clear()
        tokenManager.invalidateToken()
    }

    override suspend fun hasSavedCredentials(): Boolean = storage.getCredentials() != null

    override suspend fun logout() {
        storage.clear()
        tokenManager.invalidateToken()
    }


}