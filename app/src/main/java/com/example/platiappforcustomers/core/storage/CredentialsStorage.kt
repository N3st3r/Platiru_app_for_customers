package com.example.platiappforcustomers.core.storage

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.platiappforcustomers.domain.model.SellerCredentials
import com.google.crypto.tink.Aead
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.aead.AeadKeyTemplates.AES256_GCM
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import com.google.crypto.tink.internal.RegistryConfiguration
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.secureDataStore by preferencesDataStore(name = "digiseller_secure_prefs")

@Singleton
class CredentialsStorage @Inject constructor(@ApplicationContext private val context: Context) {

    private val aead: Aead by lazy {
        AeadConfig.register()
        val keysetHandle = AndroidKeysetManager.Builder()
            .withSharedPref(context, "digiseller_master_keyset", "digiseller_key_prefs")
            .withKeyTemplate(AES256_GCM)
            .withMasterKeyUri("android-keystore://_digiseller_master-key_")
            .build()
            .keysetHandle

        keysetHandle.getPrimitive(RegistryConfiguration.get(), Aead::class.java)
    }

    val credentialFlow: Flow<SellerCredentials?> = context.secureDataStore.data.map { preferences ->
        val sellerId = preferences[KEY_SELLER_ID] ?: -1L
        val encryptedApiKey = preferences[KEY_API_KEY]
        val apiKey = encryptedApiKey?.let {
            decrypt(it)
        }

        if (sellerId > 0 && !apiKey.isNullOrBlank()) {
            SellerCredentials(sellerId, apiKey)
        } else {
            null
        }
    }

    suspend fun saveCredentials(credentials: SellerCredentials) {
        val encryptedApiKey = encrypt(credentials.apiKey)
        context.secureDataStore.edit { preferences ->
            preferences[KEY_SELLER_ID] = credentials.sellerId
            preferences[KEY_API_KEY] = encryptedApiKey
        }
    }

    suspend fun getCredentials(): SellerCredentials? {
        return credentialFlow.first()
    }

    suspend fun clear() {
        context.secureDataStore.edit { it.clear() }
    }

    private fun encrypt(plainText: String): String {
        val encryptedBytes = aead.encrypt(plainText.toByteArray(Charsets.UTF_8), null)
        return Base64.encodeToString(encryptedBytes, Base64.NO_WRAP)
    }

    private fun decrypt(cipherText: String): String? {
        return runCatching {
            val encryptedBytes = Base64.decode(cipherText, Base64.NO_WRAP)
            val decryptedBytes = aead.decrypt(encryptedBytes, null)
            String(decryptedBytes, Charsets.UTF_8)
        }.getOrNull()
    }


    companion object {
        private val KEY_SELLER_ID = longPreferencesKey("seller_id")
        private val KEY_API_KEY = stringPreferencesKey("api_key")
    }

}