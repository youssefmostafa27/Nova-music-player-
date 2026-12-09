package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AudioTrack
import com.example.model.MainTab
import com.example.ui.components.AnimatedMeshBackground
import com.example.ui.components.MiniPlayerBar
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.EnglishStrings
import com.example.ui.i18n.LocalSadaStrings
import com.example.ui.player.NowPlayingSheet
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ListenNowScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.StudioSettingsScreen
import com.example.ui.sheets.EqualizerBottomSheet
import com.example.ui.sheets.QueueBottomSheet
import com.example.ui.sheets.SleepTimerAndSpeedSheet
import com.example.ui.sheets.TrackOptionsBottomSheet
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SadaTheme
import com.example.viewmodel.MusicViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SadaRootApp()
        }
    }
}

@Composable
fun SadaRootApp(viewModel: MusicViewModel = viewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val userSettings by viewModel.userSettings.collectAsStateWithLifecycle()
    val dynamicPalette by viewModel.dynamicPalette.collectAsStateWithLifecycle()
    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val audioFxState by viewModel.audioFxState.collectAsStateWithLifecycle()
    val currentTrackDetails by viewModel.currentTrackDetails.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()

    val strings = if (userSettings.language == AppLanguage.ARABIC) ArabicStrings else EnglishStrings

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* optional notification permission */ }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onPermissionUpdated(granted)
        if (granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val notifGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!notifGranted) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val importFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
            viewModel.importAudioUris(uris)
            scope.launch {
                snackbarHostState.showSnackbar(strings.tracksImportedMessage)
            }
        }
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        viewModel.onPermissionUpdated(granted)
        if (!granted) {
            audioPermissionLauncher.launch(audioPermission)
        }
    }

    var showNowPlaying by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var menuTrack by remember { mutableStateOf<AudioTrack?>(null) }

    CompositionLocalProvider(LocalSadaStrings provides strings) {
        SadaTheme(
            themePreference = userSettings.themePreference,
            language = userSettings.language,
            dynamicPalette = dynamicPalette
        ) {
            val isDark = LocalIsDarkTheme.current
            val hasMiniPlayer = playbackState.currentTrack != null
            val contentBottomPadding = if (hasMiniPlayer) 156.dp else 88.dp

            Box(modifier = Modifier.fillMaxSize()) {
                AnimatedMeshBackground(
                    palette = dynamicPalette,
                    isPlaying = playbackState.isPlaying,
                    intensity = 0.42f
                )

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.padding(bottom = contentBottomPadding)
                        )
                    }
                ) { _ ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                    ) {
                        when (selectedTab) {
                            MainTab.LISTEN_NOW -> ListenNowScreen(
                                libraryState = libraryState,
                                playbackState = playbackState,
                                bottomPadding = contentBottomPadding,
                                onRequestPermission = { audioPermissionLauncher.launch(audioPermission) },
                                onImportFiles = { importFilesLauncher.launch(arrayOf("audio/*")) },
                                onRescan = { viewModel.rescanDeviceAudio() },
                                onShuffleAll = { viewModel.shuffleAll() },
                                onPlayTracks = { tracks, idx -> viewModel.playTracks(tracks, idx) },
                                onOpenNowPlaying = { showNowPlaying = true },
                                onOpenTrackMenu = { menuTrack = it }
                            )

                            MainTab.LIBRARY -> LibraryScreen(
                                libraryState = libraryState,
                                playbackState = playbackState,
                                bottomPadding = contentBottomPadding,
                                onSearchChange = { viewModel.updateSearchQuery(it) },
                                onSortChange = { viewModel.updateSortOrder(it) },
                                onCategoryChange = { viewModel.updateLibraryCategory(it) },
                                onPlayTracks = { tracks, idx -> viewModel.playTracks(tracks, idx) },
                                onOpenTrackMenu = { menuTrack = it },
                                onRequestPermission = { audioPermissionLauncher.launch(audioPermission) },
                                onImportFiles = { importFilesLauncher.launch(arrayOf("audio/*")) }
                            )

                            MainTab.PLAYLISTS -> PlaylistsScreen(
                                libraryState = libraryState,
                                playbackState = playbackState,
                                bottomPadding = contentBottomPadding,
                                onCreatePlaylist = { viewModel.createPlaylist(it) },
                                onDeletePlaylist = { viewModel.deletePlaylist(it) },
                                onPlayTracks = { tracks, idx -> viewModel.playTracks(tracks, idx) },
                                onOpenTrackMenu = { menuTrack = it },
                                onRemoveFromPlaylist = { plId, uri -> viewModel.removeTrackFromPlaylist(plId, uri) }
                            )

                            MainTab.STUDIO -> StudioSettingsScreen(
                                userSettings = userSettings,
                                audioFxState = audioFxState,
                                libraryState = libraryState,
                                bottomPadding = contentBottomPadding,
                                onSelectTheme = { viewModel.setThemePreference(it) },
                                onSelectLanguage = { viewModel.setLanguage(it) },
                                onOpenEqualizer = { showEqualizerSheet = true },
                                onOpenSleepTimer = { showSleepTimerSheet = true },
                                onRescan = { viewModel.rescanDeviceAudio() },
                                onImportFiles = { importFilesLauncher.launch(arrayOf("audio/*")) }
                            )
                        }

                        // Bottom Floating MiniPlayer + Frosted Glass Bottom Navigation
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                        ) {
                            AnimatedVisibility(
                                visible = hasMiniPlayer,
                                enter = slideInVertically { it } + fadeIn(),
                                exit = slideOutVertically { it } + fadeOut()
                            ) {
                                MiniPlayerBar(
                                    playbackState = playbackState,
                                    isFavorite = playbackState.currentTrack?.let {
                                        libraryState.favoriteUris.contains(it.uriString)
                                    } ?: false,
                                    onExpand = { showNowPlaying = true },
                                    onTogglePlayPause = { viewModel.playbackController.togglePlayPause() },
                                    onNext = { viewModel.playbackController.skipToNext() },
                                    onPrevious = { viewModel.playbackController.skipToPrevious() },
                                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }

                            val navBg = MaterialTheme.colorScheme.surface.copy(
                                alpha = if (isDark) 0.88f else 0.94f
                            )
                            NavigationBar(
                                containerColor = navBg,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets(0, 0, 0, 0),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Transparent,
                                                MaterialTheme.colorScheme.background.copy(alpha = 0.9f)
                                            )
                                        )
                                    )
                                    .border(
                                        width = 0.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                                    )
                                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                                    .navigationBarsPadding()
                            ) {
                                val navItems = listOf(
                                    Triple(MainTab.LISTEN_NOW, strings.tabListenNow, Icons.Rounded.Home to Icons.Outlined.Home),
                                    Triple(MainTab.LIBRARY, strings.tabLibrary, Icons.Rounded.LibraryMusic to Icons.Outlined.LibraryMusic),
                                    Triple(MainTab.PLAYLISTS, strings.tabPlaylists, Icons.Rounded.QueueMusic to Icons.Outlined.QueueMusic),
                                    Triple(MainTab.STUDIO, strings.tabSettings, Icons.Rounded.Equalizer to Icons.Outlined.Equalizer)
                                )
                                navItems.forEach { (tab, label, icons) ->
                                    val selected = selectedTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) icons.first else icons.second,
                                                contentDescription = label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = dynamicPalette.primary,
                                            selectedTextColor = dynamicPalette.primary,
                                            indicatorColor = dynamicPalette.primary.copy(alpha = 0.16f),
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }

                // Full-screen Now Playing Sheet
                AnimatedVisibility(
                    visible = showNowPlaying && playbackState.currentTrack != null,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut()
                ) {
                    NowPlayingSheet(
                        playbackState = playbackState,
                        trackDetails = currentTrackDetails,
                        isFavorite = playbackState.currentTrack?.let {
                            libraryState.favoriteUris.contains(it.uriString)
                        } ?: false,
                        onDismiss = { showNowPlaying = false },
                        onTogglePlayPause = { viewModel.playbackController.togglePlayPause() },
                        onNext = { viewModel.playbackController.skipToNext() },
                        onPrevious = { viewModel.playbackController.skipToPrevious() },
                        onSeekTo = { viewModel.playbackController.seekTo(it) },
                        onToggleShuffle = { viewModel.setShuffleEnabled(!playbackState.shuffleEnabled) },
                        onCycleRepeat = { viewModel.cycleRepeatMode() },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onOpenEqualizer = { showEqualizerSheet = true },
                        onOpenQueue = { showQueueSheet = true },
                        onOpenSleepTimer = { showSleepTimerSheet = true },
                        onOpenAddToPlaylist = { menuTrack = it },
                        onOpenTrackMenu = { menuTrack = it }
                    )
                }

                // Studio & Audio Bottom Sheets
                if (showEqualizerSheet) {
                    EqualizerBottomSheet(
                        audioFxState = audioFxState,
                        onToggleEnabled = { viewModel.setEqualizerEnabled(it) },
                        onSelectPreset = { viewModel.selectEqPreset(it) },
                        onBandLevelChange = { idx, level -> viewModel.updateEqBand(idx, level) },
                        onBassBoostChange = { viewModel.setBassBoost(it) },
                        onVirtualizerChange = { viewModel.setVirtualizer(it) },
                        onDismiss = { showEqualizerSheet = false }
                    )
                }

                if (showQueueSheet) {
                    QueueBottomSheet(
                        playbackState = playbackState,
                        onJumpToIndex = { viewModel.playbackController.jumpToQueueIndex(it) },
                        onRemoveIndex = { viewModel.playbackController.removeFromQueue(it) },
                        onClearUpcoming = { viewModel.playbackController.clearUpcomingQueue() },
                        onDismiss = { showQueueSheet = false }
                    )
                }

                if (showSleepTimerSheet) {
                    SleepTimerAndSpeedSheet(
                        playbackState = playbackState,
                        onSetTimerMinutes = { mins ->
                            viewModel.playbackController.setSleepTimerMinutes(mins)
                            scope.launch { snackbarHostState.showSnackbar(strings.sleepTimerSetMessage) }
                        },
                        onSetEndOfTrack = {
                            viewModel.playbackController.setSleepTimerEndOfTrack()
                            scope.launch { snackbarHostState.showSnackbar(strings.sleepTimerSetMessage) }
                        },
                        onSetSpeed = { viewModel.setPlaybackSpeed(it) },
                        onDismiss = { showSleepTimerSheet = false }
                    )
                }

                menuTrack?.let { selectedTrack ->
                    TrackOptionsBottomSheet(
                        track = selectedTrack,
                        isFavorite = libraryState.favoriteUris.contains(selectedTrack.uriString),
                        playlists = libraryState.playlists,
                        onPlayNext = {
                            viewModel.playbackController.playNext(selectedTrack)
                            scope.launch { snackbarHostState.showSnackbar(strings.addedToQueueMessage) }
                        },
                        onAddToQueue = {
                            viewModel.playbackController.addToQueue(selectedTrack)
                            scope.launch { snackbarHostState.showSnackbar(strings.addedToQueueMessage) }
                        },
                        onToggleFavorite = { viewModel.toggleFavorite(selectedTrack) },
                        onAddToPlaylist = { plId ->
                            viewModel.addTrackToPlaylist(plId, selectedTrack)
                            scope.launch { snackbarHostState.showSnackbar(strings.addedToPlaylistMessage) }
                        },
                        onCreatePlaylistWithTrack = { plName ->
                            viewModel.createPlaylist(plName, selectedTrack)
                            scope.launch { snackbarHostState.showSnackbar(strings.addedToPlaylistMessage) }
                        },
                        onDismiss = { menuTrack = null }
                    )
                }
            }
        }
    }
}
