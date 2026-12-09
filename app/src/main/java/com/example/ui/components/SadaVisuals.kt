package com.example.ui.components

import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AudioTrack
import com.example.ui.theme.DynamicArtworkPalette
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SadaCrimson
import com.example.ui.theme.SadaCyan
import com.example.ui.theme.SadaGold
import com.example.ui.theme.SadaViolet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private object EmbeddedArtCache {
    private val cache = LruCache<String, ImageBitmap>(40)
    private val misses = HashSet<String>()

    fun get(key: String): ImageBitmap? = synchronized(this) { cache.get(key) }
    fun isMiss(key: String): Boolean = synchronized(this) { misses.contains(key) }
    fun put(key: String, bmp: ImageBitmap) = synchronized(this) { cache.put(key, bmp) }
    fun markMiss(key: String) = synchronized(this) { misses.add(key) }
}

private val GenerativeArtGradients = listOf(
    listOf(Color(0xFFFA2D48), Color(0xFF6A1B9A), Color(0xFF121324)),
    listOf(Color(0xFF00B4D8), Color(0xFF5E60CE), Color(0xFF101322)),
    listOf(Color(0xFFFF6D00), Color(0xFFD81B60), Color(0xFF160F24)),
    listOf(Color(0xFF00C896), Color(0xFF0077B6), Color(0xFF0D1B2A)),
    listOf(Color(0xFF9D4EDD), Color(0xFFFF4D6D), Color(0xFF141122)),
    listOf(Color(0xFFFFB703), Color(0xFFFB5607), Color(0xFF1D1118))
)

@Composable
fun AnimatedMeshBackground(
    palette: DynamicArtworkPalette,
    isPlaying: Boolean,
    intensity: Float = 0.52f,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val baseBg = MaterialTheme.colorScheme.background

    val primary by animateColorAsState(
        targetValue = palette.primary,
        animationSpec = tween(900),
        label = "meshPrimary"
    )
    val secondary by animateColorAsState(
        targetValue = palette.secondary,
        animationSpec = tween(900),
        label = "meshSecondary"
    )
    val tertiary by animateColorAsState(
        targetValue = palette.tertiary,
        animationSpec = tween(900),
        label = "meshTertiary"
    )

    val transition = rememberInfiniteTransition(label = "meshMotion")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isPlaying) 14000 else 26000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "meshPhase"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = baseBg)
        val w = size.width
        val h = size.height
        val alphaScale = if (isDark) intensity else intensity * 0.48f

        val c1 = Offset(
            x = w * (0.28f + 0.16f * cos(phase)),
            y = h * (0.24f + 0.12f * sin(phase))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.72f * alphaScale), Color.Transparent),
                center = c1,
                radius = w * 0.95f
            ),
            radius = w * 0.95f,
            center = c1
        )

        val c2 = Offset(
            x = w * (0.76f + 0.14f * sin(phase * 0.8f)),
            y = h * (0.38f + 0.15f * cos(phase * 0.9f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(secondary.copy(alpha = 0.65f * alphaScale), Color.Transparent),
                center = c2,
                radius = w * 0.9f
            ),
            radius = w * 0.9f,
            center = c2
        )

        val c3 = Offset(
            x = w * (0.48f + 0.18f * cos(phase * 1.1f + 1.5f)),
            y = h * (0.78f + 0.10f * sin(phase * 0.7f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tertiary.copy(alpha = 0.50f * alphaScale), Color.Transparent),
                center = c3,
                radius = w * 0.85f
            ),
            radius = w * 0.85f,
            center = c3
        )
    }
}

@Composable
fun TrackArtwork(
    track: AudioTrack?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    seedOverride: Int = 0
) {
    val context = LocalContext.current
    val uriKey = track?.uriString ?: "none"
    var resolvedBitmap by remember(uriKey) {
        mutableStateOf(EmbeddedArtCache.get(uriKey))
    }

    LaunchedEffect(uriKey) {
        if (track == null || resolvedBitmap != null || EmbeddedArtCache.isMiss(uriKey)) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            // Try MediaStore album art first
            track.albumArtUri?.let { artUri ->
                runCatching {
                    context.contentResolver.openInputStream(artUri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                }.getOrNull()?.let { return@withContext it }
            }
            // Fallback to embedded picture inside audio file
            runCatching {
                val retriever = MediaMetadataRetriever()
                retriever.setDataSource(context, track.uri)
                val bytes = retriever.embeddedPicture
                retriever.release()
                bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
            }.getOrNull()
        }
        if (loaded != null) {
            EmbeddedArtCache.put(uriKey, loaded)
            resolvedBitmap = loaded
        } else {
            EmbeddedArtCache.markMiss(uriKey)
        }
    }

    val shape = RoundedCornerShape(cornerRadius)
    val paletteIdx = abs((track?.album?.hashCode() ?: track?.id?.toInt() ?: seedOverride)) % GenerativeArtGradients.size
    val colors = GenerativeArtGradients[paletteIdx]

    Box(
        modifier = modifier
            .clip(shape)
            .border(
                width = 0.6.dp,
                color = Color.White.copy(alpha = if (LocalIsDarkTheme.current) 0.14f else 0.3f),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (resolvedBitmap != null) {
            Image(
                bitmap = resolvedBitmap!!,
                contentDescription = track?.title ?: "Album Art",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Sleek generative vinyl/aurora fallback cover
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = colors,
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = size.minDimension * 0.42f,
                    center = Offset(size.width * 0.8f, size.height * 0.2f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f),
                    radius = size.minDimension * 0.28f,
                    center = Offset(size.width * 0.25f, size.height * 0.82f)
                )
            }
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.86f),
                modifier = Modifier.fillMaxSize(0.42f)
            )
        }
    }
}

@Composable
fun AudioSpectrumBars(
    isPlaying: Boolean,
    color: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "spectrum")
    val bar1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.30f,
        animationSpec = infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(490, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b3"
    )
    val bar4 by transition.animateFloat(
        initialValue = 0.70f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(tween(380, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b4"
    )

    val levels = if (isPlaying) listOf(bar1, bar2, bar3, bar4) else listOf(0.32f, 0.55f, 0.42f, 0.28f)

    Canvas(modifier = modifier.size(width = 20.dp, height = 16.dp)) {
        val barWidth = size.width / 7f
        val gap = barWidth
        levels.forEachIndexed { idx, frac ->
            val bh = (size.height * frac).coerceAtLeast(3.dp.toPx())
            val x = idx * (barWidth + gap)
            drawRoundRect(
                color = color,
                topLeft = Offset(x, size.height - bh),
                size = Size(barWidth, bh),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun SadaGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer.copy(
        alpha = if (LocalIsDarkTheme.current) 0.74f else 0.88f
    ),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDark) 0.16f else 0.7f),
            Color.White.copy(alpha = if (isDark) 0.03f else 0.2f)
        )
    )
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BorderStroke(0.8.dp, borderBrush),
            content = content
        )
    } else {
        Card(
            modifier = modifier,
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BorderStroke(0.8.dp, borderBrush),
            content = content
        )
    }
}

fun formatTimeMs(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%d:%02d", minutes, seconds)
    }
}

fun formatSizeBytes(bytes: Long): String {
    if (bytes <= 0L) return "—"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format("%.1f MB", mb) else String.format("%d KB", bytes / 1024)
}
