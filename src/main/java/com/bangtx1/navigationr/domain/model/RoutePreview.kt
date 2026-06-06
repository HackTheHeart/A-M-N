package com.bangtx1.navigationr.domain.model

data class RoutePreview(
    val destination: LatLng,
    val overviewPolyline: List<LatLng>,
    val totalDistanceMeters: Int,
    val totalDurationSec: Int
)