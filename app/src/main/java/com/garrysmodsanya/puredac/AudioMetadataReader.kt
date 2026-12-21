package com.garrysmodsanya.puredac

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import java.io.File
import java.security.MessageDigest

internal data class AudioMetadata(
    val title: String,
    val artist: String = "",
    val album: String = "",
    val albumArtist: String = "",
    val genre: String = "",
    val year: String = "",
    val trackNumber: String = "",
    val discNumber: String = "",
    val durationMs: Long = 0L,
    val bitrate: Int = 0,
    val sampleRate: Int = 0,
    val channels: Int = 0,
    val bitDepth: Int = 0,
    val mimeType: String = "audio/flac",
    val artworkPath: String? = null,
    val hasEmbeddedTags: Boolean = false
)

internal data class FlacStreamInfo(
    val sampleRate: Int,
    val channels: Int,
    val bitDepth: Int
)

/** Small pure parser for the fixed 34-byte FLAC STREAMINFO metadata block. */
internal object FlacStreamInfoParser {
    fun parse(header: ByteArray): FlacStreamInfo? {
        if (header.size < 42) return null
        if (header[0] != 0x66.toByte() || header[1] != 0x4C.toByte() ||
            header[2] != 0x61.toByte() || header[3] != 0x43.toByte()
        ) return null
        if ((header[4].toInt() and 0x7F) != 0) return null

        val blockLength = ((header[5].toInt() and 0xFF) shl 16) or
            ((header[6].toInt() and 0xFF) shl 8) or
            (header[7].toInt() and 0xFF)
        if (blockLength != 34) return null

        var packed = 0L
        for (index in 18..25) packed = (packed shl 8) or (header[index].toLong() and 0xFFL)
        val sampleRate = ((packed ushr 44) and 0xFFFFF).toInt()
        val channels = (((packed ushr 41) and 0x7) + 1).toInt()
        val bitDepth = (((packed ushr 36) and 0x1F) + 1).toInt()

        if (sampleRate !in 1..655350 || channels !in 1..8 || bitDepth !in 4..32) return null
        return FlacStreamInfo(sampleRate, channels, bitDepth)
    }
}

/**
 * Reads embedded tags, embedded front-cover artwork and technical stream
 * information from a user-selected local file. This is called on Dispatchers.IO.
 */
internal object AudioMetadataReader {
    fun read(context: Context, uri: Uri, fallbackName: String): AudioMetadata {
        val fallbackTitle = fallbackName.substringBeforeLast('.', fallbackName).ifBlank { fallbackName }
        var title = fallbackTitle
        var artist = ""
        var album = ""
        var albumArtist = ""
        var genre = ""
        var year = ""
        var trackNumber = ""
        var discNumber = ""
        var duration = 0L
        var bitrate = 0
        var artworkPath: String? = null
        var mimeType = "audio/flac"
        var hasTags = false

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            fun tag(key: Int): String = retriever.extractMetadata(key)?.trim().orEmpty()

            title = tag(MediaMetadataRetriever.METADATA_KEY_TITLE).ifBlank { fallbackTitle }
            artist = tag(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            album = tag(MediaMetadataRetriever.METADATA_KEY_ALBUM)
            albumArtist = tag(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)
            genre = tag(MediaMetadataRetriever.METADATA_KEY_GENRE)
            year = tag(MediaMetadataRetriever.METADATA_KEY_YEAR)
                .ifBlank { tag(MediaMetadataRetriever.METADATA_KEY_DATE).take(4) }
            trackNumber = tag(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
            discNumber = tag(MediaMetadataRetriever.METADATA_KEY_DISC_NUMBER)
            duration = tag(MediaMetadataRetriever.METADATA_KEY_DURATION).toLongOrNull() ?: 0L
            bitrate = tag(MediaMetadataRetriever.METADATA_KEY_BITRATE).toIntOrNull() ?: 0
            mimeType = tag(MediaMetadataRetriever.METADATA_KEY_MIMETYPE).ifBlank { mimeType }
            hasTags = artist.isNotBlank() || album.isNotBlank() || title != fallbackTitle ||
                genre.isNotBlank() || year.isNotBlank()

            val picture = retriever.embeddedPicture
            if (picture != null && picture.isNotEmpty()) {
                artworkPath = saveArtwork(context, uri, picture)
            }
        } catch (_: Exception) {
            // Unsupported containers/providers still remain playable as local files.
        } finally {
            runCatching { retriever.release() }
        }

        val flacInfo = readFlacStreamInfo(context, uri)
        val extractorInfo = readExtractorInfo(context, uri)
        return AudioMetadata(
            title = title,
            artist = artist,
            album = album,
            albumArtist = albumArtist,
            genre = genre,
            year = year,
            trackNumber = trackNumber,
            discNumber = discNumber,
            durationMs = duration,
            bitrate = bitrate,
            sampleRate = flacInfo.sampleRate.takeIf { it > 0 } ?: extractorInfo.sampleRate,
            channels = flacInfo.channels.takeIf { it > 0 } ?: extractorInfo.channels,
            bitDepth = flacInfo.bitDepth,
            mimeType = extractorInfo.mimeType.ifBlank { mimeType },
            artworkPath = artworkPath,
            hasEmbeddedTags = hasTags
        )
    }

    private fun readFlacStreamInfo(context: Context, uri: Uri): FlacStreamInfo {
        return try {
            val header = context.contentResolver.openInputStream(uri)?.use { input ->
                val bytes = ByteArray(42)
                var offset = 0
                while (offset < bytes.size) {
                    val count = input.read(bytes, offset, bytes.size - offset)
                    if (count < 0) break
                    offset += count
                }
                if (offset >= bytes.size) bytes else null
            } ?: return FlacStreamInfo(0, 0, 0)
            FlacStreamInfoParser.parse(header) ?: FlacStreamInfo(0, 0, 0)
        } catch (_: Exception) {
            FlacStreamInfo(0, 0, 0)
        }
    }

    private data class ExtractorInfo(val sampleRate: Int = 0, val channels: Int = 0, val mimeType: String = "")

    private fun readExtractorInfo(context: Context, uri: Uri): ExtractorInfo {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(context, uri, null)
            buildList {
                for (index in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(index)
                    val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                    if (mime.startsWith("audio/")) {
                        add(
                            ExtractorInfo(
                                sampleRate = format.intOrZero(MediaFormat.KEY_SAMPLE_RATE),
                                channels = format.intOrZero(MediaFormat.KEY_CHANNEL_COUNT),
                                mimeType = mime
                            )
                        )
                    }
                }
            }.firstOrNull() ?: ExtractorInfo()
        } catch (_: Exception) {
            ExtractorInfo()
        } finally {
            runCatching { extractor.release() }
        }
    }

    private fun MediaFormat.intOrZero(key: String): Int =
        runCatching { if (containsKey(key)) getInteger(key) else 0 }.getOrDefault(0)

    private fun saveArtwork(context: Context, uri: Uri, bytes: ByteArray): String? {
        return try {
            val directory = File(context.filesDir, "album-art").apply { mkdirs() }
            val key = MessageDigest.getInstance("SHA-256")
                .digest(uri.toString().toByteArray())
                .take(12)
                .joinToString("") { "%02x".format(it) }
            val file = File(directory, "$key.jpg")
            file.writeBytes(bytes)
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }
}
