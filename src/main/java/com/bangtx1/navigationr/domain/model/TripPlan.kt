package com.bangtx1.navigationr.domain.model

data class TripPlan (
    val Destination: String,
    val stop: MutableList<Place> = mutableListOf()
)