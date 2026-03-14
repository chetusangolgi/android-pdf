package com.rickperuse.reader.util

import android.graphics.Bitmap
import android.util.LruCache

class PdfBitmapCache(maxSizeMb: Int = 64) {
    private val cache = object : LruCache<String, Bitmap>(maxSizeMb * 1024 * 1024) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int = bitmap.byteCount
    }

    fun get(pageIndex: Int, scale: Float): Bitmap? {
        return cache.get(key(pageIndex, scale))
    }

    fun put(pageIndex: Int, scale: Float, bitmap: Bitmap) {
        cache.put(key(pageIndex, scale), bitmap)
    }

    fun clear() {
        cache.evictAll()
    }

    private fun key(pageIndex: Int, scale: Float) = "$pageIndex@${"%.2f".format(scale)}"
}
