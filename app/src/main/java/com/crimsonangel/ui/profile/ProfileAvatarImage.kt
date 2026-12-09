package com.crimsonangel.ui.profile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription as a11yContentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.crimsonangel.data.profile.CustomAvatarRepository
import com.crimsonangel.ui.theme.Dimens
import com.crimsonangel.ui.theme.CrimsonAngelColors
import com.crimsonangel.ui.theme.CrimsonAngelGlassTokens
import com.crimsonangel.ui.theme.LocalReduceMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Universal circular profile avatar component for CrimsonAngel.
 * Seamlessly resolves 8 preset avatars from assets/profiles/, custom cropped user uploads,
 * legacy preset drawables, and URI schemes.
 */
@Composable
fun ProfileAvatarImage(
    avatarId: String,
    modifier: Modifier = Modifier,
    size: Dp = Dimens.spacing48,
    borderColor: Color? = null,
    borderWidth: Dp = 2.dp,
    contentDescription: String? = "Profile Avatar",
    animate: Boolean = true,
) {
    val context = LocalContext.current
    val effectiveAvatarId = com.crimsonangel.data.profile.normalizeProfileAvatarId(avatarId)

    val imageModel: Any? = remember(effectiveAvatarId) {
        when {
            effectiveAvatarId.startsWith("custom:") -> {
                val fileName = effectiveAvatarId.removePrefix("custom:")
                val file = CustomAvatarRepository.getAvatarFile(context, fileName)
                if (file.exists()) file else "file:///android_asset/profiles/default1.webp"
            }
            effectiveAvatarId.startsWith("file://") || effectiveAvatarId.startsWith("content://") -> {
                effectiveAvatarId
            }
            effectiveAvatarId.startsWith("/") -> {
                val file = java.io.File(effectiveAvatarId)
                if (file.exists()) file else "file:///android_asset/profiles/default1.webp"
            }
            else -> {
                val normalizedId = com.crimsonangel.data.profile.normalizeProfileAvatarId(effectiveAvatarId)
                "file:///android_asset/profiles/$normalizedId.webp"
            }
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .aspectRatio(1f)
            .clip(CircleShape)
            .then(
                if (borderColor != null && borderWidth > 0.dp) {
                    Modifier.border(borderWidth, borderColor, CircleShape)
                } else {
                    Modifier
                }
            )
            .background(CrimsonAngelColors.SurfaceLow),
        contentAlignment = Alignment.Center,
    ) {
        if (avatarId.isBlank()) {
            AvatarPlaceholderBox(size = size, contentDescription = contentDescription)
        } else if (imageModel != null) {
            var isLoadError by remember(imageModel) { mutableStateOf(false) }
            if (isLoadError) {
                AvatarPlaceholderBox(size = size, contentDescription = contentDescription)
            } else {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageModel)
                        .build(),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    onError = { isLoadError = true },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        } else {
            AvatarPlaceholderBox(size = size, contentDescription = contentDescription)
        }
    }
}

@Composable
private fun AvatarPlaceholderBox(
    size: Dp,
    contentDescription: String?
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CrimsonAngelColors.SurfaceSubtle)
            .border(CrimsonAngelGlassTokens.HairlineWidth, CrimsonAngelGlassTokens.HairlineBorder, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Person,
            contentDescription = contentDescription,
            tint = CrimsonAngelColors.TextWhite54,
            modifier = Modifier.size(size * 0.5f)
        )
    }
}
