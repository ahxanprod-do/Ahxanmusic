package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.theme.AhxanBlue
import com.example.ui.theme.AhxanCyan
import com.example.ui.theme.ObsidianCard

fun normalizeArtworkUrl(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    return if (trimmed.startsWith("http://", ignoreCase = true)) {
        "https://" + trimmed.removePrefix("http://").removePrefix("HTTP://")
    } else {
        trimmed
    }
}

@Composable
fun ArtworkImage(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    localFallbackRes: Int? = null,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val safeUrl = normalizeArtworkUrl(url)

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(ObsidianCard, AhxanBlue.copy(alpha = 0.28f), ObsidianCard)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = AhxanCyan.copy(alpha = 0.45f)
        )
        when {
            localFallbackRes != null -> {
                val previewPainter = if (LocalInspectionMode.current) painterResource(localFallbackRes) else null
                AsyncImage(
                    model = localFallbackRes,
                    contentDescription = contentDescription,
                    placeholder = previewPainter,
                    error = previewPainter,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = contentScale
                )
            }
            safeUrl.isNotBlank() -> {
                val request = ImageRequest.Builder(context)
                    .data(safeUrl)
                    .crossfade(true)
                    .allowHardware(true)
                    .build()
                AsyncImage(
                    model = request,
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = contentScale
                )
            }
        }
    }
}

@Composable
fun AhxanLogoEmblem(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.ahxan_icon_art_1798102874718) else null
    AsyncImage(
        model = R.drawable.ahxan_icon_art_1798102874718,
        contentDescription = "Ahxan Music Logo",
        placeholder = previewPainter,
        error = previewPainter,
        modifier = modifier.clip(shape),
        contentScale = ContentScale.Crop
    )
}
