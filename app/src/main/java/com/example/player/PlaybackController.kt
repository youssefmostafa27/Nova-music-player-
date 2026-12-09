package com.example.player

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.model.AudioTrack
import com.example.model.RepeatModeOption
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PlaybackState(
    val currentTrack: AudioTrack? = null,
    val queue: List<AudioTrack> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.ALL,
    val playbackSpeed: Float = 1.0f,
    val sleepTimerRemainingMs: Long? = null,
    val sleepTimerEndOfTrack: Boolean = false
)

class PlaybackController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onTrackStarted: (AudioTrack) -> Unit,
    private val onSavePlaybackPosition: (String?, Long) -> Unit
) {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    private var trackLookup: Map<String, AudioTrack> = emptyMap()
    private var positionJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var lastReportedUri: String? = null

    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    fun updateCatalog(tracks: List<AudioTrack>) {
        trackLookup = tracks.associateBy { it.uriString }
        syncFromPlayer()
    }

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching {
                    val mc = future.get()
                    controller = mc
                    attachListener(mc)
                    syncFromPlayer()
                }
            },
            MoreExecutors.directExecutor()
        )
    }

    private fun attachListener(mc: MediaController) {
        mc.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                syncFromPlayer()
                if (isPlaying) startPositionTicker() else stopPositionTicker()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val state = _playbackState.value
                if (state.sleepTimerEndOfTrack && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    mc.pause()
                    _playbackState.value = _playbackState.value.copy(sleepTimerEndOfTrack = false)
                    return
                }
                syncFromPlayer()
                val currentUri = mediaItem?.mediaId
                if (currentUri != null && currentUri != lastReportedUri) {
                    lastReportedUri = currentUri
                    trackLookup[currentUri]?.let(onTrackStarted)
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                syncFromPlayer()
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                syncFromPlayer()
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                syncFromPlayer()
            }
        })
        if (mc.isPlaying) startPositionTicker()
    }

    fun playQueue(tracks: List<AudioTrack>, startIndex: Int = 0) {
        val mc = controller ?: return
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        trackLookup = trackLookup + tracks.associateBy { it.uriString }
        val mediaItems = tracks.map { it.toMediaItem() }
        mc.setMediaItems(mediaItems, safeIndex, 0L)
        mc.prepare()
        mc.play()
        val selected = tracks[safeIndex]
        lastReportedUri = selected.uriString
        onTrackStarted(selected)
        syncFromPlayer()
    }

    fun restoreTrackIfIdle(track: AudioTrack, allTracks: List<AudioTrack>, positionMs: Long) {
        val mc = controller ?: return
        if (mc.mediaItemCount > 0) return
        val idx = allTracks.indexOfFirst { it.uriString == track.uriString }.coerceAtLeast(0)
        val items = (allTracks.ifEmpty { listOf(track) }).map { it.toMediaItem() }
        mc.setMediaItems(items, idx, positionMs.coerceAtLeast(0L))
        mc.prepare()
        mc.pause()
        syncFromPlayer()
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.isPlaying) {
            mc.pause()
            onSavePlaybackPosition(mc.currentMediaItem?.mediaId, mc.currentPosition)
        } else {
            if (mc.playbackState == Player.STATE_IDLE && mc.mediaItemCount > 0) {
                mc.prepare()
            }
            mc.play()
        }
    }

    fun skipToNext() {
        controller?.let { mc ->
            if (mc.hasNextMediaItem()) {
                mc.seekToNextMediaItem()
            } else if (mc.mediaItemCount > 0) {
                mc.seekTo(0, 0L)
            }
            mc.play()
        }
    }

    fun skipToPrevious() {
        controller?.let { mc ->
            if (mc.currentPosition > 3500L) {
                mc.seekTo(0L)
            } else if (mc.hasPreviousMediaItem()) {
                mc.seekToPreviousMediaItem()
                mc.play()
            } else {
                mc.seekTo(0L)
            }
        }
    }

    fun seekTo(positionMs: Long) {
        controller?.let { mc ->
            mc.seekTo(positionMs.coerceAtLeast(0L))
            _playbackState.value = _playbackState.value.copy(positionMs = positionMs.coerceAtLeast(0L))
        }
    }

    fun jumpToQueueIndex(index: Int) {
        controller?.let { mc ->
            if (index in 0 until mc.mediaItemCount) {
                mc.seekTo(index, 0L)
                mc.play()
            }
        }
    }

    fun playNext(track: AudioTrack) {
        val mc = controller ?: return
        trackLookup = trackLookup + (track.uriString to track)
        if (mc.mediaItemCount == 0) {
            playQueue(listOf(track), 0)
            return
        }
        val insertIndex = (mc.currentMediaItemIndex + 1).coerceAtMost(mc.mediaItemCount)
        mc.addMediaItem(insertIndex, track.toMediaItem())
        syncFromPlayer()
    }

    fun addToQueue(track: AudioTrack) {
        val mc = controller ?: return
        trackLookup = trackLookup + (track.uriString to track)
        if (mc.mediaItemCount == 0) {
            playQueue(listOf(track), 0)
            return
        }
        mc.addMediaItem(track.toMediaItem())
        syncFromPlayer()
    }

    fun removeFromQueue(index: Int) {
        val mc = controller ?: return
        if (index in 0 until mc.mediaItemCount && index != mc.currentMediaItemIndex) {
            mc.removeMediaItem(index)
            syncFromPlayer()
        }
    }

    fun clearUpcomingQueue() {
        val mc = controller ?: return
        val currentIdx = mc.currentMediaItemIndex
        if (currentIdx >= 0 && currentIdx + 1 < mc.mediaItemCount) {
            mc.removeMediaItems(currentIdx + 1, mc.mediaItemCount)
            syncFromPlayer()
        }
    }

    fun setShuffle(enabled: Boolean) {
        controller?.shuffleModeEnabled = enabled
        _playbackState.value = _playbackState.value.copy(shuffleEnabled = enabled)
    }

    fun setRepeatMode(mode: RepeatModeOption) {
        controller?.repeatMode = when (mode) {
            RepeatModeOption.OFF -> Player.REPEAT_MODE_OFF
            RepeatModeOption.ALL -> Player.REPEAT_MODE_ALL
            RepeatModeOption.ONE -> Player.REPEAT_MODE_ONE
        }
        _playbackState.value = _playbackState.value.copy(repeatMode = mode)
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        controller?.setPlaybackSpeed(clamped)
        _playbackState.value = _playbackState.value.copy(playbackSpeed = clamped)
    }

    fun setSleepTimerMinutes(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _playbackState.value = _playbackState.value.copy(
                sleepTimerRemainingMs = null,
                sleepTimerEndOfTrack = false
            )
            return
        }
        val totalMs = minutes * 60_000L
        _playbackState.value = _playbackState.value.copy(
            sleepTimerRemainingMs = totalMs,
            sleepTimerEndOfTrack = false
        )
        sleepTimerJob = scope.launch(Dispatchers.Main) {
            var remaining = totalMs
            while (remaining > 0L) {
                delay(1000L)
                remaining -= 1000L
                _playbackState.value = _playbackState.value.copy(sleepTimerRemainingMs = remaining.coerceAtLeast(0L))
            }
            controller?.pause()
            _playbackState.value = _playbackState.value.copy(sleepTimerRemainingMs = null)
        }
    }

    fun setSleepTimerEndOfTrack() {
        sleepTimerJob?.cancel()
        _playbackState.value = _playbackState.value.copy(
            sleepTimerRemainingMs = null,
            sleepTimerEndOfTrack = true
        )
    }

    private fun startPositionTicker() {
        if (positionJob?.isActive == true) return
        positionJob = scope.launch(Dispatchers.Main) {
            while (true) {
                val mc = controller
                if (mc != null) {
                    val duration = mc.duration.takeIf { it > 0 }
                        ?: _playbackState.value.currentTrack?.durationMs
                        ?: 0L
                    _playbackState.value = _playbackState.value.copy(
                        positionMs = mc.currentPosition.coerceAtLeast(0L),
                        durationMs = duration,
                        isPlaying = mc.isPlaying
                    )
                }
                delay(250L)
            }
        }
    }

    private fun stopPositionTicker() {
        positionJob?.cancel()
        positionJob = null
    }

    private fun syncFromPlayer() {
        val mc = controller ?: return
        val items = (0 until mc.mediaItemCount).mapNotNull { idx ->
            val item = mc.getMediaItemAt(idx)
            trackLookup[item.mediaId] ?: item.toFallbackTrack()
        }
        val curIdx = mc.currentMediaItemIndex.takeIf { it in items.indices } ?: -1
        val curTrack = items.getOrNull(curIdx)
        val duration = mc.duration.takeIf { it > 0 } ?: curTrack?.durationMs ?: 0L
        val repeat = when (mc.repeatMode) {
            Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
            Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
            else -> RepeatModeOption.OFF
        }
        _playbackState.value = _playbackState.value.copy(
            currentTrack = curTrack,
            queue = items,
            currentIndex = curIdx,
            isPlaying = mc.isPlaying,
            positionMs = mc.currentPosition.coerceAtLeast(0L),
            durationMs = duration,
            shuffleEnabled = mc.shuffleModeEnabled,
            repeatMode = repeat
        )
    }

    fun release() {
        stopPositionTicker()
        sleepTimerJob?.cancel()
        controller?.let { mc ->
            onSavePlaybackPosition(mc.currentMediaItem?.mediaId, mc.currentPosition)
        }
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
    }

    private fun AudioTrack.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist.ifBlank { null })
            .setAlbumTitle(album.ifBlank { null })
            .setArtworkUri(albumArtUri)
            .build()
        return MediaItem.Builder()
            .setMediaId(uriString)
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun MediaItem.toFallbackTrack(): AudioTrack {
        val meta = mediaMetadata
        return AudioTrack(
            id = mediaId.hashCode().toLong(),
            uri = localConfiguration?.uri ?: android.net.Uri.parse(mediaId),
            title = meta.title?.toString() ?: "Audio Track",
            artist = meta.artist?.toString() ?: "",
            album = meta.albumTitle?.toString() ?: "",
            albumId = 0L,
            durationMs = 0L,
            albumArtUri = meta.artworkUri,
            folderName = "Music",
            folderPath = "",
            dateAdded = 0L,
            sizeBytes = 0L,
            mimeType = "audio/mpeg",
            trackNumber = 0,
            year = 0,
            isLossless = false
        )
    }
}
