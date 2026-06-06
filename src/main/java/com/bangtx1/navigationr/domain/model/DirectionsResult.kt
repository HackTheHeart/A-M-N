package com.bangtx1.navigationr.domain.model

data class DirectionsResult(
    val overviewPolyline: List<LatLng>,
    val steps: List<NavStep>,
    val totalDistanceMeters: Int,
    val totalDurationSec: Int
)