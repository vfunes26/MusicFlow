package com.musicflow.app.data

import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore
import java.text.Normalizer

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val dateAdded: Long,
    val mime: String,
    val track: Int,
    val size: Long = 0L,
    val path: String = "",
    val genre: String = "",
) {
    val uri: Uri
        get() = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)

    val artUri: Uri
        get() = ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId)

    /** Etiqueta de formato/calidad según el tipo MIME. */
    val format: String
        get() = when {
            mime.contains("flac", true) -> "FLAC"
            mime.contains("mpeg", true) || mime.contains("mp3", true) -> "MP3"
            mime.contains("opus", true) -> "OPUS"
            mime.contains("ogg", true) || mime.contains("vorbis", true) -> "OGG"
            mime.contains("wav", true) -> "WAV"
            mime.contains("mp4", true) || mime.contains("m4a", true) || mime.contains("aac", true) -> "M4A"
            else -> ""
        }

    val folder: String
        get() = path.substringBeforeLast('/', "")

    /** Tasa de bits aproximada (kbps) a partir del tamaño y la duración. */
    val kbps: Int
        get() = if (durationMs > 0 && size > 0) (size * 8 / durationMs).toInt() else 0

    val lossless: Boolean
        get() = format == "FLAC" || format == "WAV"

    /** Calidad de 0 a 100: es una guía de la app según formato y tasa de bits, no una medición. */
    val qualityScore: Int
        get() {
            if (lossless) return 100
            val k = kbps
            if (k <= 0) return 0
            val eff = when (format) {
                "M4A" -> 1.25f
                "OGG" -> 1.2f
                "OPUS" -> 1.5f
                else -> 1f
            }
            return ((k * eff) / 320f * 95f).coerceIn(15f, 95f).toInt()
        }

    val searchKey: String = norm("$title $artist $album")
}

data class Genre(val name: String, val songs: List<Song>)

data class FolderInfo(val path: String, val count: Int, val included: Boolean) {
    val name: String get() = path.substringAfterLast('/').ifEmpty { path }
}

data class Album(val id: Long, val name: String, val artist: String, val songs: List<Song>)

data class Artist(val name: String, val songs: List<Song>, val albums: Int)

data class Playlist(val id: String, val name: String, val songIds: List<Long>)

fun norm(s: String): String =
    Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()

fun formatTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}
