package com.example.platiappforcustomers.di

import com.example.platiappforcustomers.core.network.AuthInterceptor
import com.example.platiappforcustomers.core.network.DigisellerApi
import com.example.platiappforcustomers.core.network.DigisellerAuthApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val BASE_URL = "https://api.digiseller.com/api/"

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
        encodeDefaults = true
    }

    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    @Provides
    @Singleton
    @Named("AuthOkHttp")
    fun provideAuthOkHttpClient(logging: HttpLoggingInterceptor): OkHttpClient = OkHttpClient.Builder().addInterceptor(logging).connectTimeout(20, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build()

    @Provides
    @Singleton
    @Named("AuthorizedOkHttp")
    fun provideAuthorizedOkHttpClient(authInterceptor: AuthInterceptor, logged: HttpLoggingInterceptor): OkHttpClient = OkHttpClient.Builder().addInterceptor(authInterceptor).addInterceptor(logged).connectTimeout(20, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build()

    @Provides
    @Singleton
    fun provideDigisellerApi(@Named("AuthorizedOkHttp") client: OkHttpClient, json: Json):  DigisellerApi = //
        Retrofit.Builder().baseUrl(BASE_URL).client(client).addConverterFactory(json.asConverterFactory("application/json".toMediaType())).build().create(DigisellerApi::class.java)

    @Provides
    @Singleton
    fun provideDigisellerAuthApi(@Named("AuthOkHttp") client: OkHttpClient, json: Json): DigisellerAuthApi = // BaseOkhttp
        Retrofit.Builder().baseUrl(BASE_URL).client(client).addConverterFactory(json.asConverterFactory("application/json".toMediaType())).build().create(DigisellerAuthApi::class.java)

}