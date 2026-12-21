package app.arda.home.ui.home

import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import app.arda.home.data.AppsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * App banners drawn at the size they're shown, made off the main thread and kept in a cache bounded in bytes (an
 * eighth of the app's heap), so moving along the dock never stalls a frame. Cleared when apps change.
 */
object BannerCache {
    private val cache = object : LruCache<String, ImageBitmap>((Runtime.getRuntime().maxMemory() / 8).toInt()) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }

    suspend fun get(repo: AppsRepository, pkg: String, width: Int, height: Int, fill: Boolean? = null): ImageBitmap? {
        val key = "$pkg@${width}x$height"
        cache.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            val drawable = repo.banner(pkg) ?: return@withContext null
            drawable.toImageBitmap(width, height, fill ?: repo.hasBanner(pkg)).also { cache.put(key, it) }
        }
    }

    fun clear() = cache.evictAll()
}
