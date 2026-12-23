package com.musicflow.app.data

import android.content.Context
import android.os.Build
import android.provider.MediaStore
import com.musicflow.app.R

/** Lee la música del teléfono desde MediaStore. No usa internet. */
object MediaRepo {
    /**
     * Carga todo el audio "de música" y también los audios muy cortos (notas de voz, WhatsApp…),
     * que luego se filtran en la app según lo que decida la persona. No se ven ringtones ni alarmas.
     */
    @Suppress("DEPRECATION")
    fun load(ctx: Context): List<Song> {
        val out = ArrayList<Song>()
        val unknownArtist = ctx.getString(R.string.unknown_artist)
        val unknownAlbum = ctx.getString(R.string.unknown_album)
        val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val cols = arrayListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATA,
        )
        val hasGenre = Build.VERSION.SDK_INT >= 30
        if (hasGenre) cols.add(MediaStore.Audio.Media.GENRE)

        val selection = "(${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.DURATION} < 10000) " +
            "AND ${MediaStore.Audio.Media.IS_RINGTONE} = 0 " +
            "AND ${MediaStore.Audio.Media.IS_ALARM} = 0 " +
            "AND ${MediaStore.Audio.Media.IS_NOTIFICATION} = 0"
        try {
            ctx.contentResolver.query(uri, cols.toTypedArray(), selection, null, "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC")
                ?.use { c ->
                    val iId = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val iTitle = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val iArtist = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val iAlbum = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                    val iAlbumId = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                    val iDur = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                    val iAdded = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                    val iMime = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                    val iTrack = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                    val iSize = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                    val iData = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                    val iGenre = if (hasGenre) c.getColumnIndex(MediaStore.Audio.Media.GENRE) else -1
                    while (c.moveToNext()) {
                        val artist = c.getString(iArtist).orEmpty()
                        val album = c.getString(iAlbum).orEmpty()
                        out.add(
                            Song(
                                id = c.getLong(iId),
                                title = c.getString(iTitle).orEmpty().ifBlank { "—" },
                                artist = if (artist.isBlank() || artist == MediaStore.UNKNOWN_STRING) unknownArtist else artist,
                                album = if (album.isBlank() || album == MediaStore.UNKNOWN_STRING) unknownAlbum else album,
                                albumId = c.getLong(iAlbumId),
                                durationMs = c.getLong(iDur),
                                dateAdded = c.getLong(iAdded),
                                mime = c.getString(iMime).orEmpty(),
                                track = c.getInt(iTrack),
                                size = c.getLong(iSize),
                                path = c.getString(iData).orEmpty(),
                                genre = if (iGenre >= 0) c.getString(iGenre).orEmpty() else "",
                            )
                        )
                    }
                }
        } catch (_: SecurityException) {
            // Sin permiso todavía: devolvemos lista vacía.
        }
        return out
    }
}
