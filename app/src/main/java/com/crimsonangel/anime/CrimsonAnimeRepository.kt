package com.crimsonangel.anime

import android.content.Context
import android.util.Log
import eu.kanade.tachiyomi.animesource.AnimeCatalogueSource
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.animesource.model.SEpisode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

class CrimsonAnimeRepository private constructor(private val context: Context) {

    companion object {
        private const val TAG = "CrimsonAnimeRepo"
        private const val PREFS_NAME = "crimsonangel_anime_repos"
        private const val KEY_REPOS = "repo_urls"

        @Volatile
        private var instance: CrimsonAnimeRepository? = null

        fun getInstance(context: Context): CrimsonAnimeRepository {
            return instance ?: synchronized(this) {
                instance ?: CrimsonAnimeRepository(context.applicationContext).also { instance = it }
            }
        }
    }

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _installedExtensions = MutableStateFlow<List<CrimsonAnimeExtension>>(emptyList())
    val installedExtensions: StateFlow<List<CrimsonAnimeExtension>> = _installedExtensions.asStateFlow()

    private val _availableExtensions = MutableStateFlow<List<CrimsonAvailableExtension>>(emptyList())
    val availableExtensions: StateFlow<List<CrimsonAvailableExtension>> = _availableExtensions.asStateFlow()

    private val _repoUrls = MutableStateFlow<List<String>>(loadSavedRepos())
    val repoUrls: StateFlow<List<String>> = _repoUrls.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    init {
        refreshInstalledExtensions()
    }

    private fun loadSavedRepos(): List<String> {
        return prefs.getStringSet(KEY_REPOS, emptySet())
            ?.toList()
            ?.sorted()
            ?: emptyList()
    }

    fun refreshInstalledExtensions() {
        _installedExtensions.value = CrimsonAnimeExtensionLoader.loadInstalledExtensions(context)
    }

    fun getAllSources(): List<AnimeCatalogueSource> {
        return _installedExtensions.value
            .flatMap { it.sources }
            .filterIsInstance<AnimeCatalogueSource>()
    }

    fun getSourceById(id: Long): AnimeCatalogueSource? {
        return getAllSources().firstOrNull { it.id == id }
    }

    fun addRepoUrl(rawUrl: String): Boolean {
        val normalized = normalizeRepoUrl(rawUrl) ?: return false
        val updated = (_repoUrls.value + normalized).distinct()
        prefs.edit().putStringSet(KEY_REPOS, updated.toSet()).apply()
        _repoUrls.value = updated
        return true
    }

    fun removeRepoUrl(url: String) {
        val updated = _repoUrls.value.filterNot { it == url }
        prefs.edit().putStringSet(KEY_REPOS, updated.toSet()).apply()
        _repoUrls.value = updated
    }

    private fun normalizeRepoUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) return null
        return if (trimmed.endsWith("/index.min.json")) trimmed else "${trimmed.trimEnd('/')}/index.min.json"
    }

    suspend fun refreshAvailableExtensions() = withContext(Dispatchers.IO) {
        _isRefreshing.value = true
        try {
            val all = mutableListOf<CrimsonAvailableExtension>()
            for (repoIndexUrl in _repoUrls.value) {
                try {
                    val req = Request.Builder().url(repoIndexUrl).build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val body = resp.body?.string().orEmpty()
                            val parsed = json.decodeFromString<List<CrimsonAvailableExtension>>(body)
                            val baseUrl = repoIndexUrl.removeSuffix("/index.min.json")
                            all.addAll(parsed.map { it.copy(repoUrl = baseUrl) })
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to fetch anime repo $repoIndexUrl: ${e.message}")
                }
            }
            _availableExtensions.value = all.distinctBy { it.pkg }
        } finally {
            _isRefreshing.value = false
        }
    }

    suspend fun installExtension(ext: CrimsonAvailableExtension): Boolean = withContext(Dispatchers.IO) {
        val apkUrl = "${ext.repoUrl.trimEnd('/')}/apk/${ext.apk}"
        val tempFile = File(context.cacheDir, "${ext.pkg}.apk")
        return@withContext try {
            val req = Request.Builder().url(apkUrl).build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext false
                resp.body?.byteStream()?.use { input ->
                    tempFile.outputStream().use { output -> input.copyTo(output) }
                } ?: return@withContext false
            }
            val ok = CrimsonAnimeExtensionLoader.installPrivateExtensionFile(context, tempFile, ext.pkg)
            if (ok) refreshInstalledExtensions()
            ok
        } catch (e: Exception) {
            Log.e(TAG, "Failed installing ${ext.name}: ${e.message}")
            false
        } finally {
            tempFile.delete()
        }
    }

    fun uninstallExtension(pkgName: String) {
        CrimsonAnimeExtensionLoader.uninstallPrivateExtension(context, pkgName)
        refreshInstalledExtensions()
    }

    suspend fun getPopularAnime(source: AnimeCatalogueSource, page: Int = 1): List<CrimsonAnimeEntry> =
        withContext(Dispatchers.IO) {
            val result = source.getPopularAnime(page)
            result.animes.map { it.toEntry(source) }
        }

    suspend fun getLatestAnime(source: AnimeCatalogueSource, page: Int = 1): List<CrimsonAnimeEntry> =
        withContext(Dispatchers.IO) {
            val result = source.getLatestUpdates(page)
            result.animes.map { it.toEntry(source) }
        }

    suspend fun searchAnime(source: AnimeCatalogueSource, query: String, page: Int = 1): List<CrimsonAnimeEntry> =
        withContext(Dispatchers.IO) {
            val result = source.getSearchAnime(page, query, AnimeFilterList())
            result.animes.map { it.toEntry(source) }
        }

    suspend fun getAnimeDetails(source: AnimeSource, entry: CrimsonAnimeEntry): CrimsonAnimeEntry =
        withContext(Dispatchers.IO) {
            val sAnime = SAnime.create().apply {
                url = entry.url
                title = entry.title
                thumbnail_url = entry.thumbnailUrl
            }
            val detailed = source.getAnimeDetails(sAnime)
            entry.copy(
                title = detailed.title.ifBlank { entry.title },
                thumbnailUrl = detailed.thumbnail_url ?: entry.thumbnailUrl,
                description = detailed.description,
                genre = detailed.genre,
                author = detailed.author,
                status = detailed.status,
            )
        }

    suspend fun getEpisodes(source: AnimeSource, entry: CrimsonAnimeEntry): List<CrimsonAnimeEpisode> =
        withContext(Dispatchers.IO) {
            val sAnime = SAnime.create().apply {
                url = entry.url
                title = entry.title
                thumbnail_url = entry.thumbnailUrl
            }
            source.getEpisodeList(sAnime).map { ep ->
                CrimsonAnimeEpisode(
                    url = ep.url,
                    name = ep.name,
                    episodeNumber = ep.episode_number,
                    dateUpload = ep.date_upload,
                    scanlator = ep.scanlator,
                )
            }
        }

    suspend fun getVideos(source: AnimeSource, episode: CrimsonAnimeEpisode): List<CrimsonAnimeVideo> =
        withContext(Dispatchers.IO) {
            val sEp = SEpisode.create().apply {
                url = episode.url
                name = episode.name
                episode_number = episode.episodeNumber
            }
            source.getVideoList(sEp).map { v ->
                val headersMap = mutableMapOf<String, String>()
                v.headers?.let { h ->
                    for (i in 0 until h.size) {
                        headersMap[h.name(i)] = h.value(i)
                    }
                }
                CrimsonAnimeVideo(
                    url = v.videoUrl ?: v.url,
                    quality = v.quality.ifBlank { "Auto" },
                    videoUrl = v.videoUrl ?: v.url,
                    headers = headersMap,
                )
            }
        }

    private fun SAnime.toEntry(source: AnimeCatalogueSource): CrimsonAnimeEntry {
        return CrimsonAnimeEntry(
            sourceId = source.id,
            sourceName = source.name,
            url = url,
            title = title,
            thumbnailUrl = thumbnail_url,
            description = description,
            genre = genre,
            author = author,
            status = status,
        )
    }
}
