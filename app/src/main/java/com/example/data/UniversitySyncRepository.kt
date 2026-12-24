package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class CatalogSyncResult(
    val universities: List<University>,
    val fromRemote: Boolean,
    val updatedAt: String?
)

class UniversitySyncRepository(
    private val preferencesRepository: PreferencesRepository
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun loadInitialCatalog(): CatalogSyncResult = withContext(Dispatchers.IO) {
        val prefs = preferencesRepository.getSnapshot()
        val cachedJson = prefs.cachedUniversitiesJson
        if (!cachedJson.isNullOrBlank()) {
            try {
                val parsed = FallbackUniversities.parseUniversitiesJson(cachedJson)
                if (parsed.isNotEmpty()) {
                    return@withContext CatalogSyncResult(
                        universities = parsed,
                        fromRemote = false,
                        updatedAt = prefs.cachedUpdatedAt
                    )
                }
            } catch (_: Exception) {
                // Fall through to bundled dataset
            }
        }
        CatalogSyncResult(
            universities = FallbackUniversities.list,
            fromRemote = false,
            updatedAt = prefs.cachedUpdatedAt
        )
    }

    suspend fun syncFromGithub(customUrl: String? = null): CatalogSyncResult = withContext(Dispatchers.IO) {
        val prefs = preferencesRepository.getSnapshot()
        val url = customUrl?.trim()?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
            ?: prefs.githubUrl

        try {
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    val parsed = FallbackUniversities.parseUniversitiesJson(body)
                    if (parsed.isNotEmpty()) {
                        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
                        preferencesRepository.saveCachedCatalog(body, stamp)
                        return@withContext CatalogSyncResult(
                            universities = parsed,
                            fromRemote = true,
                            updatedAt = stamp
                        )
                    }
                }
            }
        } catch (_: Exception) {
            // Fall back cleanly to cached / bundled data
        }

        loadInitialCatalog()
    }
}
