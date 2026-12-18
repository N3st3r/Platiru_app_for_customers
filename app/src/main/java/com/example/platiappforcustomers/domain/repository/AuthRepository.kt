package com.example.platiappforcustomers.domain.repository

import com.example.platiappforcustomers.domain.model.SellerCredentials

interface AuthRepository {

    suspend fun loginAndCheckPermission(credentials: SellerCredentials): Result<List<String>>
    suspend fun hasSavedCredentials(): Boolean
    suspend fun logout()

}