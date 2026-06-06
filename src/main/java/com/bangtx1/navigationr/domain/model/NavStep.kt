package com.bangtx1.navigationr.domain.model

data class NavStep (
    val start: LatLng,
    val end: LatLng,
    val instruction: String,
    val distanceMeters: Int,
    val durationSec: Int
)