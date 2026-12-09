package com.crimsonangel.ui.anime

import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import com.crimsonangel.anime.CrimsonAnimeEntry
import com.crimsonangel.anime.CrimsonAnimeEpisode
import com.crimsonangel.anime.CrimsonAnimeRepository
import com.crimsonangel.anime.CrimsonAnimeVideo
import com.crimsonangel.ui.theme.Accent
import com.crimsonangel.ui.theme.AppTypography
import com.crimsonangel.ui.theme.CrimsonAngelColors
import com.crimsonangel.ui.theme.CrimsonAngelGlassTokens
import com.crimsonangel.ui.theme.ShapeM
import eu.kanade.tachiyomi.animesource.AnimeCatalogueSource
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

/**
 * Full-screen Liquid Glass modal for browsing, searching, and streaming from
 * CrimsonAngel's Aniyomi-compatible anime sources.
 */
@Composable
fun CrimsonAnimeSourceSheet(
    source: AnimeCatalogueSource,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val repo = remember(context) { CrimsonAnimeRepository.getInstance(context) }
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf("popular") } // popular | latest | search
    var searchQuery by remember { mutableStateOf("") }
    var entries by remember { mutableStateOf<List<CrimsonAnimeEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var selectedAnime by remember { mutableStateOf<CrimsonAnimeEntry?>(null) }
    var episodes by remember { mutableStateOf<List<CrimsonAnimeEpisode>>(emptyList()) }
    var isLoadingDetails by remember { mutableStateOf(false) }

    var activeEpisode by remember { mutableStateOf<CrimsonAnimeEpisode?>(null) }
    var videoOptions by remember { mutableStateOf<List<CrimsonAnimeVideo>>(emptyList()) }
    var selectedVideo by remember { mutableStateOf<CrimsonAnimeVideo?>(null) }
    var isLoadingVideos by remember { mutableStateOf(false) }

    fun loadFeed(targetMode: String, query: String = searchQuery) {
        scope.launch {
            isLoading = true
            errorMsg = null
            try {
                entries = when (targetMode) {
                    "latest" -> if (source.supportsLatest) repo.getLatestAnime(source, 1) else repo.getPopularAnime(source, 1)
                    "search" -> if (query.isNotBlank()) repo.searchAnime(source, query, 1) else repo.getPopularAnime(source, 1)
                    else -> repo.getPopularAnime(source, 1)
                }
            } catch (e: Exception) {
                errorMsg = e.message ?: "Failed to load from ${source.name}"
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(source.id) {
        loadFeed("popular")
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0A0A0E), Color(0xFF07070A), Color(0xFF0E070A))
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            when {
                selectedVideo != null -> {
                    CrimsonAnimeVideoPlayer(
                        title = selectedAnime?.title.orEmpty(),
                        episodeTitle = activeEpisode?.name.orEmpty(),
                        video = selectedVideo!!,
                        allQualities = videoOptions,
                        onSelectQuality = { selectedVideo = it },
                        onClose = { selectedVideo = null }
                    )
                }

                selectedAnime != null -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Top bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = {
                                selectedAnime = null
                                episodes = emptyList()
                            }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color.White
                                )
                            }
                            Text(
                                text = selectedAnime?.title.orEmpty(),
                                style = AppTypography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Outlined.Close, contentDescription = "Close", tint = Color.White)
                            }
                        }

                        if (isLoadingDetails) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = Accent)
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        AsyncImage(
                                            model = selectedAnime?.thumbnailUrl,
                                            contentDescription = selectedAnime?.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .width(110.dp)
                                                .height(160.dp)
                                                .clip(ShapeM)
                                                .background(CrimsonAngelColors.SurfaceLow)
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = selectedAnime?.title.orEmpty(),
                                                style = AppTypography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            selectedAnime?.genre?.takeIf { it.isNotBlank() }?.let { g ->
                                                Text(
                                                    text = g,
                                                    style = AppTypography.bodySmall.copy(color = Accent),
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            selectedAnime?.description?.takeIf { it.isNotBlank() }?.let { desc ->
                                                Text(
                                                    text = desc,
                                                    style = AppTypography.bodySmall.copy(color = CrimsonAngelColors.TextWhite72),
                                                    maxLines = 5,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }

                                item {
                                    Text(
                                        text = "Episodes (${episodes.size})",
                                        style = AppTypography.titleSmall.copy(color = Color.White, fontWeight = FontWeight.SemiBold),
                                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                                    )
                                }

                                items(episodes, key = { it.url }) { ep ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(ShapeM)
                                            .background(Color.White.copy(alpha = 0.05f))
                                            .border(0.5.dp, CrimsonAngelGlassTokens.HairlineBorder, ShapeM)
                                            .clickable {
                                                activeEpisode = ep
                                                isLoadingVideos = true
                                                scope.launch {
                                                    try {
                                                        val vids = repo.getVideos(source, ep)
                                                        videoOptions = vids
                                                        selectedVideo = vids.firstOrNull { !it.videoUrl.isNullOrBlank() }
                                                        if (selectedVideo == null) {
                                                            errorMsg = "No playable streams returned by ${source.name}"
                                                        }
                                                    } catch (e: Exception) {
                                                        errorMsg = e.message ?: "Failed to resolve video streams"
                                                    } finally {
                                                        isLoadingVideos = false
                                                    }
                                                }
                                            }
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = ep.name,
                                                style = AppTypography.bodyMedium.copy(color = Color.White, fontWeight = FontWeight.Medium),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            ep.scanlator?.takeIf { it.isNotBlank() }?.let { sub ->
                                                Text(
                                                    text = sub,
                                                    style = AppTypography.bodySmall.copy(color = CrimsonAngelColors.TextWhite54)
                                                )
                                            }
                                        }
                                        if (isLoadingVideos && activeEpisode?.url == ep.url) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Accent)
                                        } else {
                                            Icon(
                                                imageVector = Icons.Outlined.PlayArrow,
                                                contentDescription = "Play",
                                                tint = Accent
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Extension,
                                contentDescription = null,
                                tint = Accent,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = source.name,
                                    style = AppTypography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "CrimsonAngel Anime Source · ${source.lang.uppercase()}",
                                    style = AppTypography.bodySmall.copy(color = CrimsonAngelColors.TextWhite54)
                                )
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Outlined.Close, contentDescription = "Close", tint = Color.White)
                            }
                        }

                        // Search bar + mode pills
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search ${source.name}...", color = CrimsonAngelColors.TextWhite42) },
                                singleLine = true,
                                trailingIcon = {
                                    IconButton(onClick = {
                                        mode = "search"
                                        loadFeed("search", searchQuery)
                                    }) {
                                        Icon(Icons.Outlined.Search, contentDescription = "Search", tint = Color.White)
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = CrimsonAngelColors.TextWhite88,
                                    focusedBorderColor = Accent,
                                    unfocusedBorderColor = CrimsonAngelGlassTokens.HairlineBorder
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("popular" to "Popular", "latest" to "Latest").forEach { (id, label) ->
                                val active = mode == id
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (active) Accent else Color.White.copy(alpha = 0.08f))
                                        .clickable {
                                            mode = id
                                            loadFeed(id)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = AppTypography.bodySmall.copy(
                                            color = Color.White,
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    )
                                }
                            }
                        }

                        errorMsg?.let { err ->
                            Text(
                                text = err,
                                style = AppTypography.bodySmall.copy(color = Accent),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }

                        if (isLoading) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = Accent)
                            }
                        } else if (entries.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "No anime found in ${source.name}",
                                    style = AppTypography.bodyMedium.copy(color = CrimsonAngelColors.TextWhite54)
                                )
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 112.dp),
                                contentPadding = PaddingValues(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(entries, key = { it.url }) { entry ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedAnime = entry
                                                isLoadingDetails = true
                                                scope.launch {
                                                    try {
                                                        selectedAnime = repo.getAnimeDetails(source, entry)
                                                        episodes = repo.getEpisodes(source, entry)
                                                    } catch (e: Exception) {
                                                        errorMsg = e.message
                                                    } finally {
                                                        isLoadingDetails = false
                                                    }
                                                }
                                            }
                                    ) {
                                        AsyncImage(
                                            model = entry.thumbnailUrl,
                                            contentDescription = entry.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(2f / 3f)
                                                .clip(ShapeM)
                                                .background(CrimsonAngelColors.SurfaceLow)
                                                .border(0.5.dp, CrimsonAngelGlassTokens.HairlineBorder, ShapeM)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = entry.title,
                                            style = AppTypography.bodySmall.copy(
                                                color = Color.White,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 12.sp
                                            ),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun CrimsonAnimeVideoPlayer(
    title: String,
    episodeTitle: String,
    video: CrimsonAnimeVideo,
    allQualities: List<CrimsonAnimeVideo>,
    onSelectQuality: (CrimsonAnimeVideo) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val streamUrl = video.videoUrl ?: video.url

    val exoPlayer = remember(streamUrl) {
        val okHttp = OkHttpClient.Builder().build()
        val dsFactory = OkHttpDataSource.Factory(okHttp)
            .setDefaultRequestProperties(video.headers)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dsFactory))
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(streamUrl))
                prepare()
                playWhenReady = true
            }
    }

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = AppTypography.titleSmall.copy(color = Color.White, fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = episodeTitle,
                    style = AppTypography.bodySmall.copy(color = CrimsonAngelColors.TextWhite54),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = {
                runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(streamUrl)).apply {
                        setDataAndType(Uri.parse(streamUrl), "video/*")
                    }
                    context.startActivity(intent)
                }
            }) {
                Icon(Icons.Outlined.OpenInNew, contentDescription = "External Player", tint = Color.White)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = true
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { view -> view.player = exoPlayer },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (allQualities.size > 1) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0A0A0E))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(allQualities) { q ->
                    val isSelected = q.url == video.url && q.quality == video.quality
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isSelected) Accent else Color.White.copy(alpha = 0.08f))
                            .clickable { onSelectQuality(q) }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = q.quality,
                            style = AppTypography.bodySmall.copy(color = Color.White, fontWeight = FontWeight.Medium)
                        )
                    }
                }
            }
        }
    }
}
