package com.example.ui.sheets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AudioTrack
import com.example.model.EqualizerPreset
import com.example.model.PlaylistModel
import com.example.player.AudioFxState
import com.example.player.PlaybackState
import com.example.ui.components.AudioSpectrumBars
import com.example.ui.components.SadaGlassCard
import com.example.ui.components.TrackArtwork
import com.example.ui.components.formatSizeBytes
import com.example.ui.components.formatTimeMs
import com.example.ui.i18n.LocalSadaStrings
import com.example.ui.i18n.SadaStrings
import com.example.ui.theme.LocalDynamicPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerBottomSheet(
    audioFxState: AudioFxState,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqualizerPreset) -> Unit,
    onBandLevelChange: (Int, Int) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalSadaStrings.current
    val palette = LocalDynamicPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = strings.equalizer,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = strings.eqEnabledLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = audioFxState.enabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.testTag("eq_master_switch")
                )
            }

            // Preset chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EqualizerPreset.entries.forEach { preset ->
                    val selected = audioFxState.preset == preset
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectPreset(preset) },
                        label = { Text(presetLabel(preset, strings)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.primary.copy(alpha = 0.22f),
                            selectedLabelColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
            }

            // Live EQ Response Curve Canvas
            SadaGlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    val minMb = audioFxState.minLevelMb.toFloat()
                    val maxMb = audioFxState.maxLevelMb.toFloat().coerceAtLeast(minMb + 1f)
                    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                    ) {
                        val midY = size.height / 2f
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, midY),
                            end = Offset(size.width, midY),
                            strokeWidth = 1.5f
                        )
                        val bands = audioFxState.bands
                        if (bands.isNotEmpty()) {
                            val stepX = size.width / (bands.size - 1).coerceAtLeast(1)
                            val path = Path()
                            bands.forEachIndexed { idx, band ->
                                val norm = ((band.levelMb - minMb) / (maxMb - minMb)).coerceIn(0f, 1f)
                                val x = idx * stepX
                                val y = size.height * (1f - norm)
                                if (idx == 0) path.moveTo(x, y) else {
                                    val prevNorm = ((bands[idx - 1].levelMb - minMb) / (maxMb - minMb)).coerceIn(0f, 1f)
                                    val prevX = (idx - 1) * stepX
                                    val prevY = size.height * (1f - prevNorm)
                                    val midX = (prevX + x) / 2f
                                    path.cubicTo(midX, prevY, midX, y, x, y)
                                }
                            }
                            drawPath(
                                path = path,
                                brush = Brush.horizontalGradient(listOf(palette.primary, palette.secondary, palette.tertiary)),
                                style = Stroke(width = 6f, cap = StrokeCap.Round)
                            )
                            bands.forEachIndexed { idx, band ->
                                val norm = ((band.levelMb - minMb) / (maxMb - minMb)).coerceIn(0f, 1f)
                                val x = idx * stepX
                                val y = size.height * (1f - norm)
                                drawCircle(
                                    color = palette.primary,
                                    radius = 8f,
                                    center = Offset(x, y)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // 5-band sliders
                    audioFxState.bands.forEach { band ->
                        val db = band.levelMb / 100f
                        val freqLabel = if (band.centerFreqHz >= 1000) {
                            "${band.centerFreqHz / 1000} kHz"
                        } else {
                            "${band.centerFreqHz} Hz"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = freqLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(62.dp)
                            )
                            Slider(
                                value = band.levelMb.toFloat(),
                                onValueChange = { onBandLevelChange(band.index, it.toInt()) },
                                valueRange = audioFxState.minLevelMb.toFloat()..audioFxState.maxLevelMb.toFloat(),
                                enabled = audioFxState.enabled,
                                colors = SliderDefaults.colors(
                                    thumbColor = palette.primary,
                                    activeTrackColor = palette.primary
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = String.format("%+.1fdB", db),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.width(56.dp)
                            )
                        }
                    }
                }
            }

            // Bass Boost & Spatial Surround
            SadaGlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EffectSliderRow(
                        title = strings.bassBoost,
                        value = audioFxState.bassBoostStrength,
                        enabled = audioFxState.enabled,
                        accent = palette.primary,
                        onValueChange = onBassBoostChange
                    )
                    EffectSliderRow(
                        title = strings.spatialSurround,
                        value = audioFxState.virtualizerStrength,
                        enabled = audioFxState.enabled,
                        accent = palette.secondary,
                        onValueChange = onVirtualizerChange
                    )
                }
            }
        }
    }
}

@Composable
private fun EffectSliderRow(
    title: String,
    value: Int,
    enabled: Boolean,
    accent: Color,
    onValueChange: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${(value / 10)}%",
                style = MaterialTheme.typography.labelMedium,
                color = accent
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt()) },
            valueRange = 0f..1000f,
            enabled = enabled,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueBottomSheet(
    playbackState: PlaybackState,
    onJumpToIndex: (Int) -> Unit,
    onRemoveIndex: (Int) -> Unit,
    onClearUpcoming: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalSadaStrings.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.upNext,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                )
                if (playbackState.queue.size > 1) {
                    TextButton(onClick = onClearUpcoming) {
                        Text(strings.clearQueue)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (playbackState.queue.isEmpty()) {
                Text(
                    text = strings.queueEmptyDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(playbackState.queue, key = { idx, t -> "${t.uriString}_$idx" }) { idx, item ->
                        val isCur = idx == playbackState.currentIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isCur) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    else Color.Transparent
                                )
                                .clickable { onJumpToIndex(idx) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrackArtwork(track = item, cornerRadius = 10.dp, modifier = Modifier.size(44.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isCur) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.artist.ifBlank { strings.unknownArtist },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isCur) {
                                AudioSpectrumBars(isPlaying = playbackState.isPlaying)
                            } else {
                                IconButton(onClick = { onRemoveIndex(idx) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.delete,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerAndSpeedSheet(
    playbackState: PlaybackState,
    onSetTimerMinutes: (Int?) -> Unit,
    onSetEndOfTrack: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalSadaStrings.current
    val speeds = listOf(0.75f, 0.9f, 1.0f, 1.15f, 1.25f, 1.5f, 2.0f)
    val timerOptions = listOf(15, 30, 45, 60, 90)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = strings.sleepTimer,
                style = MaterialTheme.typography.titleLarge
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = playbackState.sleepTimerRemainingMs == null && !playbackState.sleepTimerEndOfTrack,
                    onClick = { onSetTimerMinutes(null) },
                    label = { Text(strings.timerOff) }
                )
                FilterChip(
                    selected = playbackState.sleepTimerEndOfTrack,
                    onClick = onSetEndOfTrack,
                    label = { Text(strings.timerEndOfTrack) }
                )
                timerOptions.forEach { mins ->
                    FilterChip(
                        selected = false,
                        onClick = { onSetTimerMinutes(mins) },
                        label = { Text("$mins ${strings.timerMinutesSuffix}") }
                    )
                }
            }

            playbackState.sleepTimerRemainingMs?.let { rem ->
                Text(
                    text = "${strings.sleepTimer}: ${formatTimeMs(rem)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = strings.playbackSpeed,
                style = MaterialTheme.typography.titleLarge
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                speeds.forEach { spd ->
                    FilterChip(
                        selected = kotlin.math.abs(playbackState.playbackSpeed - spd) < 0.02f,
                        onClick = { onSetSpeed(spd) },
                        label = { Text("${spd}x") }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackOptionsBottomSheet(
    track: AudioTrack,
    isFavorite: Boolean,
    playlists: List<PlaylistModel>,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: (Long) -> Unit,
    onCreatePlaylistWithTrack: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalSadaStrings.current
    var showPlaylists by remember { mutableStateOf(false) }
    var showNewPlaylistDialog by remember { mutableStateOf(false) }
    var showDetailsDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 10.dp)
            ) {
                TrackArtwork(track = track, cornerRadius = 12.dp, modifier = Modifier.size(50.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist.ifBlank { strings.unknownArtist },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (!showPlaylists) {
                SheetActionItem(Icons.AutoMirrored.Rounded.PlaylistPlay, strings.playNext) {
                    onPlayNext()
                    onDismiss()
                }
                SheetActionItem(Icons.AutoMirrored.Rounded.QueueMusic, strings.addToQueue) {
                    onAddToQueue()
                    onDismiss()
                }
                SheetActionItem(
                    if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    strings.favorites
                ) {
                    onToggleFavorite()
                    onDismiss()
                }
                SheetActionItem(Icons.AutoMirrored.Rounded.PlaylistAdd, strings.addToPlaylist) {
                    showPlaylists = true
                }
                SheetActionItem(Icons.Rounded.Info, strings.trackDetails) {
                    showDetailsDialog = true
                }
            } else {
                SheetActionItem(Icons.Rounded.Add, strings.createPlaylist) {
                    showNewPlaylistDialog = true
                }
                playlists.forEach { pl ->
                    SheetActionItem(Icons.Rounded.MusicNote, "${pl.name} (${pl.tracks.size})") {
                        onAddToPlaylist(pl.id)
                        onDismiss()
                    }
                }
            }
        }
    }

    if (showNewPlaylistDialog) {
        CreatePlaylistDialog(
            onConfirm = { name ->
                onCreatePlaylistWithTrack(name)
                showNewPlaylistDialog = false
                onDismiss()
            },
            onDismiss = { showNewPlaylistDialog = false }
        )
    }

    if (showDetailsDialog) {
        AlertDialog(
            onDismissRequest = { showDetailsDialog = false },
            title = { Text(strings.trackDetails) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${strings.formatLabel}: ${track.formatBadge} (${track.mimeType})")
                    Text("${strings.sizeLabel}: ${formatSizeBytes(track.sizeBytes)}")
                    Text("${strings.folderLabel}: ${track.folderPath}")
                    Text("${strings.sortDuration}: ${formatTimeMs(track.durationMs)}")
                }
            },
            confirmButton = {
                TextButton(onClick = { showDetailsDialog = false }) { Text("OK") }
            }
        )
    }
}

@Composable
private fun SheetActionItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun CreatePlaylistDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalSadaStrings.current
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.createPlaylist) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text(strings.playlistNameHint) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_playlist_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("create_playlist_confirm")
            ) {
                Text(strings.create)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

fun presetLabel(preset: EqualizerPreset, strings: SadaStrings): String = when (preset) {
    EqualizerPreset.FLAT -> strings.audioPresetFlat
    EqualizerPreset.BASS_BOOST -> strings.audioPresetBassBoost
    EqualizerPreset.APPLE_LOUNGE -> strings.audioPresetAppleLounge
    EqualizerPreset.HYPER_BASS -> strings.audioPresetHyperBass
    EqualizerPreset.VOCAL_CLARITY -> strings.audioPresetVocal
    EqualizerPreset.ELECTRONIC -> strings.audioPresetElectronic
    EqualizerPreset.ACOUSTIC -> strings.audioPresetAcoustic
    EqualizerPreset.LATE_NIGHT -> strings.audioPresetLateNight
    EqualizerPreset.CUSTOM -> strings.audioPresetCustom
}
