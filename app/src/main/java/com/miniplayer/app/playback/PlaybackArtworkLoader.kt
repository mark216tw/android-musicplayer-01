package com.miniplayer.app.playback

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal fun calculateInSampleSize(width: Int, height: Int, maxSizePx: Int): Int {
    if (width <= 0 || height <= 0 || maxSizePx <= 0) return 1
    var sampleSize = 1
    while ((width / (sampleSize * 2)) >= maxSizePx || (height / (sampleSize * 2)) >= maxSizePx) {
        sampleSize *= 2
    }
    return sampleSize
}

class PlaybackArtworkLoader(
    private val context: Context,
    private val maxSizePx: Int = DEFAULT_MAX_SIZE_PX,
    cacheEntries: Int = DEFAULT_CACHE_ENTRIES,
) {
    private val cache = LruCache<String, ImageBitmap>(cacheEntries)

    fun getCached(uri: String): ImageBitmap? = cache.get(uri)

    suspend fun load(uri: String, embeddedArtwork: ByteArray?): ImageBitmap? = withContext(Dispatchers.IO) {
        val decoded = embeddedArtwork
            ?.takeIf { it.isNotEmpty() }
            ?.let(::decodeSampledBitmap)
            ?: loadFallback(uri)
        decoded?.also { cache.put(uri, it) }
    }

    private fun loadFallback(uriString: String): ImageBitmap? {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return null
        val retriever = MediaMetadataRetriever()
        val embedded = try {
            retriever.setDataSource(context, uri)
            retriever.embeddedPicture?.let(::decodeSampledBitmap)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
        if (embedded != null) return embedded
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return runCatching {
                context.contentResolver.loadThumbnail(uri, Size(maxSizePx, maxSizePx), null)
            }.getOrNull()?.asImageBitmap()
        }
        return null
    }

    private fun decodeSampledBitmap(bytes: ByteArray): ImageBitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxSizePx)
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
    }

    private companion object {
        const val DEFAULT_MAX_SIZE_PX = 768
        const val DEFAULT_CACHE_ENTRIES = 8
    }
}
