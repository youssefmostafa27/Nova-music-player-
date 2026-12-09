package com.example.model

import android.net.Uri

data class AudioTrack(
    val id: Long,
    val uri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val albumArtUri: Uri?,
    val folderName: String,
    val folderPath: String,
    val dateAdded: Long,
    val sizeBytes: Long,
    val mimeType: String,
    val trackNumber: Int,
    val year: Int,
    val isLossless: Boolean,
    val isImported: Boolean = false
) {
    val uriString: String get() = uri.toString()

    val formatBadge: String
        get() {
            val lower = mimeType.lowercase()
            return when {
                lower.contains("flac") -> "FLAC"
                lower.contains("wav") || lower.contains("x-wav") -> "WAV"
                lower.contains("alac") -> "ALAC"
                lower.contains("mp4") || lower.contains("m4a") || lower.contains("aac") -> "AAC"
                lower.contains("ogg") || lower.contains("vorbis") -> "OGG"
                lower.contains("opus") -> "OPUS"
                else -> "MP3"
            }
        }
}

data class DetailedTrackMetadata(
    val bitrateKbps: Int = 0,
    val sampleRateHz: Int = 0,
    val lyrics: String? = null,
    val embeddedArtBytes: ByteArray? = null
)

data class AlbumItem(
    val albumId: Long,
    val name: String,
    val artist: String,
    val artUri: Uri?,
    val tracks: List<AudioTrack>,
    val year: Int
)

data class ArtistItem(
    val name: String,
    val tracks: List<AudioTrack>,
    val albumCount: Int,
    val artUri: Uri?
)

data class FolderItem(
    val name: String,
    val path: String,
    val tracks: List<AudioTrack>
)

data class PlaylistModel(
    val id: Long,
    val name: String,
    val tracks: List<AudioTrack>,
    val createdAt: Long
)

enum class SortOrder {
    DATE_ADDED_DESC,
    TITLE_ASC,
    ARTIST_ASC,
    DURATION_DESC
}

enum class LibraryCategory {
    SONGS,
    ALBUMS,
    ARTISTS,
    FOLDERS
}

enum class MainTab {
    LISTEN_NOW,
    LIBRARY,
    PLAYLISTS,
    STUDIO
}

enum class RepeatModeOption {
    OFF,
    ALL,
    ONE
}

enum class EqualizerPreset(val bandsMb: List<Int>) {
    FLAT(listOf(0, 0, 0, 0, 0)),
    BASS_BOOST(listOf(700, 450, 0, 100, 200)),
    APPLE_LOUNGE(listOf(350, 250, -100, 250, 450)),
    HYPER_BASS(listOf(650, 400, 150, 350, 550)),
    VOCAL_CLARITY(listOf(-200, 100, 500, 400, 150)),
    ELECTRONIC(listOf(550, 300, -150, 350, 600)),
    ACOUSTIC(listOf(300, 150, 250, 350, 250)),
    LATE_NIGHT(listOf(400, 200, 100, -100, -250)),
    CUSTOM(listOf(0, 0, 0, 0, 0))
}
