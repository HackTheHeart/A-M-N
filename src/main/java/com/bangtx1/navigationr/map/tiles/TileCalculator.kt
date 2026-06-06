package com.bangtx1.navigationr.map.tiles

import com.bangtx1.navigationr.domain.model.CameraPosition
import com.bangtx1.navigationr.domain.model.TileId
import com.bangtx1.navigationr.map.projection.WebMercator
import kotlin.math.ceil
import kotlin.math.floor

object TileCalculator {
    fun visibleTiles(camera: CameraPosition, viewportW: Int, viewportH: Int): List<TileId> {
        val (cx, cy) = WebMercator.latLngToWorldPx(camera.center, camera.zoom)

        val left = cx - viewportW / 2.0
        val top = cy - viewportH / 2.0
        val right = cx + viewportW / 2.0
        val bottom = cy + viewportH / 2.0

        val (minTx, minTy) = WebMercator.worldPxToTileXY(left, top)
        val (maxTx, maxTy) = WebMercator.worldPxToTileXY(right, bottom)

        val n = WebMercator.numTiles(camera.zoom)
        val tiles = ArrayList<TileId>()

        val pad = 1
        val startX = (floor(minTx.toDouble()).toInt() - pad).coerceIn(0, n - 1)
        val endX = (ceil(maxTx.toDouble()).toInt() + pad).coerceIn(0, n - 1)
        val startY = (floor(minTy.toDouble()).toInt() - pad).coerceIn(0, n - 1)
        val endY = (ceil(maxTy.toDouble()).toInt() + pad).coerceIn(0, n - 1)

        for (y in startY..endY) {
            for (x in startX..endX) {
                tiles.add(TileId(camera.zoom, x, y))
            }
        }
        return tiles
    }
}