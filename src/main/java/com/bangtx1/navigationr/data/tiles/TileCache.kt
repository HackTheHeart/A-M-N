package com.bangtx1.navigationr.data.tiles

import android.graphics.Bitmap
import com.bangtx1.navigationr.domain.model.TileId

interface TileCache {
    fun get(tile: TileId): Bitmap?
    fun put(tile: TileId, bmp: Bitmap)
}