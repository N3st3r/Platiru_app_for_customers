package com.example.platiappforcustomers.di

import com.example.platiappforcustomers.domain.repository.AuthRepository
import com.example.platiappforcustomers.domain.repository.AuthRepositoryImpl
import com.example.platiappforcustomers.domain.repository.SyncRepository
import com.example.platiappforcustomers.domain.repository.SyncRepositoryImplem
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindSyncRepository(impl: SyncRepositoryImplem): SyncRepository
}