package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MainTab
import com.example.data.model.Track
import com.example.ui.theme.AhxanRed
import com.example.ui.theme.LocalGlassConfig

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    tintColor: Color? = null,
    content: @Composable () -> Unit
) {
    val glass = LocalGlassConfig.current
    val baseFill = if (glass.isDark) {
        val alpha = if (glass.enabled) (0.28f + glass.tintAmount * 0.44f) else 0.92f
        (tintColor ?: Color(0xFF0E1624)).copy(alpha = alpha)
    } else {
        val alpha = if (glass.enabled) (0.58f + glass.tintAmount * 0.30f) else 0.96f
        (tintColor ?: Color(0xFFFFFFFF)).copy(alpha = alpha)
    }

    val borderBrush = if (glass.enabled) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (glass.isDark) 0.34f else 0.72f),
                Color.White.copy(alpha = if (glass.isDark) 0.08f else 0.25f),
                glass.accent.primary.copy(alpha = if (glass.isDark) 0.26f else 0.35f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                MaterialTheme.colorScheme.outlineVariant,
                MaterialTheme.colorScheme.outlineVariant
            )
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        baseFill.copy(alpha = (baseFill.alpha + 0.08f).coerceAtMost(0.98f)),
                        baseFill
                    )
                )
            )
            .border(BorderStroke(1.dp, borderBrush), shape)
    ) {
        content()
    }
}

@Composable
fun DynamicAuroraBackdrop(
    dominantColor: Color,
    mutedColor: Color,
    pulseToBeat: Boolean,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassConfig.current
    val animatedDominant by animateColorAsState(
        targetValue = if (glass.isDark) dominantColor else dominantColor.copy(alpha = 0.25f),
        animationSpec = tween(700),
        label = "auroraDom"
    )
    val baseBg = MaterialTheme.colorScheme.background

    val infinite = rememberInfiniteTransition(label = "beatPulse")
    val pulseScale by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = if (pulseToBeat && isPlaying) 1.18f else 0.98f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseRadius"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
            .drawBehind {
                val w = size.width
                val h = size.height
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animatedDominant.copy(alpha = if (glass.isDark) 0.42f else 0.22f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.25f, h * 0.14f),
                        radius = w * 0.85f * pulseScale
                    ),
                    radius = w * 0.9f * pulseScale,
                    center = Offset(w * 0.25f, h * 0.14f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glass.accent.secondary.copy(alpha = if (glass.isDark) 0.22f else 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.88f, h * 0.36f),
                        radius = w * 0.72f * pulseScale
                    ),
                    radius = w * 0.75f * pulseScale,
                    center = Offset(w * 0.88f, h * 0.36f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            mutedColor.copy(alpha = if (glass.isDark) 0.34f else 0.12f),
                            AhxanRed.copy(alpha = if (glass.isDark) 0.08f else 0.04f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.5f, h * 0.88f),
                        radius = w * 0.8f
                    ),
                    radius = w * 0.85f,
                    center = Offset(w * 0.5f, h * 0.88f)
                )
            }
    )
}

@Composable
fun MarqueeAwareText(
    text: String,
    style: androidx.compose.ui.text.TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = 1
) {
    val scroll = LocalGlassConfig.current.scrollLongText
    Text(
        text = text,
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = if (scroll && maxLines == 1) modifier.basicMarquee() else modifier
    )
}

@Composable
fun FloatingMiniPlayer(
    track: Track,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isFavorite: Boolean,
    dominantColor: Color,
    onOpenNowPlaying: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .clickable(onClick = onOpenNowPlaying)
            .testTag("mini_player"),
        shape = RoundedCornerShape(22.dp),
        tintColor = dominantColor.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 8.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArtworkImage(
                url = track.artworkUrl,
                contentDescription = track.title,
                modifier = Modifier.size(46.dp),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                MarqueeAwareText(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("mini_player_fav_button")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
                    tint = if (isFavorite) AhxanRed else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier.testTag("mini_player_play_button")
            ) {
                if (isBuffering) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun FloatingGlassBottomBar(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left wide capsule: Home | Mix | Library
        LiquidGlassSurface(
            modifier = Modifier
                .weight(1f)
                .height(64.dp),
            shape = CircleShape
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                NavCapsuleItem(
                    label = "Home",
                    selected = activeTab == MainTab.HOME,
                    activeIcon = Icons.Rounded.Home,
                    inactiveIcon = Icons.Outlined.Home,
                    accent = accent,
                    tag = "nav_home",
                    onClick = { onSelectTab(MainTab.HOME) },
                    modifier = Modifier.weight(1f)
                )
                NavCapsuleItem(
                    label = "Mix",
                    selected = activeTab == MainTab.MIX,
                    activeIcon = Icons.Rounded.Sensors,
                    inactiveIcon = Icons.Outlined.Sensors,
                    accent = accent,
                    tag = "nav_mix",
                    onClick = { onSelectTab(MainTab.MIX) },
                    modifier = Modifier.weight(1f)
                )
                NavCapsuleItem(
                    label = "Library",
                    selected = activeTab == MainTab.LIBRARY,
                    activeIcon = Icons.Rounded.LibraryMusic,
                    inactiveIcon = Icons.Outlined.LibraryMusic,
                    accent = accent,
                    tag = "nav_library",
                    onClick = { onSelectTab(MainTab.LIBRARY) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Right detached circular Search button matching reference screenshots
        val searchSelected = activeTab == MainTab.SEARCH
        Surface(
            onClick = { onSelectTab(MainTab.SEARCH) },
            shape = CircleShape,
            color = if (searchSelected) accent.copy(alpha = 0.28f) else Color(0xCC111927),
            border = BorderStroke(
                1.dp,
                if (searchSelected) accent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.26f)
            ),
            modifier = Modifier
                .size(62.dp)
                .testTag("nav_search")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = if (searchSelected) accent else Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun NavCapsuleItem(
    label: String,
    selected: Boolean,
    activeIcon: androidx.compose.ui.graphics.vector.ImageVector,
    inactiveIcon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) Color.White.copy(alpha = 0.14f) else Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "navPill"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
        animationSpec = tween(180),
        label = "navTint"
    )
    Column(
        modifier = modifier
            .height(52.dp)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick)
            .testTag(tag),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = if (selected) activeIcon else inactiveIcon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1
        )
    }
}
