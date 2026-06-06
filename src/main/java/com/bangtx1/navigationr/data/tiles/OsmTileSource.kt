package com.bangtx1.navigationr.data.tiles

import com.bangtx1.navigationr.domain.model.TileId

class OsmTileSource : TileSource {
    override fun url(tile: TileId): String =
        "https://tile.openstreetmap.org/${tile.z}/${tile.x}/${tile.y}.png"
}