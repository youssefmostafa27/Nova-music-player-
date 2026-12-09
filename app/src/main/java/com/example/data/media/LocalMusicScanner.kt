package com.example.data.media

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.compose.ui.graphics.Color
import com.example.data.local.ImportedTrackEntity
import com.example.model.AudioTrack
import com.example.model.DetailedTrackMetadata
import com.example.ui.theme.DynamicArtworkPalette
import com.example.ui.theme.SadaCrimson
import com.example.ui.theme.SadaCyan
import com.example.ui.theme.SadaViolet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min

class LocalMusicScanner(private val context: Context) {

    suspend fun scanDeviceAudio(): List<AudioTrack> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<AudioTrack>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.YEAR)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.Audio.Media.DATA)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.DURATION} >= 3000"
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        runCatching {
            context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
                val pathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else {
                    @Suppress("DEPRECATION")
                    cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                }

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Track $id"
                    val rawArtist = cursor.getString(artistCol)
                    val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") "" else rawArtist
                    val rawAlbum = cursor.getString(albumCol)
                    val album = if (rawAlbum.isNullOrBlank() || rawAlbum == "<unknown>") "" else rawAlbum
                    val albumId = cursor.getLong(albumIdCol)
                    val duration = cursor.getLong(durationCol)
                    val dateAdded = cursor.getLong(dateCol)
                    val size = cursor.getLong(sizeCol)
                    val mime = cursor.getString(mimeCol) ?: "audio/mpeg"
                    val trackNum = cursor.getInt(trackCol)
                    val year = cursor.getInt(yearCol)
                    val rawPath = if (pathCol >= 0) cursor.getString(pathCol) ?: "Music" else "Music"

                    val folderPath = rawPath.trimEnd('/')
                    val folderName = folderPath.substringAfterLast('/', folderPath).ifBlank { "Music" }

                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    val artUri = ContentUris.withAppendedId(
                        Uri.parse("content://media/external/audio/albumart"),
                        albumId
                    )

                    val isLossless = mime.contains("flac", true) ||
                        mime.contains("wav", true) ||
                        mime.contains("alac", true) ||
                        mime.contains("aiff", true)

                    tracks.add(
                        AudioTrack(
                            id = id,
                            uri = contentUri,
                            title = title,
                            artist = artist,
                            album = album,
                            albumId = albumId,
                            durationMs = duration,
                            albumArtUri = artUri,
                            folderName = folderName,
                            folderPath = folderPath,
                            dateAdded = dateAdded,
                            sizeBytes = size,
                            mimeType = mime,
                            trackNumber = trackNum,
                            year = year,
                            isLossless = isLossless
                        )
                    )
                }
            }
        }
        tracks
    }

    suspend fun inspectImportedUris(uris: List<Uri>): List<ImportedTrackEntity> = withContext(Dispatchers.IO) {
        uris.mapNotNull { uri ->
            runCatching {
                val retriever = MediaMetadataRetriever()
                retriever.setDataSource(context, uri)
                val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                    ?.takeIf { it.isNotBlank() }
                    ?: queryDisplayName(uri)
                    ?: "Imported Audio"
                val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: ""
                val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM) ?: ""
                val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                val mime = context.contentResolver.getType(uri)
                    ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
                    ?: "audio/mpeg"
                val size = queryFileSize(uri)
                retriever.release()

                ImportedTrackEntity(
                    uriString = uri.toString(),
                    title = title,
                    artist = artist,
                    album = album,
                    durationMs = duration.coerceAtLeast(0L),
                    mimeType = mime,
                    sizeBytes = size
                )
            }.getOrNull()
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                c.getString(0)?.substringBeforeLast('.')
            } else null
        }
    }

    private fun queryFileSize(uri: Uri): Long {
        return context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getLong(0) else 0L
        } ?: 0L
    }

    suspend fun extractDetailedMetadata(track: AudioTrack): DetailedTrackMetadata = withContext(Dispatchers.IO) {
        runCatching {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(context, track.uri)
            val bitrate = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull() ?: 0) / 1000
            val sampleRate = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull() ?: 44100
            } else {
                44100
            }
            val embeddedArt = retriever.embeddedPicture
            retriever.release()

            val lrcLyrics = findSidecarLrc(track)
            DetailedTrackMetadata(
                bitrateKbps = bitrate,
                sampleRateHz = sampleRate,
                lyrics = lrcLyrics,
                embeddedArtBytes = embeddedArt
            )
        }.getOrElse {
            DetailedTrackMetadata()
        }
    }

    private fun findSidecarLrc(track: AudioTrack): String? {
        if (track.folderPath.startsWith("/")) {
            val baseName = track.title
            val candidate = File(track.folderPath, "$baseName.lrc")
            if (candidate.exists() && candidate.canRead()) {
                return runCatching { candidate.readText() }.getOrNull()
            }
        }
        return null
    }

    suspend fun extractDynamicPalette(track: AudioTrack): DynamicArtworkPalette = withContext(Dispatchers.IO) {
        val bitmap = loadSmallArtworkBitmap(track) ?: return@withContext DynamicArtworkPalette(
            primary = SadaCrimson,
            secondary = SadaViolet,
            tertiary = SadaCyan
        )
        quantizeBitmapColors(bitmap)
    }

    private fun loadSmallArtworkBitmap(track: AudioTrack): Bitmap? {
        // First try MediaStore album art URI
        track.albumArtUri?.let { artUri ->
            runCatching {
                context.contentResolver.openInputStream(artUri)?.use { stream ->
                    val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                    val bmp = BitmapFactory.decodeStream(stream, null, opts)
                    if (bmp != null) return bmp
                }
            }
        }
        // Fallback to embedded picture inside audio file
        return runCatching {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(context, track.uri)
            val bytes = retriever.embeddedPicture
            retriever.release()
            bytes?.let {
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                BitmapFactory.decodeByteArray(it, 0, it.size, opts)
            }
        }.getOrNull()
    }

    private fun quantizeBitmapColors(bitmap: Bitmap): DynamicArtworkPalette {
        val scaled = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
        val vibrantCandidates = mutableListOf<Pair<Int, Float>>()
        for (x in 0 until scaled.width) {
            for (y in 0 until scaled.height) {
                val pixel = scaled.getPixel(x, y)
                val hsv = FloatArray(3)
                android.graphics.Color.colorToHSV(pixel, hsv)
                val sat = hsv[1]
                val value = hsv[2]
                // Filter out pure black/white so mesh glows richly
                if (value in 0.18f..0.95f && sat > 0.2f) {
                    val score = sat * 1.4f + (1f - kotlin.math.abs(value - 0.6f))
                    vibrantCandidates.add(pixel to score)
                }
            }
        }
        if (scaled != bitmap) scaled.recycle()

        if (vibrantCandidates.isEmpty()) {
            return DynamicArtworkPalette(SadaCrimson, SadaViolet, SadaCyan)
        }

        val sorted = vibrantCandidates.sortedByDescending { it.second }
        val primaryInt = boostColorLuminance(sorted.first().first)
        val secondaryInt = boostColorLuminance(
            sorted.firstOrNull { colorDistance(it.first, primaryInt) > 95 }?.first
                ?: sorted[min(sorted.lastIndex, sorted.size / 2)].first
        )
        val tertiaryInt = boostColorLuminance(
            sorted.firstOrNull {
                colorDistance(it.first, primaryInt) > 120 && colorDistance(it.first, secondaryInt) > 90
            }?.first ?: shiftHue(primaryInt, 45f)
        )

        return DynamicArtworkPalette(
            primary = Color(primaryInt),
            secondary = Color(secondaryInt),
            tertiary = Color(tertiaryInt)
        )
    }

    private fun boostColorLuminance(colorInt: Int): Int {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(colorInt, hsv)
        hsv[1] = max(hsv[1], 0.55f).coerceAtMost(0.95f)
        hsv[2] = max(hsv[2], 0.58f).coerceAtMost(0.92f)
        return android.graphics.Color.HSVToColor(hsv)
    }

    private fun shiftHue(colorInt: Int, delta: Float): Int {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(colorInt, hsv)
        hsv[0] = (hsv[0] + delta) % 360f
        return android.graphics.Color.HSVToColor(hsv)
    }

    private fun colorDistance(c1: Int, c2: Int): Int {
        val dr = android.graphics.Color.red(c1) - android.graphics.Color.red(c2)
        val dg = android.graphics.Color.green(c1) - android.graphics.Color.green(c2)
        val db = android.graphics.Color.blue(c1) - android.graphics.Color.blue(c2)
        return kotlin.math.sqrt((dr * dr + dg * dg + db * db).toDouble()).toInt()
    }
}
