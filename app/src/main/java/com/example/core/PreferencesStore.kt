package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.reelNovaPrefs: DataStore<Preferences> by preferencesDataStore(name = "reelnova_prefs")

class PreferencesStore(private val context: Context) {
    private val keyLanguage = stringPreferencesKey("language_code")
    private val keyExportQuality = stringPreferencesKey("export_quality")

    val languageFlow: Flow<AppLanguage> = context.reelNovaPrefs.data.map { prefs ->
        AppLanguage.fromCode(prefs[keyLanguage])
    }

    val exportQualityFlow: Flow<String> = context.reelNovaPrefs.data.map { prefs ->
        val value = prefs[keyExportQuality]
        if (value == "1080p" || value == "4K") value else "4K"
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.reelNovaPrefs.edit { prefs ->
            prefs[keyLanguage] = language.code
        }
    }

    suspend fun setExportQuality(quality: String) {
        val normalized = if (quality == "1080p") "1080p" else "4K"
        context.reelNovaPrefs.edit { prefs ->
            prefs[keyExportQuality] = normalized
        }
    }
}
