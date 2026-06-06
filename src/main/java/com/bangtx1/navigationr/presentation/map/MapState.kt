package com.bangtx1.navigationr.presentation.map

import com.bangtx1.navigationr.domain.model.CameraPosition
import com.bangtx1.navigationr.domain.model.LatLng
import com.bangtx1.navigationr.domain.model.NavState
import com.bangtx1.navigationr.domain.model.RoutePreview

data class MapState(
    val camera: CameraPosition = CameraPosition(
        center = LatLng(21.0306, 105.7912),
        zoom = 15
    ),
    val clampCenter: LatLng = LatLng(21.0306, 105.7912),
    val clampRadiusMeters: Double = 3000.0,
    val markers: List<LatLng> = emptyList(),
    val nav: NavState? = null,
    val routePreview: RoutePreview? = null,
    val carLocation: LatLng? = null,
    val carBearingDeg: Float? = null,
    val routePolyline: List<LatLng> = emptyList()
)