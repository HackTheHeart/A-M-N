package com.bangtx1.navigationr.domain.model

data class Route (
    val id: String,
    val summary: String,
    val distanceMeters: Int,
    val durationSeconds: Int,
    val step: List<RouteStep>
)