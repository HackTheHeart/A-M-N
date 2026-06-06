package com.bangtx1.navigationr.map.projection

import com.bangtx1.navigationr.domain.model.LatLng
import kotlin.math.*

object WebMercator {
    const val TILE_SIZE = 512.0
    private const val MIN_LAT = -85.05112878
    private const val MAX_LAT = 85.05112878

    fun latLngToWorldPx(latLng: LatLng, zoom: Int): Pair<Double, Double> {
        val lat = latLng.lat.coerceIn(MIN_LAT, MAX_LAT)
        val sinLat = sin(lat * Math.PI / 180.0)
        val scale = (1 shl zoom) * TILE_SIZE

        val x = (latLng.lng + 180.0) / 360.0 * scale
        val y = (0.5 - ln((1 + sinLat) / (1 - sinLat)) / (4 * Math.PI)) * scale
        return x to y
    }

    /** Inverse of [latLngToWorldPx]. */
    fun worldPxToLatLng(worldX: Double, worldY: Double, zoom: Int): LatLng {
        val scale = (1 shl zoom) * TILE_SIZE
        val xNorm = worldX / scale
        val yNorm = worldY / scale

        val lng = xNorm * 360.0 - 180.0

        val latRad = atan(sinh(Math.PI * (1.0 - 2.0 * yNorm)))
        val lat = latRad * 180.0 / Math.PI

        return LatLng(lat.coerceIn(MIN_LAT, MAX_LAT), lng)
    }

    fun worldPxToTileXY(worldX: Double, worldY: Double): Pair<Int, Int> {
        val tx = floor(worldX / TILE_SIZE).toInt()
        val ty = floor(worldY / TILE_SIZE).toInt()
        return tx to ty
    }

    fun tileXYToWorldPxOrigin(tileX: Int, tileY: Int): Pair<Double, Double> {
        return tileX * TILE_SIZE to tileY * TILE_SIZE
    }

    fun numTiles(zoom: Int): Int = 1 shl zoom
}