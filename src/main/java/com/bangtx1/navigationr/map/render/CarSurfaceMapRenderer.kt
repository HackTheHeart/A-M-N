package com.bangtx1.navigationr.map.render

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.util.Log
import android.view.Surface
import com.bangtx1.navigationr.data.tiles.TileRepository
import com.bangtx1.navigationr.map.projection.WebMercator
import com.bangtx1.navigationr.map.tiles.TileCalculator
import com.bangtx1.navigationr.presentation.map.MapState
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.withLock

class CarSurfaceMapRenderer(
    private val tileRepo: TileRepository
) {
    companion object {
        private const val TILE_SIZE_PX = 512
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val renderMutex = kotlinx.coroutines.sync.Mutex()

    @Volatile private var surface: Surface? = null
    @Volatile private var viewportW: Int = 0
    @Volatile private var viewportH: Int = 0
    @Volatile private var latestState: MapState? = null

    private val DEBUG_LOG_TILE_SIZE = false
    private val DEBUG_DRAW_BORDERS = false
    private val DEBUG_DRAW_LABELS = false

    private val routePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(80, 170, 255)
        style = Paint.Style.STROKE
        strokeWidth = 12f
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }

    private val carPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    private val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        // for smoother during pan; set false if you prefer crisp pixels
        isFilterBitmap = true
    }
    private val borderPaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.MAGENTA
        isAntiAlias = false
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.RED
        textSize = 20f
    }
    private val crossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.RED
        strokeWidth = 3f
    }

    // Marker paints
    private val markerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.CYAN
        style = Paint.Style.FILL
    }
    private val markerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }

    private val dstRect = Rect()

    fun attach(surface: Surface, width: Int, height: Int) {
        this.surface = surface
        viewportW = width
        viewportH = height
        requestRender()
    }

    fun detach() { surface = null }

    fun renderOnce(state: MapState) {
        latestState = state
        requestRender()
    }

    fun requestRender() {
        val state = latestState ?: return
        val s = surface ?: return
        if (!s.isValid) return
        if (viewportW <= 0 || viewportH <= 0) return

        scope.launch {
            renderMutex.withLock {
                draw(s, state)
            }
        }
    }

    private suspend fun draw(surface: Surface, state: MapState) {
        val camera = state.camera
        val tiles = TileCalculator.visibleTiles(camera, viewportW, viewportH)

        tileRepo.prefetch(tiles)

        val (cx, cy) = WebMercator.latLngToWorldPx(camera.center, camera.zoom)
        val leftWorld = cx - viewportW / 2.0
        val topWorld = cy - viewportH / 2.0

        val canvas: Canvas = try {
            surface.lockCanvas(null)
        } catch (t: Throwable) {
            Log.e("NavR", "lockCanvas failed", t)
            return
        }

        try {
            canvas.drawColor(Color.rgb(30, 30, 30))

            var hits = 0
            var logged = 0
            for (tile in tiles) {
                val bmp = tileRepo.getCachedTile(tile) ?: continue
                if (bmp != null) hits++

                if (DEBUG_LOG_TILE_SIZE && logged < 5) {
                    Log.i("NavR", "tile=${tile.z}/${tile.x}/${tile.y} bmp=${bmp.width}x${bmp.height}")
                    logged++
                }

                val (tileWorldX, tileWorldY) = WebMercator.tileXYToWorldPxOrigin(tile.x, tile.y)
                val left = (tileWorldX - leftWorld).toInt()
                val top = (tileWorldY - topWorld).toInt()
                dstRect.set(left, top, left + TILE_SIZE_PX, top + TILE_SIZE_PX)

                canvas.drawBitmap(bmp, null, dstRect, tilePaint)

                if (DEBUG_DRAW_BORDERS) canvas.drawRect(dstRect, borderPaint)
                if (DEBUG_DRAW_LABELS) canvas.drawText("${tile.z}/${tile.x}/${tile.y}", left + 6f, top + 24f, textPaint)
            }
            Log.i("NavR", "frame tiles=${tiles.size} cacheHits=$hits")

            drawRoute(canvas, state, camera.zoom, leftWorld, topWorld)
            drawCar(canvas, state, camera.zoom, leftWorld, topWorld)

            // ---- Markers layer ----
            for (m in state.markers) {
                val (mx, my) = WebMercator.latLngToWorldPx(m, camera.zoom)
                val sx = (mx - leftWorld).toFloat()
                val sy = (my - topWorld).toFloat()

                // simple pin: ring + dot
                canvas.drawCircle(sx, sy, 18f, markerStroke)
                canvas.drawCircle(sx, sy, 12f, markerFill)
            }

            // Center crosshair
            val cxScreen = viewportW / 2f
            val cyScreen = viewportH / 2f
            canvas.drawLine(cxScreen - 12, cyScreen, cxScreen + 12, cyScreen, crossPaint)
            canvas.drawLine(cxScreen, cyScreen - 12, cxScreen, cyScreen + 12, crossPaint)
        } finally {
            surface.unlockCanvasAndPost(canvas)
        }
    }

    private fun drawRoute(
        canvas: Canvas,
        state: MapState,
        zoom: Int,
        leftWorld: Double,
        topWorld: Double
    ) {
        val pts = state.routePolyline
        if (pts.size < 2) return

        val path = android.graphics.Path()
        pts.forEachIndexed { idx, ll ->
            val (wx, wy) = WebMercator.latLngToWorldPx(ll, zoom)
            val sx = (wx - leftWorld).toFloat()
            val sy = (wy - topWorld).toFloat()
            if (idx == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
        }
        canvas.drawPath(path, routePaint)
    }

    private fun drawCar(
        canvas: Canvas,
        state: MapState,
        zoom: Int,
        leftWorld: Double,
        topWorld: Double
    ) {
        val car = state.carLocation ?: return
        val (wx, wy) = WebMercator.latLngToWorldPx(car, zoom)
        val cx = (wx - leftWorld).toFloat()
        val cy = (wy - topWorld).toFloat()

        val bearing = (state.carBearingDeg ?: 0f)

        // Triangle pointing up (0 deg = north), then rotate to bearing
        val size = 26f
        val half = size / 2f

        val path = android.graphics.Path().apply {
            moveTo(cx, cy - size)          // tip
            lineTo(cx - half, cy + half)   // left
            lineTo(cx + half, cy + half)   // right
            close()
        }

        canvas.save()
        canvas.rotate(bearing, cx, cy)
        canvas.drawPath(path, carFill)
        canvas.drawPath(path, carStroke)
        canvas.restore()
    }

    private val carFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    private val carStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(40, 140, 255)
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
}