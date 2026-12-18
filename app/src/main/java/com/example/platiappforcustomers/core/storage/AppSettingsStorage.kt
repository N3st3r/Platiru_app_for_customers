package com.example.platiappforcustomers.core.storage

import android.content.Context
import com.example.platiappforcustomers.domain.model.AppSettings
import com.example.platiappforcustomers.domain.model.SyncInterval
import com.example.platiappforcustomers.domain.model.TaxRegime
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import com.example.platiappforcustomers.domain.model.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore by preferencesDataStore(name = "plati_app_settings")

@Singleton
class AppSettingsStorage @Inject constructor(@ApplicationContext private val context: Context) {
    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->

        val taxRegime = prefs[KEY_TAX_REGIME]?.let { runCatching { TaxRegime.valueOf(it) }.getOrNull() } ?: TaxRegime.NONE

        val customRate = prefs[KEY_CUSTOM_TAX_RATE] ?: 0.0

        val themeMode = prefs[KEY_THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull()} ?: AppThemeMode.SYSTEM

        val syncInterval = prefs[KEY_SYNC_INTERVAL]?.let { runCatching { SyncInterval.valueOf(it) }.getOrNull() } ?: SyncInterval.MIN_30

        AppSettings(
            taxRegime = taxRegime,
            customTaxRate = customRate,
            themeMode = themeMode,
            syncInterval = syncInterval
        )
    }

    suspend fun updateTax(regime: TaxRegime, customRate: Double = 0.0) {
        context.settingsDataStore.edit { preferences ->
            preferences[KEY_TAX_REGIME] = regime.name
            preferences[KEY_CUSTOM_TAX_RATE] = customRate.coerceIn(0.0, 100.0)
        }
    }

    suspend fun updateTheme(mode: AppThemeMode) {
        context.settingsDataStore.edit { preferences ->
            preferences[KEY_THEME_MODE] = mode.name
        }
    }

    suspend fun updateSyncInterval(interval: SyncInterval) {
        context.settingsDataStore.edit { preferences ->
            preferences[KEY_SYNC_INTERVAL] = interval.name
        }
    }


    companion object {
        private val KEY_TAX_REGIME = stringPreferencesKey("tax_regime")
        private val KEY_CUSTOM_TAX_RATE = doublePreferencesKey("custom_tax_rate")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_SYNC_INTERVAL = stringPreferencesKey("sync_interval")
    }

}
