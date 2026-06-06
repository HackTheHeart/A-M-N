package com.bangtx1.navigationr.data.tiles

import android.graphics.Bitmap
import android.util.LruCache
import com.bangtx1.navigationr.domain.model.TileId

class MemoryTileCache(maxBytes: Int) : TileCache {
    private val lock = Any()
    private val cache = object : LruCache<String, Bitmap>(maxBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount
    }

    private fun k(t: TileId) = "${t.z}/${t.x}/${t.y}"

    override fun get(tile: TileId): Bitmap? = synchronized(lock) { cache.get(k(tile))}
    override fun put(tile: TileId, bmp: Bitmap) {
        synchronized(lock) { cache.put(k(tile), bmp) }
    }
}