package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AudioTrack
import com.example.player.PlaybackState
import com.example.ui.components.SadaGlassCard
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackRow
import com.example.ui.i18n.LocalSadaStrings
import com.example.ui.theme.LocalDynamicPalette
import com.example.viewmodel.LibraryUiState
import java.util.Calendar

@Composable
fun ListenNowScreen(
    libraryState: LibraryUiState,
    playbackState: PlaybackState,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onRequestPermission: () -> Unit,
    onImportFiles: () -> Unit,
    onRescan: () -> Unit,
    onShuffleAll: () -> Unit,
    onPlayTracks: (List<AudioTrack>, Int) -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenTrackMenu: (AudioTrack) -> Unit
) {
    val strings = LocalSadaStrings.current
    val palette = LocalDynamicPalette.current

    val greeting = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> strings.listenNowGreetingMorning
        in 12..17 -> strings.listenNowGreetingAfternoon
        else -> strings.listenNowGreetingEvening
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 12.dp,
            bottom = bottomPadding + 18.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Apple Music Large Editorial Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.tabListenNow,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.primary
                    )
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = onImportFiles,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .testTag("listen_now_import")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = strings.pickAudioFiles,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = onRescan,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .testTag("listen_now_rescan")
                    ) {
                        if (libraryState.isScanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = strings.rescanLibrary,
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Permission or Empty State Hero
        if (!libraryState.hasAudioPermission && libraryState.allTracks.isEmpty()) {
            item {
                SadaGlassCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.linearGradient(listOf(palette.primary, palette.secondary))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LibraryMusic,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Text(
                            text = strings.grantPermissionTitle,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = strings.grantPermissionDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onRequestPermission,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                                modifier = Modifier.testTag("grant_audio_permission_button")
                            ) {
                                Text(strings.grantPermissionButton)
                            }
                            OutlinedButton(
                                onClick = onImportFiles,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.testTag("import_audio_button")
                            ) {
                                Text(strings.pickAudioFiles)
                            }
                        }
                    }
                }
            }
        } else if (libraryState.allTracks.isEmpty()) {
            item {
                SadaGlassCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = strings.emptyLibraryTitle,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = strings.emptyLibraryDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onImportFiles,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.testTag("empty_import_button")
                            ) {
                                Text(strings.pickAudioFiles)
                            }
                            OutlinedButton(
                                onClick = onRescan,
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text(strings.rescanLibrary)
                            }
                        }
                    }
                }
            }
        } else {
            // Editorial Spatial Hero Card
            item {
                val heroTrack = playbackState.currentTrack ?: libraryState.allTracks.first()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    palette.primary.copy(alpha = 0.88f),
                                    palette.secondary.copy(alpha = 0.82f),
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                            )
                        )
                        .clickable {
                            if (playbackState.currentTrack != null) onOpenNowPlaying()
                            else onShuffleAll()
                        }
                        .padding(20.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        TrackArtwork(
                            track = heroTrack,
                            cornerRadius = 20.dp,
                            modifier = Modifier.size(104.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = strings.heroSpatialTitle,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 2
                            )
                            Text(
                                text = "${libraryState.allTracks.size} ${strings.trackCountSuffix} • ${libraryState.albums.size} ${strings.albumCountSuffix}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Button(
                                onClick = onShuffleAll,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color(0xFF11131A)
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("hero_shuffle_all")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.playAllShuffle,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            // Recently Played Horizontal Shelf
            val recentList = libraryState.recentlyPlayed.ifEmpty { libraryState.allTracks.take(10) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (libraryState.recentlyPlayed.isNotEmpty()) strings.recentlyPlayed else strings.smartRecentlyAdded,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        itemsIndexed(recentList, key = { _, t -> "recent_${t.uriString}" }) { idx, track ->
                            Column(
                                modifier = Modifier
                                    .width(142.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onPlayTracks(recentList, idx) }
                            ) {
                                Box {
                                    TrackArtwork(
                                        track = track,
                                        cornerRadius = 18.dp,
                                        modifier = Modifier.size(142.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(8.dp)
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.62f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Play",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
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
                    }
                }
            }

            // Favorites Quick Row
            if (libraryState.favoriteTracks.isNotEmpty()) {
                item {
                    Text(
                        text = strings.favorites,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
                itemsIndexed(
                    libraryState.favoriteTracks.take(5),
                    key = { _, t -> "fav_${t.uriString}" }
                ) { idx, track ->
                    TrackRow(
                        track = track,
                        isCurrent = playbackState.currentTrack?.uriString == track.uriString,
                        isPlaying = playbackState.isPlaying,
                        onClick = { onPlayTracks(libraryState.favoriteTracks, idx) },
                        onMoreClick = { onOpenTrackMenu(track) }
                    )
                }
            }

            // Most Played / Top Rotation
            val heavyRotation = libraryState.mostPlayed.ifEmpty { libraryState.allTracks.take(8) }
            item {
                Text(
                    text = if (libraryState.mostPlayed.isNotEmpty()) strings.mostPlayed else strings.songs,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
            itemsIndexed(
                heavyRotation.take(10),
                key = { _, t -> "heavy_${t.uriString}" }
            ) { idx, track ->
                TrackRow(
                    track = track,
                    isCurrent = playbackState.currentTrack?.uriString == track.uriString,
                    isPlaying = playbackState.isPlaying,
                    onClick = { onPlayTracks(heavyRotation, idx) },
                    onMoreClick = { onOpenTrackMenu(track) }
                )
            }
        }
    }
}
