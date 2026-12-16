package com.aagstudios.glassvibe.widgets

import android.graphics.Bitmap
import android.util.LruCache

/**
 * Bounded multi-layer LRU bitmap cache for home-screen RemoteViews rendering.
 * Separates static glass background shells ("bg_") from resting liquid layers ("liq_")
 * and graphic overlays ("ovl_") so animations and text/control updates never force
 * regeneration of unchanged static glass layers.
 */
object WidgetBitmapCache {

    private val maxCacheBytes: Int = (Runtime.getRuntime().maxMemory() / 8L)
        .coerceIn(4L * 1024 * 1024, 16L * 1024 * 1024)
        .toInt()

    private val cache = object : LruCache<String, Bitmap>(maxCacheBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return value.allocationByteCount.coerceAtLeast(1024)
        }
    }

    fun get(key: String): Bitmap? {
        val bmp = cache.get(key)
        return if (bmp != null && !bmp.isRecycled) bmp else null
    }

    fun put(key: String, bitmap: Bitmap) {
        if (!bitmap.isRecycled) {
            cache.put(key, bitmap)
        }
    }

    fun invalidateWidget(appWidgetId: Int) {
        val prefixes = listOf(
            "w_${appWidgetId}_",
            "bg_${appWidgetId}_",
            "liq_${appWidgetId}_",
            "sh_${appWidgetId}_",
            "ovl_${appWidgetId}_",
            "cmp_${appWidgetId}_",
            "uc_${appWidgetId}_",
            "oc_${appWidgetId}_"
        )
        val snapshotKeys = synchronized(cache) {
            cache.snapshot().keys.filter { key -> prefixes.any { key.startsWith(it) } }
        }
        snapshotKeys.forEach { cache.remove(it) }
    }

    fun clear() {
        cache.evictAll()
    }
}
