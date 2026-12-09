package com.crimsonangel.anime

import android.graphics.drawable.Drawable
import eu.kanade.tachiyomi.animesource.AnimeSource
import kotlinx.serialization.Serializable

data class CrimsonAnimeExtension(
    val name: String,
    val pkgName: String,
    val versionName: String,
    val versionCode: Long,
    val lang: String,
    val isNsfw: Boolean,
    val sources: List<AnimeSource>,
    val icon: Drawable? = null,
    val isPrivate: Boolean = false,
)

@Serializable
data class CrimsonAvailableExtension(
    val name: String,
    val pkg: String,
    val apk: String,
    val lang: String = "en",
    val code: Long = 1L,
    val version: String = "1.0.0",
    val nsfw: Int = 0,
    val repoUrl: String = "",
)

data class CrimsonAnimeEntry(
    val sourceId: Long,
    val sourceName: String,
    val url: String,
    val title: String,
    val thumbnailUrl: String?,
    val description: String? = null,
    val genre: String? = null,
    val author: String? = null,
    val status: Int = 0,
)

data class CrimsonAnimeEpisode(
    val url: String,
    val name: String,
    val episodeNumber: Float,
    val dateUpload: Long = 0L,
    val scanlator: String? = null,
)

data class CrimsonAnimeVideo(
    val url: String,
    val quality: String,
    val videoUrl: String?,
    val headers: Map<String, String> = emptyMap(),
)
