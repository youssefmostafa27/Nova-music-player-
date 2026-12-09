package com.example.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AudioTrack
import com.example.model.DetailedTrackMetadata
import com.example.model.RepeatModeOption
import com.example.player.PlaybackState
import com.example.ui.components.AnimatedMeshBackground
import com.example.ui.components.SadaGlassCard
import com.example.ui.components.TrackArtwork
import com.example.ui.components.formatSizeBytes
import com.example.ui.components.formatTimeMs
import com.example.ui.i18n.LocalSadaStrings
import com.example.ui.theme.LocalDynamicPalette
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.sin

private enum class StageMode {
    ARTWORK,
    LYRICS_SPECS,
    VISUALIZER
}

@Composable
fun NowPlayingSheet(
    playbackState: PlaybackState,
    trackDetails: DetailedTrackMetadata,
    isFavorite: Boolean,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (AudioTrack) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenAddToPlaylist: (AudioTrack) -> Unit,
    onOpenTrackMenu: (AudioTrack) -> Unit
) {
    BackHandler(onBack = onDismiss)

    val track = playbackState.currentTrack
    if (track == null) {
        onDismiss()
        return
    }

    val strings = LocalSadaStrings.current
    val palette = LocalDynamicPalette.current
    val isDark = LocalIsDarkTheme.current

    var stageMode by remember { mutableStateOf(StageMode.ARTWORK) }
    var dismissDragY by remember { mutableFloatStateOf(0f) }

    val artScale by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) 1.0f else 0.88f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "appleMusicArtScale"
    )
    val artElevation by animateDpAsState(
        targetValue = if (playbackState.isPlaying) 28.dp else 10.dp,
        animationSpec = tween(400),
        label = "artElevation"
    )

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (dismissDragY > 140f) onDismiss()
                        dismissDragY = 0f
                    },
                    onDragCancel = { dismissDragY = 0f },
                    onVerticalDrag = { _, delta ->
                        if (delta > 0) dismissDragY += delta
                    }
                )
            },
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedMeshBackground(
                palette = palette,
                isPlaying = playbackState.isPlaying,
                intensity = 0.85f
            )

            // Subtle dark scrim for crisp contrast in dark mode
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = if (isDark) {
                                listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Black.copy(alpha = 0.42f),
                                    Color.Black.copy(alpha = 0.72f)
                                )
                            } else {
                                listOf(
                                    Color.White.copy(alpha = 0.50f),
                                    Color.White.copy(alpha = 0.65f),
                                    Color.White.copy(alpha = 0.84f)
                                )
                            }
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 580.dp)
                    .align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Drag indicator
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp, bottom = 6.dp)
                        .size(width = 40.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f))
                )

                // Top Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("now_playing_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Collapse",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    // Audio Quality Pill (Apple Lossless / HyperOS Hi-Res style)
                    val qualityText = buildString {
                        append(track.formatBadge)
                        if (track.isLossless || trackDetails.sampleRateHz >= 48000) {
                            append(" • ")
                            append(strings.losslessBadge)
                        } else if (trackDetails.bitrateKbps > 0) {
                            append(" • ${trackDetails.bitrateKbps} kbps")
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
                            .border(
                                0.6.dp,
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f),
                                RoundedCornerShape(50)
                            )
                            .clickable {
                                stageMode = when (stageMode) {
                                    StageMode.ARTWORK -> StageMode.LYRICS_SPECS
                                    StageMode.LYRICS_SPECS -> StageMode.VISUALIZER
                                    StageMode.VISUALIZER -> StageMode.ARTWORK
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = qualityText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
                        )
                    }

                    IconButton(
                        onClick = { onOpenTrackMenu(track) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("now_playing_more")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "Track Options",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(0.5f))

                // Central Stage: Artwork / Lyrics+Specs / Live Visualizer
                AnimatedContent(
                    targetState = stageMode,
                    label = "stageSwitch",
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                ) { mode ->
                    when (mode) {
                        StageMode.ARTWORK -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                TrackArtwork(
                                    track = track,
                                    cornerRadius = 26.dp,
                                    modifier = Modifier
                                        .fillMaxSize(0.92f)
                                        .graphicsLayer {
                                            scaleX = artScale
                                            scaleY = artScale
                                        }
                                        .shadow(
                                            elevation = artElevation,
                                            shape = RoundedCornerShape(26.dp),
                                            ambientColor = palette.primary.copy(alpha = 0.55f),
                                            spotColor = palette.primary.copy(alpha = 0.55f)
                                        )
                                )
                            }
                        }

                        StageMode.LYRICS_SPECS -> {
                            SadaGlassCard(
                                cornerRadius = 26.dp,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = strings.lyricsAndSpecs,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.primary
                                    )
                                    val cleanLyrics = trackDetails.lyrics
                                        ?.replace(Regex("\\[\\d{2}:\\d{2}(\\.\\d{2,3})?]"), "")
                                        ?.trim()
                                    if (!cleanLyrics.isNullOrBlank()) {
                                        Text(
                                            text = cleanLyrics,
                                            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 28.sp),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    } else {
                                        Text(
                                            text = strings.noLyricsFound,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    SpecRow(strings.formatLabel, track.formatBadge)
                                    SpecRow(
                                        strings.bitrateLabel,
                                        if (trackDetails.bitrateKbps > 0) "${trackDetails.bitrateKbps} kbps" else "—"
                                    )
                                    SpecRow(
                                        strings.sampleRateLabel,
                                        if (trackDetails.sampleRateHz > 0) "${trackDetails.sampleRateHz} Hz" else "44100 Hz"
                                    )
                                    SpecRow(strings.sizeLabel, formatSizeBytes(track.sizeBytes))
                                    SpecRow(strings.folderLabel, track.folderName)
                                }
                            }
                        }

                        StageMode.VISUALIZER -> {
                            HarmonicVisualizerStage(
                                isPlaying = playbackState.isPlaying,
                                primary = palette.primary,
                                secondary = palette.secondary,
                                tertiary = palette.tertiary,
                                track = track
                            )
                        }
                    }
                }

                // Stage Mode Pills
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StageModeChip(
                        selected = stageMode == StageMode.LYRICS_SPECS,
                        icon = Icons.Rounded.Lyrics,
                        label = strings.lyricsAndSpecs,
                        onClick = {
                            stageMode = if (stageMode == StageMode.LYRICS_SPECS) StageMode.ARTWORK else StageMode.LYRICS_SPECS
                        }
                    )
                    StageModeChip(
                        selected = stageMode == StageMode.VISUALIZER,
                        icon = Icons.Rounded.GraphicEq,
                        label = "Visualizer",
                        onClick = {
                            stageMode = if (stageMode == StageMode.VISUALIZER) StageMode.ARTWORK else StageMode.VISUALIZER
                        }
                    )
                }

                Spacer(modifier = Modifier.weight(0.5f))

                // Title, Artist & Favorite Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = listOfNotNull(
                                track.artist.ifBlank { strings.unknownArtist },
                                track.album.takeIf { it.isNotBlank() }
                            ).joinToString(" • "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = { onToggleFavorite(track) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("now_playing_favorite")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = strings.favorites,
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Apple Music Elastic Scrubber
                ElasticMusicScrubber(
                    positionMs = playbackState.positionMs,
                    durationMs = playbackState.durationMs,
                    accentColor = palette.primary,
                    secondaryColor = palette.secondary,
                    onSeekTo = onSeekTo
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Transport Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onToggleShuffle,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("now_playing_shuffle")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (playbackState.shuffleEnabled) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    IconButton(
                        onClick = onPrevious,
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("now_playing_prev")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    // Luminous Play / Pause Center Button
                    val btnScale by animateFloatAsState(
                        targetValue = if (playbackState.isPlaying) 1.0f else 0.94f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "playBtnScale"
                    )
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .graphicsLayer {
                                scaleX = btnScale
                                scaleY = btnScale
                            }
                            .shadow(
                                elevation = 18.dp,
                                shape = CircleShape,
                                ambientColor = palette.primary.copy(alpha = 0.5f),
                                spotColor = palette.primary.copy(alpha = 0.5f)
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.onSurface,
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                                    )
                                )
                            )
                            .clickable(onClick = onTogglePlayPause)
                            .testTag("now_playing_play_pause"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                            tint = MaterialTheme.colorScheme.background,
                            modifier = Modifier.size(42.dp)
                        )
                    }

                    IconButton(
                        onClick = onNext,
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("now_playing_next")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    IconButton(
                        onClick = onCycleRepeat,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("now_playing_repeat")
                    ) {
                        Icon(
                            imageVector = if (playbackState.repeatMode == RepeatModeOption.ONE) {
                                Icons.Rounded.RepeatOne
                            } else {
                                Icons.Rounded.Repeat
                            },
                            contentDescription = "Repeat",
                            tint = if (playbackState.repeatMode != RepeatModeOption.OFF) {
                                palette.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Bottom HyperOS Quick Studio Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    QuickActionIcon(
                        icon = Icons.Rounded.Equalizer,
                        label = strings.equalizer,
                        isActive = false,
                        onClick = onOpenEqualizer,
                        tag = "np_action_eq"
                    )
                    QuickActionIcon(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        label = strings.upNext,
                        isActive = false,
                        onClick = onOpenQueue,
                        tag = "np_action_queue"
                    )
                    val timerActive = playbackState.sleepTimerRemainingMs != null || playbackState.sleepTimerEndOfTrack
                    val timerLabel = when {
                        playbackState.sleepTimerEndOfTrack -> strings.timerEndOfTrack
                        playbackState.sleepTimerRemainingMs != null -> formatTimeMs(playbackState.sleepTimerRemainingMs)
                        else -> if (playbackState.playbackSpeed != 1.0f) "${playbackState.playbackSpeed}x" else strings.sleepTimer
                    }
                    QuickActionIcon(
                        icon = if (playbackState.playbackSpeed != 1.0f && !timerActive) Icons.Rounded.Speed else Icons.Rounded.Bedtime,
                        label = timerLabel,
                        isActive = timerActive || playbackState.playbackSpeed != 1.0f,
                        onClick = onOpenSleepTimer,
                        tag = "np_action_timer"
                    )
                    QuickActionIcon(
                        icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        label = strings.addToPlaylist,
                        isActive = false,
                        onClick = { onOpenAddToPlaylist(track) },
                        tag = "np_action_playlist"
                    )
                }
            }
        }
    }
}

@Composable
private fun ElasticMusicScrubber(
    positionMs: Long,
    durationMs: Long,
    accentColor: Color,
    secondaryColor: Color,
    onSeekTo: (Long) -> Unit
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val actualFraction = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val displayFraction = if (isDragging) dragFraction else actualFraction

    val trackHeight by animateDpAsState(
        targetValue = if (isDragging) 11.dp else 5.5.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "scrubberHeight"
    )
    val trackBackground = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
    val thumbColor = MaterialTheme.colorScheme.onSurface

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .pointerInput(durationMs) {
                    detectTapGestures { offset ->
                        if (durationMs > 0L && size.width > 0) {
                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            onSeekTo((frac * durationMs).toLong())
                        }
                    }
                }
                .pointerInput(durationMs) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            dragFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            if (durationMs > 0L) {
                                onSeekTo((dragFraction * durationMs).toLong())
                            }
                            isDragging = false
                        },
                        onDragCancel = { isDragging = false },
                        onHorizontalDrag = { change, _ ->
                            dragFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(trackHeight)
            ) {
                val h = size.height
                val r = h / 2f
                drawRoundRect(
                    color = trackBackground,
                    cornerRadius = CornerRadius(r, r)
                )
                val fillW = (size.width * displayFraction).coerceAtLeast(h)
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(accentColor, secondaryColor)),
                    size = Size(fillW.coerceAtMost(size.width), h),
                    cornerRadius = CornerRadius(r, r)
                )
                if (isDragging) {
                    drawCircle(
                        color = thumbColor,
                        radius = h * 0.72f,
                        center = Offset(fillW.coerceIn(r, size.width - r), size.height / 2f)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val previewPos = if (isDragging) (dragFraction * durationMs).toLong() else positionMs
            val remaining = (durationMs - previewPos).coerceAtLeast(0L)
            Text(
                text = formatTimeMs(previewPos),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "-${formatTimeMs(remaining)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HarmonicVisualizerStage(
    isPlaying: Boolean,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    track: AudioTrack
) {
    val transition = rememberInfiniteTransition(label = "harmonicViz")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            tween(durationMillis = if (isPlaying) 1900 else 5500, easing = FastOutSlowInEasing),
            RepeatMode.Restart
        ),
        label = "vizPhase"
    )

    SadaGlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(22.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val barCount = 34
                val gap = size.width / (barCount * 2f)
                val barW = (size.width - gap * (barCount - 1)) / barCount
                val centerY = size.height / 2f

                for (i in 0 until barCount) {
                    val norm = i.toFloat() / barCount
                    val wave1 = sin(phase * 2f + norm * 9f)
                    val wave2 = sin(-phase * 1.4f + norm * 14f)
                    val envelope = 1f - kotlin.math.abs(norm - 0.5f) * 1.15f
                    val amp = if (isPlaying) {
                        ((wave1 * 0.5f + wave2 * 0.5f + 1.1f) * 0.44f * envelope).coerceIn(0.08f, 0.92f)
                    } else {
                        (0.14f + 0.08f * envelope)
                    }
                    val barH = size.height * amp
                    val x = i * (barW + gap)
                    val barColor = when {
                        norm < 0.33f -> primary
                        norm < 0.66f -> secondary
                        else -> tertiary
                    }
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(barColor, barColor.copy(alpha = 0.45f))
                        ),
                        topLeft = Offset(x, centerY - barH / 2f),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }

            Text(
                text = track.formatBadge,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
private fun StageModeChip(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val bg = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(
                0.7.dp,
                if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun QuickActionIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}
