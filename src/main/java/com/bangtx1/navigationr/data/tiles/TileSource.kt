package com.bangtx1.navigationr.data.tiles

import com.bangtx1.navigationr.domain.model.TileId

fun interface TileSource {
    fun url(tile: TileId): String
}