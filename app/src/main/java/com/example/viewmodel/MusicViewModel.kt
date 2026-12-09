package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.FavoriteTrackEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackEntity
import com.example.data.local.SadaDatabase
import com.example.data.local.TrackStatsEntity
import com.example.data.media.LocalMusicScanner
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.preferences.UserSettings
import com.example.model.AlbumItem
import com.example.model.ArtistItem
import com.example.model.AudioTrack
import com.example.model.DetailedTrackMetadata
import com.example.model.EqualizerPreset
import com.example.model.FolderItem
import com.example.model.LibraryCategory
import com.example.model.MainTab
import com.example.model.PlaylistModel
import com.example.model.RepeatModeOption
import com.example.model.SortOrder
import com.example.player.AudioFxManager
import com.example.player.AudioFxState
import com.example.player.PlaybackController
import com.example.player.PlaybackState
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DynamicArtworkPalette
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LibraryUiState(
    val allTracks: List<AudioTrack> = emptyList(),
    val filteredTracks: List<AudioTrack> = emptyList(),
    val albums: List<AlbumItem> = emptyList(),
    val artists: List<ArtistItem> = emptyList(),
    val folders: List<FolderItem> = emptyList(),
    val recentlyPlayed: List<AudioTrack> = emptyList(),
    val mostPlayed: List<AudioTrack> = emptyList(),
    val favoriteTracks: List<AudioTrack> = emptyList(),
    val favoriteUris: Set<String> = emptySet(),
    val playlists: List<PlaylistModel> = emptyList(),
    val isScanning: Boolean = false,
    val hasAudioPermission: Boolean = false,
    val searchQuery: String = "",
    val sortOrder: SortOrder = SortOrder.DATE_ADDED_DESC,
    val selectedCategory: LibraryCategory = LibraryCategory.SONGS
)

class MusicViewModel(application: Application) : AndroidViewModel(application) {

    private val database = SadaDatabase.getInstance(application)
    private val dao = database.sadaDao()
    private val prefsRepo = UserPreferencesRepository(application)
    private val scanner = LocalMusicScanner(application)

    private val _selectedTab = MutableStateFlow(MainTab.LISTEN_NOW)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _mediaStoreTracks = MutableStateFlow<List<AudioTrack>>(emptyList())
    private val _isScanning = MutableStateFlow(false)
    private val _hasPermission = MutableStateFlow(false)
    private val _searchQuery = MutableStateFlow("")
    private val _sortOrder = MutableStateFlow(SortOrder.DATE_ADDED_DESC)
    private val _libraryCategory = MutableStateFlow(LibraryCategory.SONGS)

    private val _dynamicPalette = MutableStateFlow(DynamicArtworkPalette())
    val dynamicPalette: StateFlow<DynamicArtworkPalette> = _dynamicPalette.asStateFlow()

    private val _currentTrackDetails = MutableStateFlow(DetailedTrackMetadata())
    val currentTrackDetails: StateFlow<DetailedTrackMetadata> = _currentTrackDetails.asStateFlow()

    private var lastPaletteTrackUri: String? = null

    val userSettings: StateFlow<UserSettings> = prefsRepo.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UserSettings()
    )

    val audioFxState: StateFlow<AudioFxState> = AudioFxManager.state

    val playbackController = PlaybackController(
        context = application,
        scope = viewModelScope,
        onTrackStarted = { track -> recordTrackPlay(track) },
        onSavePlaybackPosition = { uri, pos ->
            viewModelScope.launch { prefsRepo.saveLastPlayback(uri, pos) }
        }
    )

    val playbackState: StateFlow<PlaybackState> = playbackController.playbackState

    private val baseTracksFlow = combine(
        _mediaStoreTracks,
        dao.observeImportedTracks()
    ) { deviceTracks, importedEntities ->
        val importedTracks = importedEntities.map { entity ->
            AudioTrack(
                id = entity.uriString.hashCode().toLong(),
                uri = Uri.parse(entity.uriString),
                title = entity.title,
                artist = entity.artist,
                album = entity.album,
                albumId = 0L,
                durationMs = entity.durationMs,
                albumArtUri = null,
                folderName = "Imported",
                folderPath = "Imported",
                dateAdded = entity.addedAt / 1000L,
                sizeBytes = entity.sizeBytes,
                mimeType = entity.mimeType,
                trackNumber = 0,
                year = 0,
                isLossless = entity.mimeType.contains("flac", true) || entity.mimeType.contains("wav", true),
                isImported = true
            )
        }
        (deviceTracks + importedTracks).distinctBy { it.uriString }
    }

    val libraryState: StateFlow<LibraryUiState> = combine(
        baseTracksFlow,
        dao.observeFavorites(),
        dao.observeTrackStats(),
        dao.observePlaylists(),
        dao.observeAllPlaylistTracks(),
        _searchQuery,
        _sortOrder,
        _libraryCategory,
        _isScanning,
        _hasPermission
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val tracks = values[0] as List<AudioTrack>
        @Suppress("UNCHECKED_CAST")
        val favorites = values[1] as List<FavoriteTrackEntity>
        @Suppress("UNCHECKED_CAST")
        val stats = values[2] as List<TrackStatsEntity>
        @Suppress("UNCHECKED_CAST")
        val playlistEntities = values[3] as List<PlaylistEntity>
        @Suppress("UNCHECKED_CAST")
        val playlistTracks = values[4] as List<PlaylistTrackEntity>
        val query = values[5] as String
        val sort = values[6] as SortOrder
        val category = values[7] as LibraryCategory
        val scanning = values[8] as Boolean
        val hasPerm = values[9] as Boolean

        val trackMap = tracks.associateBy { it.uriString }
        val favSet = favorites.map { it.trackUri }.toSet()
        val favTracks = favorites.mapNotNull { trackMap[it.trackUri] }

        val recentTracks = stats
            .filter { it.lastPlayedAt > 0L }
            .sortedByDescending { it.lastPlayedAt }
            .mapNotNull { trackMap[it.trackUri] }

        val mostPlayedTracks = stats
            .filter { it.playCount > 0 }
            .sortedByDescending { it.playCount }
            .mapNotNull { trackMap[it.trackUri] }

        val playlists = playlistEntities.map { pl ->
            val plTrackList = playlistTracks
                .filter { it.playlistId == pl.id }
                .mapNotNull { trackMap[it.trackUri] }
            PlaylistModel(
                id = pl.id,
                name = pl.name,
                tracks = plTrackList,
                createdAt = pl.createdAt
            )
        }

        val sorted = when (sort) {
            SortOrder.DATE_ADDED_DESC -> tracks.sortedByDescending { it.dateAdded }
            SortOrder.TITLE_ASC -> tracks.sortedBy { it.title.lowercase() }
            SortOrder.ARTIST_ASC -> tracks.sortedBy { it.artist.lowercase() }
            SortOrder.DURATION_DESC -> tracks.sortedByDescending { it.durationMs }
        }

        val filtered = if (query.isBlank()) {
            sorted
        } else {
            val q = query.trim().lowercase()
            sorted.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q) ||
                    it.folderName.lowercase().contains(q)
            }
        }

        val albums = tracks
            .groupBy { if (it.album.isNotBlank()) it.album else "Singles" }
            .map { (albumName, albumTracks) ->
                val sortedAlbumTracks = albumTracks.sortedBy { it.trackNumber }
                val first = sortedAlbumTracks.first()
                AlbumItem(
                    albumId = first.albumId,
                    name = albumName,
                    artist = first.artist,
                    artUri = first.albumArtUri,
                    tracks = sortedAlbumTracks,
                    year = first.year
                )
            }
            .sortedBy { it.name.lowercase() }

        val artists = tracks
            .groupBy { if (it.artist.isNotBlank()) it.artist else "Unknown Artist" }
            .map { (artistName, artistTracks) ->
                ArtistItem(
                    name = artistName,
                    tracks = artistTracks,
                    albumCount = artistTracks.map { it.album }.distinct().size,
                    artUri = artistTracks.firstOrNull { it.albumArtUri != null }?.albumArtUri
                )
            }
            .sortedBy { it.name.lowercase() }

        val folders = tracks
            .groupBy { it.folderPath.ifBlank { "Music" } }
            .map { (path, folderTracks) ->
                FolderItem(
                    name = folderTracks.first().folderName,
                    path = path,
                    tracks = folderTracks
                )
            }
            .sortedBy { it.name.lowercase() }

        LibraryUiState(
            allTracks = tracks,
            filteredTracks = filtered,
            albums = albums,
            artists = artists,
            folders = folders,
            recentlyPlayed = recentTracks,
            mostPlayed = mostPlayedTracks,
            favoriteTracks = favTracks,
            favoriteUris = favSet,
            playlists = playlists,
            isScanning = scanning,
            hasAudioPermission = hasPerm,
            searchQuery = query,
            sortOrder = sort,
            selectedCategory = category
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryUiState())

    init {
        playbackController.connect()
        viewModelScope.launch {
            val saved = prefsRepo.settings.first()
            AudioFxManager.loadSavedSettings(
                enabled = saved.equalizerEnabled,
                preset = saved.equalizerPreset,
                customBandsMb = saved.customBandsMb,
                bassBoostStrength = saved.bassBoostStrength,
                virtualizerStrength = saved.virtualizerStrength
            )
            playbackController.setShuffle(saved.shuffleEnabled)
            playbackController.setRepeatMode(saved.repeatMode)
            playbackController.setPlaybackSpeed(saved.playbackSpeed)
        }
        viewModelScope.launch {
            baseTracksFlow.collect { tracks ->
                playbackController.updateCatalog(tracks)
                val saved = prefsRepo.settings.first()
                if (tracks.isNotEmpty() && playbackState.value.currentTrack == null) {
                    val last = saved.lastTrackUri?.let { uri -> tracks.firstOrNull { it.uriString == uri } }
                    if (last != null) {
                        playbackController.restoreTrackIfIdle(last, tracks, saved.lastPositionMs)
                    }
                }
            }
        }
        viewModelScope.launch {
            playbackState.collect { state ->
                val track = state.currentTrack
                if (track != null && track.uriString != lastPaletteTrackUri) {
                    lastPaletteTrackUri = track.uriString
                    _dynamicPalette.value = scanner.extractDynamicPalette(track)
                    _currentTrackDetails.value = scanner.extractDetailedMetadata(track)
                }
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
    }

    fun onPermissionUpdated(granted: Boolean) {
        _hasPermission.value = granted
        if (granted) {
            rescanDeviceAudio()
        }
    }

    fun rescanDeviceAudio() {
        viewModelScope.launch {
            _isScanning.value = true
            val found = scanner.scanDeviceAudio()
            _mediaStoreTracks.value = found
            _isScanning.value = false
        }
    }

    fun importAudioUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isScanning.value = true
            val imported = scanner.inspectImportedUris(uris)
            if (imported.isNotEmpty()) {
                dao.insertImportedTracks(imported)
            }
            _isScanning.value = false
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSortOrder(order: SortOrder) {
        _sortOrder.value = order
    }

    fun updateLibraryCategory(category: LibraryCategory) {
        _libraryCategory.value = category
    }

    fun playTracks(tracks: List<AudioTrack>, startIndex: Int = 0) {
        playbackController.playQueue(tracks, startIndex)
    }

    fun shuffleAll() {
        val tracks = libraryState.value.allTracks
        if (tracks.isEmpty()) return
        setShuffleEnabled(true)
        val shuffled = tracks.shuffled()
        playbackController.playQueue(shuffled, 0)
    }

    fun toggleFavorite(track: AudioTrack) {
        viewModelScope.launch {
            val isFav = libraryState.value.favoriteUris.contains(track.uriString)
            if (isFav) {
                dao.removeFavorite(track.uriString)
            } else {
                dao.addFavorite(FavoriteTrackEntity(track.uriString))
            }
        }
    }

    fun createPlaylist(name: String, initialTrack: AudioTrack? = null) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val id = dao.insertPlaylist(PlaylistEntity(name = trimmed))
            if (initialTrack != null) {
                dao.addTrackToPlaylist(
                    PlaylistTrackEntity(
                        playlistId = id,
                        trackUri = initialTrack.uriString,
                        position = 0
                    )
                )
            }
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            dao.clearPlaylistTracks(playlistId)
            dao.deletePlaylist(playlistId)
        }
    }

    fun addTrackToPlaylist(playlistId: Long, track: AudioTrack) {
        viewModelScope.launch {
            val existingCount = libraryState.value.playlists
                .firstOrNull { it.id == playlistId }?.tracks?.size ?: 0
            dao.addTrackToPlaylist(
                PlaylistTrackEntity(
                    playlistId = playlistId,
                    trackUri = track.uriString,
                    position = existingCount
                )
            )
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackUri: String) {
        viewModelScope.launch {
            dao.removeTrackFromPlaylist(playlistId, trackUri)
        }
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch { prefsRepo.setTheme(theme) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefsRepo.setLanguage(language) }
    }

    fun setShuffleEnabled(enabled: Boolean) {
        playbackController.setShuffle(enabled)
        viewModelScope.launch { prefsRepo.setShuffle(enabled) }
    }

    fun cycleRepeatMode() {
        val next = when (playbackState.value.repeatMode) {
            RepeatModeOption.OFF -> RepeatModeOption.ALL
            RepeatModeOption.ALL -> RepeatModeOption.ONE
            RepeatModeOption.ONE -> RepeatModeOption.OFF
        }
        playbackController.setRepeatMode(next)
        viewModelScope.launch { prefsRepo.setRepeatMode(next) }
    }

    fun setPlaybackSpeed(speed: Float) {
        playbackController.setPlaybackSpeed(speed)
        viewModelScope.launch { prefsRepo.setPlaybackSpeed(speed) }
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        AudioFxManager.setEnabled(enabled)
        viewModelScope.launch { prefsRepo.setEqualizerEnabled(enabled) }
    }

    fun selectEqPreset(preset: EqualizerPreset) {
        AudioFxManager.applyPreset(preset, userSettings.value.customBandsMb)
        viewModelScope.launch { prefsRepo.setEqualizerPreset(preset) }
    }

    fun updateEqBand(bandIndex: Int, levelMb: Int) {
        AudioFxManager.setBandLevel(bandIndex, levelMb)
        val levels = AudioFxManager.state.value.bands.map { it.levelMb }
        viewModelScope.launch { prefsRepo.setCustomBands(levels) }
    }

    fun setBassBoost(strength: Int) {
        AudioFxManager.setBassBoost(strength)
        viewModelScope.launch { prefsRepo.setBassBoost(strength) }
    }

    fun setVirtualizer(strength: Int) {
        AudioFxManager.setVirtualizer(strength)
        viewModelScope.launch { prefsRepo.setVirtualizer(strength) }
    }

    private fun recordTrackPlay(track: AudioTrack) {
        viewModelScope.launch {
            val prev = dao.getTrackStats(track.uriString)
            dao.upsertTrackStats(
                TrackStatsEntity(
                    trackUri = track.uriString,
                    playCount = (prev?.playCount ?: 0) + 1,
                    lastPlayedAt = System.currentTimeMillis()
                )
            )
            prefsRepo.saveLastPlayback(track.uriString, 0L)
        }
    }

    override fun onCleared() {
        playbackController.release()
        super.onCleared()
    }
}
