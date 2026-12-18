package com.example.platiappforcustomers.domain.repository

interface SyncRepository {
    suspend fun syncAll(fullResync: Boolean = false): Result<Int>
}