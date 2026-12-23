package com.musicflow.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.musicflow.app.data.Song
import com.musicflow.app.ui.theme.FlowBrush
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Carga portadas con caché en memoria (sin librerías de imágenes). */
object ArtCache {
    private val cache = object : LruCache<String, Bitmap>(16 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount / 1024
    }
    private val misses = HashSet<String>()

    suspend fun load(ctx: Context, song: Song, size: Int): ImageBitmap? {
        val key = "${song.albumId}@$size"
        val hit: Bitmap? = cache.get(key)
        if (hit != null) return hit.asImageBitmap()
        val missed = synchronized(misses) { misses.contains(key) }
        if (missed) return null
        val bmp = withContext(Dispatchers.IO) { decode(ctx, song, size) }
        if (bmp == null) {
            synchronized(misses) { misses.add(key) }
            return null
        }
        cache.put(key, bmp)
        return bmp.asImageBitmap()
    }

    private fun decode(ctx: Context, song: Song, size: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                return ctx.contentResolver.loadThumbnail(song.uri, Size(size, size), null)
            } catch (_: Exception) {
            }
        }
        try {
            ctx.contentResolver.openInputStream(song.artUri)?.use { ins ->
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                BitmapFactory.decodeStream(ins, null, opts)?.let { return it }
            }
        } catch (_: Exception) {
        }
        return try {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(ctx, song.uri)
                r.embeddedPicture?.let { b ->
                    val o = BitmapFactory.Options().apply { inSampleSize = 2 }
                    BitmapFactory.decodeByteArray(b, 0, b.size, o)
                }
            } finally {
                r.release()
            }
        } catch (_: Exception) {
            null
        }
    }
}

@Composable
fun Art(song: Song?, modifier: Modifier = Modifier, corner: Dp = 12.dp, size: Int = 256, circle: Boolean = false) {
    val ctx = LocalContext.current
    val bmp by produceState<ImageBitmap?>(null, song?.albumId, size) {
        value = song?.let { ArtCache.load(ctx, it, size) }
    }
    val shape = if (circle) androidx.compose.foundation.shape.CircleShape else RoundedCornerShape(corner)
    Box(modifier.clip(shape).background(FlowBrush), contentAlignment = Alignment.Center) {
        val b = bmp
        if (b != null) {
            Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Icon(MF.Note, null, Modifier.fillMaxWidth(0.4f).aspectRatio(1f), tint = Color.White.copy(alpha = 0.85f))
        }
    }
}
