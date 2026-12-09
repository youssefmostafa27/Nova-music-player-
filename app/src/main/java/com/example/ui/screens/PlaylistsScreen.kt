package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AudioTrack
import com.example.model.PlaylistModel
import com.example.player.PlaybackState
import com.example.ui.components.SadaGlassCard
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackRow
import com.example.ui.i18n.LocalSadaStrings
import com.example.ui.sheets.CreatePlaylistDialog
import com.example.ui.theme.LocalDynamicPalette
import com.example.ui.theme.SadaCrimson
import com.example.ui.theme.SadaCyan
import com.example.ui.theme.SadaViolet
import com.example.viewmodel.LibraryUiState

private sealed class PlaylistViewTarget {
    data class Smart(val title: String, val tracks: List<AudioTrack>) : PlaylistViewTarget()
    data class Custom(val playlistId: Long) : PlaylistViewTarget()
}

@Composable
fun PlaylistsScreen(
    libraryState: LibraryUiState,
    playbackState: PlaybackState,
    bottomPadding: Dp,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onPlayTracks: (List<AudioTrack>, Int) -> Unit,
    onOpenTrackMenu: (AudioTrack) -> Unit,
    onRemoveFromPlaylist: (Long, String) -> Unit
) {
    val strings = LocalSadaStrings.current
    val palette = LocalDynamicPalette.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedTarget by remember { mutableStateOf<PlaylistViewTarget?>(null) }

    if (selectedTarget != null) {
        BackHandler { selectedTarget = null }
        val target = selectedTarget!!
        val customPlaylist = (target as? PlaylistViewTarget.Custom)?.let { c ->
            libraryState.playlists.firstOrNull { it.id == c.playlistId }
        }
        val title = when (target) {
            is PlaylistViewTarget.Smart -> target.title
            is PlaylistViewTarget.Custom -> customPlaylist?.name ?: strings.playlists
        }
        val tracks = when (target) {
            is PlaylistViewTarget.Smart -> target.tracks
            is PlaylistViewTarget.Custom -> customPlaylist?.tracks ?: emptyList()
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = bottomPadding + 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(
                            onClick = { selectedTarget = null },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (target is PlaylistViewTarget.Custom && customPlaylist != null) {
                        IconButton(
                            onClick = {
                                onDeletePlaylist(customPlaylist.id)
                                selectedTarget = null
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = strings.delete,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            if (tracks.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { onPlayTracks(tracks, 0) },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("${tracks.size} ${strings.trackCountSuffix}")
                        }
                        OutlinedButton(
                            onClick = { onPlayTracks(tracks.shuffled(), 0) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.playAllShuffle)
                        }
                    }
                }
                itemsIndexed(tracks, key = { idx, t -> "pl_${t.uriString}_$idx" }) { idx, track ->
                    TrackRow(
                        track = track,
                        isCurrent = playbackState.currentTrack?.uriString == track.uriString,
                        isPlaying = playbackState.isPlaying,
                        onClick = { onPlayTracks(tracks, idx) },
                        onMoreClick = {
                            if (target is PlaylistViewTarget.Custom) {
                                onOpenTrackMenu(track)
                            } else {
                                onOpenTrackMenu(track)
                            }
                        }
                    )
                }
            } else {
                item {
                    SadaGlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = strings.emptyPlaylistDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = bottomPadding + 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.playlists,
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold)
                )
                Button(
                    onClick = { showCreateDialog = true },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                    modifier = Modifier.testTag("create_playlist_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.create)
                }
            }
        }

        // Smart Collections
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SmartPlaylistCard(
                    title = strings.smartFavorites,
                    countText = "${libraryState.favoriteTracks.size} ${strings.trackCountSuffix}",
                    icon = Icons.Rounded.Favorite,
                    colors = listOf(SadaCrimson, Color(0xFF9C1B4D)),
                    onClick = {
                        selectedTarget = PlaylistViewTarget.Smart(strings.smartFavorites, libraryState.favoriteTracks)
                    }
                )
                SmartPlaylistCard(
                    title = strings.smartMostPlayed,
                    countText = "${libraryState.mostPlayed.size} ${strings.trackCountSuffix}",
                    icon = Icons.Rounded.LocalFireDepartment,
                    colors = listOf(SadaViolet, Color(0xFF3E1C8A)),
                    onClick = {
                        selectedTarget = PlaylistViewTarget.Smart(strings.smartMostPlayed, libraryState.mostPlayed)
                    }
                )
                SmartPlaylistCard(
                    title = strings.smartRecentlyAdded,
                    countText = "${libraryState.allTracks.take(25).size} ${strings.trackCountSuffix}",
                    icon = Icons.Rounded.History,
                    colors = listOf(SadaCyan, Color(0xFF006B8F)),
                    onClick = {
                        selectedTarget = PlaylistViewTarget.Smart(
                            strings.smartRecentlyAdded,
                            libraryState.allTracks.sortedByDescending { it.dateAdded }.take(25)
                        )
                    }
                )
            }
        }

        if (libraryState.playlists.isNotEmpty()) {
            item {
                Text(
                    text = strings.tabPlaylists,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            items(libraryState.playlists, key = { it.id }) { pl ->
                CustomPlaylistCard(
                    playlist = pl,
                    trackCountSuffix = strings.trackCountSuffix,
                    onClick = { selectedTarget = PlaylistViewTarget.Custom(pl.id) }
                )
            }
        }
    }

    if (showCreateDialog) {
        CreatePlaylistDialog(
            onConfirm = { name ->
                onCreatePlaylist(name)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }
}

@Composable
private fun SmartPlaylistCard(
    title: String,
    countText: String,
    icon: ImageVector,
    colors: List<Color>,
    onClick: () -> Unit
) {
    SadaGlassCard(
        cornerRadius = 22.dp,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(colors)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = countText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CustomPlaylistCard(
    playlist: PlaylistModel,
    trackCountSuffix: String,
    onClick: () -> Unit
) {
    SadaGlassCard(
        cornerRadius = 20.dp,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (playlist.tracks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QueueMusic,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                TrackArtwork(
                    track = playlist.tracks.first(),
                    cornerRadius = 14.dp,
                    modifier = Modifier.size(56.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${playlist.tracks.size} $trackCountSuffix",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
