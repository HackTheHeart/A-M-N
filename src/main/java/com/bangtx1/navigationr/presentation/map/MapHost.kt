package com.bangtx1.navigationr.presentation.map

import android.graphics.Rect
import android.util.Log
import androidx.car.app.AppManager
import androidx.car.app.CarContext
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import com.bangtx1.navigationr.data.tiles.TileRepository
import com.bangtx1.navigationr.domain.model.CameraPosition
import com.bangtx1.navigationr.domain.model.LatLng
import com.bangtx1.navigationr.domain.model.NavState
import com.bangtx1.navigationr.domain.model.NavStep
import com.bangtx1.navigationr.domain.model.RoutePreview
import com.bangtx1.navigationr.map.projection.WebMercator
import com.bangtx1.navigationr.map.render.CarSurfaceMapRenderer
import com.bangtx1.navigationr.navigation.engine.NavigationEngine

private const val MIN_ZOOM = 1
private const val MAX_ZOOM = 20
class MapHost(
    private val carContext: CarContext,
    private val tileRepo: TileRepository,
    initialState: MapState = MapState()
) {
    @Volatile private var followCar: Boolean = true
    private val renderer = CarSurfaceMapRenderer(tileRepo)
    private val coordinator = MapRenderCoordinator(renderer)
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    @Volatile private var scheduled = false
    @Volatile
    private var state: MapState = initialState

    private val surfaceCallback = object : SurfaceCallback {
        override fun onSurfaceAvailable(surfaceContainer: SurfaceContainer) {
            val s = surfaceContainer.surface
            if (s == null || !s.isValid) {
                Log.w("NavR", "Surface null/invalid; cannot attach")
                return
            }
            Log.i("NavR", "Surface available w=${surfaceContainer.width} h=${surfaceContainer.height}")
            renderer.attach(s, surfaceContainer.width, surfaceContainer.height)
            render()
        }

        override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) {
            Log.i("NavR", "Surface destroyed")
            renderer.detach()
        }

        override fun onVisibleAreaChanged(visibleArea: Rect) {
            Log.d("NavR", "visibleArea=$visibleArea")
        }

        override fun onStableAreaChanged(stableArea: Rect) {
            Log.d("NavR", "stableArea=$stableArea")
        }

        override fun onScroll(distanceX: Float, distanceY: Float) {
            // Pan the camera by screen-pixel deltas in world pixel space.
            Log.i("NavR", "onScroll dx=$distanceX dy=$distanceY")
            val cam = state.camera
            val (cx, cy) = WebMercator.latLngToWorldPx(cam.center, cam.zoom)

            // Sign: this matches AOSP sample (centerX - distanceX).
            val newCx = cx - distanceX.toDouble()
            val newCy = cy - distanceY.toDouble()

            val newCenter = WebMercator.worldPxToLatLng(newCx, newCy, cam.zoom)
            val clamped = clampToRadiusMeters(state.clampCenter, state.clampRadiusMeters, newCenter)

            state = state.copy(camera = cam.copy(center = clamped))
            render()
        }

        override fun onFling(velocityX: Float, velocityY: Float) {}
        override fun onScale(focusX: Float, focusY: Float, scaleFactor: Float) {
            Log.i("NavR", "onScale focus=($focusX,$focusY) factor=$scaleFactor")
        }
    }

    fun start() {
        Log.i("NavR", "MapHost.start -> register SurfaceCallback")
        carContext.getCarService(AppManager::class.java).setSurfaceCallback(surfaceCallback)
    }

    fun stop() {
        Log.i("NavR", "MapHost.stop -> clear SurfaceCallback")
        carContext.getCarService(AppManager::class.java).setSurfaceCallback(null)
        renderer.detach()
    }

    fun getState(): MapState = state

    fun setMarkers(markers: List<LatLng>, renderNow: Boolean = true) {
        state = state.copy(markers = markers)
        if (renderNow) render()
    }

    fun setCamera(camera: CameraPosition, renderNow: Boolean = true) {
        state = state.copy(camera = camera)
        if (renderNow) render()
    }

    fun focusTo(target: LatLng, zoom: Int? = null, renderNow: Boolean = true) {
        val clamped = clampToRadiusMeters(state.clampCenter, state.clampRadiusMeters, target)
        val newCam = state.camera.copy(center = clamped, zoom = zoom ?: state.camera.zoom)
        state = state.copy(camera = newCam, markers = listOf(target))
        if (renderNow) render()
    }

    fun render() {
        coordinator.render(state)
    }

    // --- clamp helpers (unchanged) ---
    private fun clampToRadiusMeters(center: LatLng, radiusMeters: Double, target: LatLng): LatLng {
        val d = haversineMeters(center, target)
        if (d <= radiusMeters) return target
        val bearing = bearingRad(center, target)
        return destination(center, bearing, radiusMeters)
    }

    private fun haversineMeters(a: LatLng, b: LatLng): Double {
        val R = 6371000.0
        val lat1 = Math.toRadians(a.lat)
        val lat2 = Math.toRadians(b.lat)
        val dLat = lat2 - lat1
        val dLng = Math.toRadians(b.lng - a.lng)
        val s = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
                kotlin.math.cos(lat1) * kotlin.math.cos(lat2) *
                kotlin.math.sin(dLng / 2) * kotlin.math.sin(dLng / 2)
        return 2 * R * kotlin.math.asin(kotlin.math.sqrt(s))
    }

    private fun bearingRad(a: LatLng, b: LatLng): Double {
        val lat1 = Math.toRadians(a.lat)
        val lat2 = Math.toRadians(b.lat)
        val dLng = Math.toRadians(b.lng - a.lng)
        val y = kotlin.math.sin(dLng) * kotlin.math.cos(lat2)
        val x = kotlin.math.cos(lat1) * kotlin.math.sin(lat2) -
                kotlin.math.sin(lat1) * kotlin.math.cos(lat2) * kotlin.math.cos(dLng)
        return kotlin.math.atan2(y, x)
    }

    private fun destination(start: LatLng, bearingRad: Double, distanceMeters: Double): LatLng {
        val R = 6371000.0
        val δ = distanceMeters / R
        val θ = bearingRad
        val φ1 = Math.toRadians(start.lat)
        val λ1 = Math.toRadians(start.lng)

        val sinφ2 = kotlin.math.sin(φ1) * kotlin.math.cos(δ) +
                kotlin.math.cos(φ1) * kotlin.math.sin(δ) * kotlin.math.cos(θ)
        val φ2 = kotlin.math.asin(sinφ2)

        val y = kotlin.math.sin(θ) * kotlin.math.sin(δ) * kotlin.math.cos(φ1)
        val x = kotlin.math.cos(δ) - kotlin.math.sin(φ1) * kotlin.math.sin(φ2)
        val λ2 = λ1 + kotlin.math.atan2(y, x)

        return LatLng(Math.toDegrees(φ2), Math.toDegrees(λ2))
    }

    fun zoomBy(delta: Int, renderNow: Boolean = true) {
        val cam = state.camera
        val newZoom = (cam.zoom + delta).coerceIn(MIN_ZOOM, MAX_ZOOM)
        if (newZoom == cam.zoom) return
        state = state.copy(camera = cam.copy(zoom = newZoom))
        if (renderNow) render()
    }

    fun panByScreenPx(dx: Int, dy: Int, renderNow: Boolean = true) {
        val cam = state.camera
        val (cx, cy) = WebMercator.latLngToWorldPx(cam.center, cam.zoom)

        val newCx = cx + dx
        val newCy = cy + dy

        val newCenter = WebMercator.worldPxToLatLng(newCx, newCy, cam.zoom)
        val clamped = clampToRadiusMeters(state.clampCenter, state.clampRadiusMeters, newCenter)

        state = state.copy(camera = cam.copy(center = clamped))
        if (renderNow) render()
    }

    fun scheduleRender() {
        if (scheduled) return
        scheduled = true
        handler.postDelayed({
            scheduled = false
            render()
            notifyChanged()
        }, 16)
    }

    fun setFollowCar(enabled: Boolean, renderNow: Boolean = true) {
        followCar = enabled
        if (renderNow) render()
    }

    fun updateCarPose(loc: LatLng, bearingDeg: Float?, renderNow: Boolean = true) {
        val cam = state.camera
        val newCam = if (followCar) cam.copy(center = loc) else cam
        state = state.copy(
            carLocation = loc,
            carBearingDeg = bearingDeg,
            camera = newCam
        )
        val nav = state.nav
        if (nav != null) {
            val updated = NavigationEngine.update(nav, loc)
            state = state.copy(nav = updated)
        }
        if (renderNow) scheduleRender()
    }

    fun startNavigation(
        destination: LatLng,
        overviewPolyline: List<LatLng>,
        steps: List<NavStep>,
        totalDistanceMeters: Int,
        totalDurationSec: Int
    ) {
        setFollowCar(true, renderNow = false)
        state = state.copy(
            routePolyline = overviewPolyline,
            nav = NavState(
                destination = destination,
                steps = steps,
                stepIndex = 0,
                remainingDistanceMeters = totalDistanceMeters,
                remainingDurationSec = totalDurationSec
            )
        )
        scheduleRender()
    }

    fun stopNavigation() {
        state = state.copy(routePolyline = emptyList(), nav = null)
        scheduleRender()
    }

    fun setRoutePreview(preview: RoutePreview) {
        setFollowCar(false, renderNow = false)
        state = state.copy(
            routePreview = preview,
            routePolyline = preview.overviewPolyline, // reuse existing routePolyline for renderer
            nav = null // ensure not navigating yet
        )
        scheduleRender()
    }

    fun clearRoutePreview() {
        state = state.copy(routePreview = null, routePolyline = emptyList())
        scheduleRender()
    }
    private val listeners = mutableSetOf<() -> Unit>()

    fun addListener(l: () -> Unit) { listeners.add(l) }
    fun removeListener(l: () -> Unit) { listeners.remove(l) }

    private fun notifyChanged() { listeners.forEach { it.invoke() } }
}