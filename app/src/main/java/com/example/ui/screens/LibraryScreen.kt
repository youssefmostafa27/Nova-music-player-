package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AudioTrack
import com.example.model.LibraryCategory
import com.example.model.SortOrder
import com.example.player.PlaybackState
import com.example.ui.components.SadaGlassCard
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackRow
import com.example.ui.i18n.LocalSadaStrings
import com.example.ui.theme.LocalDynamicPalette
import com.example.viewmodel.LibraryUiState

private sealed class LibraryCollectionDetail {
    data class AlbumDetail(val name: String, val subtitle: String, val tracks: List<AudioTrack>) : LibraryCollectionDetail()
    data class ArtistDetail(val name: String, val tracks: List<AudioTrack>) : LibraryCollectionDetail()
    data class FolderDetail(val name: String, val path: String, val tracks: List<AudioTrack>) : LibraryCollectionDetail()
}

@Composable
fun LibraryScreen(
    libraryState: LibraryUiState,
    playbackState: PlaybackState,
    bottomPadding: Dp,
    onSearchChange: (String) -> Unit,
    onSortChange: (SortOrder) -> Unit,
    onCategoryChange: (LibraryCategory) -> Unit,
    onPlayTracks: (List<AudioTrack>, Int) -> Unit,
    onOpenTrackMenu: (AudioTrack) -> Unit,
    onRequestPermission: () -> Unit,
    onImportFiles: () -> Unit
) {
    val strings = LocalSadaStrings.current
    val palette = LocalDynamicPalette.current
    var activeDetail by remember { mutableStateOf<LibraryCollectionDetail?>(null) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    if (activeDetail != null) {
        BackHandler { activeDetail = null }
        val detail = activeDetail!!
        val (title, subtitle, tracks) = when (detail) {
            is LibraryCollectionDetail.AlbumDetail -> Triple(detail.name, detail.subtitle, detail.tracks)
            is LibraryCollectionDetail.ArtistDetail -> Triple(detail.name, "${detail.tracks.size} ${strings.trackCountSuffix}", detail.tracks)
            is LibraryCollectionDetail.FolderDetail -> Triple(detail.name, detail.path, detail.tracks)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = bottomPadding + 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { activeDetail = null },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            item {
                SadaGlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TrackArtwork(
                            track = tracks.firstOrNull(),
                            cornerRadius = 20.dp,
                            modifier = Modifier.size(160.dp)
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 2
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                                Text(strings.songs)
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
                }
            }

            itemsIndexed(tracks, key = { _, t -> "detail_${t.uriString}" }) { idx, track ->
                TrackRow(
                    track = track,
                    isCurrent = playbackState.currentTrack?.uriString == track.uriString,
                    isPlaying = playbackState.isPlaying,
                    onClick = { onPlayTracks(tracks, idx) },
                    onMoreClick = { onOpenTrackMenu(track) }
                )
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.tabLibrary,
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold)
            )
            Box {
                IconButton(
                    onClick = { sortMenuExpanded = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .testTag("library_sort_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                        contentDescription = "Sort"
                    )
                }
                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { sortMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(strings.sortNewest) },
                        onClick = { onSortChange(SortOrder.DATE_ADDED_DESC); sortMenuExpanded = false }
                    )
                    DropdownMenuItem(
                        text = { Text(strings.sortTitle) },
                        onClick = { onSortChange(SortOrder.TITLE_ASC); sortMenuExpanded = false }
                    )
                    DropdownMenuItem(
                        text = { Text(strings.sortArtist) },
                        onClick = { onSortChange(SortOrder.ARTIST_ASC); sortMenuExpanded = false }
                    )
                    DropdownMenuItem(
                        text = { Text(strings.sortDuration) },
                        onClick = { onSortChange(SortOrder.DURATION_DESC); sortMenuExpanded = false }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Apple Music Style Search Field
        OutlinedTextField(
            value = libraryState.searchQuery,
            onValueChange = onSearchChange,
            placeholder = {
                Text(
                    text = strings.searchPlaceholder,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null)
            },
            trailingIcon = {
                if (libraryState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                focusedBorderColor = palette.primary,
                unfocusedBorderColor = Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("library_search_input")
        )

        Spacer(modifier = Modifier.height(12.dp))

        // HyperOS Segmented Category Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val cats = listOf(
                LibraryCategory.SONGS to strings.songs,
                LibraryCategory.ALBUMS to strings.albums,
                LibraryCategory.ARTISTS to strings.artists,
                LibraryCategory.FOLDERS to strings.folders
            )
            cats.forEach { (cat, label) ->
                val selected = libraryState.selectedCategory == cat
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (selected) palette.primary
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                        .clickable { onCategoryChange(cat) }
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                        .testTag("library_cat_${cat.name.lowercase()}")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (libraryState.allTracks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = bottomPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (libraryState.hasAudioPermission) strings.emptyLibraryTitle else strings.grantPermissionTitle,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!libraryState.hasAudioPermission) {
                            Button(onClick = onRequestPermission) { Text(strings.grantPermissionButton) }
                        }
                        OutlinedButton(onClick = onImportFiles) { Text(strings.pickAudioFiles) }
                    }
                }
            }
            return
        }

        when (libraryState.selectedCategory) {
            LibraryCategory.SONGS -> {
                if (libraryState.filteredTracks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = bottomPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.noResultsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = bottomPadding + 18.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        itemsIndexed(
                            libraryState.filteredTracks,
                            key = { _, t -> "song_${t.uriString}" }
                        ) { idx, track ->
                            TrackRow(
                                track = track,
                                isCurrent = playbackState.currentTrack?.uriString == track.uriString,
                                isPlaying = playbackState.isPlaying,
                                onClick = { onPlayTracks(libraryState.filteredTracks, idx) },
                                onMoreClick = { onOpenTrackMenu(track) }
                            )
                        }
                    }
                }
            }

            LibraryCategory.ALBUMS -> {
                val filteredAlbums = libraryState.albums.filter {
                    libraryState.searchQuery.isBlank() ||
                        it.name.contains(libraryState.searchQuery, true) ||
                        it.artist.contains(libraryState.searchQuery, true)
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 152.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomPadding + 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(filteredAlbums, key = { "${it.albumId}_${it.name}" }) { album ->
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    activeDetail = LibraryCollectionDetail.AlbumDetail(
                                        name = album.name,
                                        subtitle = album.artist.ifBlank { strings.unknownArtist },
                                        tracks = album.tracks
                                    )
                                }
                        ) {
                            TrackArtwork(
                                track = album.tracks.firstOrNull(),
                                cornerRadius = 18.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = album.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${album.artist.ifBlank { strings.unknownArtist }} • ${album.tracks.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            LibraryCategory.ARTISTS -> {
                val filteredArtists = libraryState.artists.filter {
                    libraryState.searchQuery.isBlank() || it.name.contains(libraryState.searchQuery, true)
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomPadding + 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredArtists, key = { it.name }) { artist ->
                        SadaGlassCard(
                            cornerRadius = 18.dp,
                            onClick = {
                                activeDetail = LibraryCollectionDetail.ArtistDetail(
                                    name = artist.name,
                                    tracks = artist.tracks
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .background(palette.secondary.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = palette.secondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = artist.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${artist.tracks.size} ${strings.trackCountSuffix} • ${artist.albumCount} ${strings.albumCountSuffix}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Album,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            LibraryCategory.FOLDERS -> {
                val filteredFolders = libraryState.folders.filter {
                    libraryState.searchQuery.isBlank() || it.name.contains(libraryState.searchQuery, true)
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomPadding + 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredFolders, key = { it.path }) { folder ->
                        SadaGlassCard(
                            cornerRadius = 18.dp,
                            onClick = {
                                activeDetail = LibraryCollectionDetail.FolderDetail(
                                    name = folder.name,
                                    path = folder.path,
                                    tracks = folder.tracks
                                )
                            },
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
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(palette.tertiary.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Folder,
                                        contentDescription = null,
                                        tint = palette.tertiary
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = folder.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = folder.path,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${folder.tracks.size}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
