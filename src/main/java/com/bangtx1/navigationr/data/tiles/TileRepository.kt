package com.bangtx1.navigationr.data.tiles

import android.graphics.Bitmap
import com.bangtx1.navigationr.domain.model.TileId

interface TileRepository {
    fun getCachedTile(tile: TileId): Bitmap?
    fun prefetch(tiles: List<TileId>)
}