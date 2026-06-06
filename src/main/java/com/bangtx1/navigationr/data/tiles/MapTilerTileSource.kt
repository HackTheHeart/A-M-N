package com.bangtx1.navigationr.data.tiles

import com.bangtx1.navigationr.BuildConfig
import com.bangtx1.navigationr.domain.model.TileId

/**
 * MapTiler raster tiles (512px).
 *
 * Styles you can use (common):
 * - streets
 * - basic
 * - topo
 * - satellite
 *
 * Docs: https://docs.maptiler.com/cloud/api/
 */
class MapTilerTileSource(
    private val style: String = "streets"
) : TileSource {

    override fun url(tile: TileId): String {
        // PNG raster tiles
        return "https://api.maptiler.com/maps/$style/${tile.z}/${tile.x}/${tile.y}.png?key=${BuildConfig.API_KEY}"
    }
}