package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.uniHorizonDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "unihorizon_prefs"
)

data class LocalPrefsState(
    val language: AppLanguage = AppLanguage.EN,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val githubUrl: String = FallbackUniversities.DEFAULT_GITHUB_URL,
    val cachedUniversitiesJson: String? = null,
    val cachedUpdatedAt: String? = null
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("selected_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val GITHUB_URL = stringPreferencesKey("github_json_url")
        val CACHED_JSON = stringPreferencesKey("cached_universities_json")
        val CACHED_UPDATED_AT = stringPreferencesKey("cached_universities_updated_at")
    }

    val prefsFlow: Flow<LocalPrefsState> = context.applicationContext.uniHorizonDataStore.data.map { prefs ->
        LocalPrefsState(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            themeMode = ThemeMode.fromCode(prefs[Keys.THEME_MODE]),
            githubUrl = prefs[Keys.GITHUB_URL].takeIf { !it.isNullOrBlank() }
                ?: FallbackUniversities.DEFAULT_GITHUB_URL,
            cachedUniversitiesJson = prefs[Keys.CACHED_JSON],
            cachedUpdatedAt = prefs[Keys.CACHED_UPDATED_AT]
        )
    }

    suspend fun getSnapshot(): LocalPrefsState = prefsFlow.first()

    suspend fun setLanguage(language: AppLanguage) {
        context.applicationContext.uniHorizonDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        context.applicationContext.uniHorizonDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.code
        }
    }

    suspend fun setGithubUrl(url: String) {
        context.applicationContext.uniHorizonDataStore.edit { prefs ->
            prefs[Keys.GITHUB_URL] = url.trim().ifBlank { FallbackUniversities.DEFAULT_GITHUB_URL }
        }
    }

    suspend fun saveCachedCatalog(rawJson: String, updatedAtIso: String) {
        context.applicationContext.uniHorizonDataStore.edit { prefs ->
            prefs[Keys.CACHED_JSON] = rawJson
            prefs[Keys.CACHED_UPDATED_AT] = updatedAtIso
        }
    }

    // Safe Clear Cache: clears ONLY cached GitHub catalog payload & timestamp.
    // Never touches Firestore Tracker, Profile, or AI Vault.
    suspend fun clearCatalogCache() {
        context.applicationContext.uniHorizonDataStore.edit { prefs ->
            prefs.remove(Keys.CACHED_JSON)
            prefs.remove(Keys.CACHED_UPDATED_AT)
        }
    }
}
