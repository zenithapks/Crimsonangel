package com.crimsonangel.ui.settings.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.crimsonangel.anime.CrimsonAnimeRepository
import com.crimsonangel.ui.settings.components.*
import com.crimsonangel.ui.theme.Accent
import com.crimsonangel.ui.theme.AppTypography
import com.crimsonangel.ui.theme.CrimsonAngelColors
import com.crimsonangel.ui.theme.Dimens
import kotlinx.coroutines.launch

@Composable
fun AnimeExtensionsSettingsPage(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repo = remember(context) { CrimsonAnimeRepository.getInstance(context) }
    val installedExtensions by repo.installedExtensions.collectAsState()
    val availableExtensions by repo.availableExtensions.collectAsState()
    val repoUrls by repo.repoUrls.collectAsState()
    val isRefreshing by repo.isRefreshing.collectAsState()

    val scope = rememberCoroutineScope()
    var newRepoInput by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var installingPkg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        repo.refreshInstalledExtensions()
        if (repoUrls.isNotEmpty() && availableExtensions.isEmpty()) {
            repo.refreshAvailableExtensions()
        }
    }

    SettingsScaffold(
        title = "Anime Extensions",
        onBack = onBack,
        modifier = modifier
    ) { hazeState ->
        OpenSettingsSectionHeader(title = "CrimsonAngel Anime Repositories")

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Dimens.spacing8),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacing10)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacing8)
            ) {
                OutlinedTextField(
                    value = newRepoInput,
                    onValueChange = { newRepoInput = it },
                    placeholder = {
                        Text(
                            text = "https://.../index.min.json",
                            color = CrimsonAngelColors.TextWhite42
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = CrimsonAngelColors.TextWhite88,
                        focusedBorderColor = Accent,
                        unfocusedBorderColor = SettingsTokens.HairlineDivider
                    ),
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Accent.copy(alpha = 0.22f))
                        .border(1.dp, Accent.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .clickable {
                            if (repo.addRepoUrl(newRepoInput)) {
                                newRepoInput = ""
                                statusMessage = "Repository added. Refreshing extensions..."
                                scope.launch { repo.refreshAvailableExtensions() }
                            } else {
                                statusMessage = "Enter a valid http/https repository URL"
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Add repository",
                        tint = Color.White
                    )
                }
            }

            statusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = AppTypography.bodySmall.copy(color = CrimsonAngelColors.TextWhite72)
                )
            }

            if (repoUrls.isNotEmpty()) {
                repoUrls.forEach { url ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .border(0.5.dp, SettingsTokens.HairlineDivider, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = url,
                            style = AppTypography.bodySmall.copy(color = CrimsonAngelColors.TextWhite82),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { repo.removeRepoUrl(url) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Remove repository",
                                tint = CrimsonAngelColors.TextWhite60,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        OpenSettingsRow(
            title = "Refresh Repositories",
            subtitle = if (isRefreshing) "Fetching available CrimsonAngel anime sources..." else "Check repositories for anime extensions",
            onClick = {
                scope.launch { repo.refreshAvailableExtensions() }
            },
            trailingContent = {
                if (isRefreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Accent
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Refresh",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        )

        OpenSettingsSectionHeader(title = "Installed Extensions (${installedExtensions.size})")

        if (installedExtensions.isEmpty()) {
            Text(
                text = "No CrimsonAngel anime extensions installed yet. Add a repository above or install a compatible anime extension APK.",
                style = AppTypography.bodySmall.copy(color = CrimsonAngelColors.TextWhite54),
                modifier = Modifier.padding(vertical = Dimens.spacing8)
            )
        } else {
            installedExtensions.forEach { ext ->
                OpenSettingsRow(
                    title = ext.name,
                    subtitle = "${ext.lang.uppercase()} · v${ext.versionName} · ${ext.sources.size} source(s)",
                    onClick = {},
                    trailingContent = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SettingsMetadataChip(
                                text = if (ext.isPrivate) "Loaded" else "Installed",
                                hazeState = hazeState
                            )
                            if (ext.isPrivate) {
                                IconButton(
                                    onClick = { repo.uninstallExtension(ext.pkgName) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Uninstall",
                                        tint = CrimsonAngelColors.TextWhite60,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                )
            }
        }

        if (availableExtensions.isNotEmpty()) {
            OpenSettingsSectionHeader(title = "Available Extensions (${availableExtensions.size})")
            val installedPkgs = installedExtensions.map { it.pkgName }.toSet()
            availableExtensions.forEach { ext ->
                val isInstalled = ext.pkg in installedPkgs
                val isInstalling = installingPkg == ext.pkg
                OpenSettingsRow(
                    title = ext.name.removePrefix("Aniyomi: ").removePrefix("Tachiyomi: "),
                    subtitle = "${ext.lang.uppercase()} · v${ext.version}",
                    onClick = {
                        if (!isInstalled && !isInstalling) {
                            installingPkg = ext.pkg
                            scope.launch {
                                val ok = repo.installExtension(ext)
                                statusMessage = if (ok) "Installed ${ext.name}" else "Failed to install ${ext.name}"
                                installingPkg = null
                            }
                        }
                    },
                    trailingContent = {
                        when {
                            isInstalling -> CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Accent
                            )
                            isInstalled -> SettingsMetadataChip(text = "Installed", hazeState = hazeState)
                            else -> Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = "Install",
                                tint = Accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                )
            }
        }
    }
}
