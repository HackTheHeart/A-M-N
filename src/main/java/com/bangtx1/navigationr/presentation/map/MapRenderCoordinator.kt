package com.bangtx1.navigationr.presentation.map

import android.util.Log
import com.bangtx1.navigationr.map.render.CarSurfaceMapRenderer

class MapRenderCoordinator(
    private val renderer: CarSurfaceMapRenderer
) {
    fun render(state: MapState) {
        Log.i("NavR", "render camera=${state.camera}")
        renderer.renderOnce(state)
    }

    fun onSurfaceAvailable() {
        renderer.requestRender()
    }
}