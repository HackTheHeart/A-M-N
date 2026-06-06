package com.bangtx1.navigationr.domain.model

data class NavState (
    val destination: LatLng,
    val steps: List<NavStep>,
    val stepIndex: Int,
    val remainingDistanceMeters: Int,
    val remainingDurationSec: Int
)