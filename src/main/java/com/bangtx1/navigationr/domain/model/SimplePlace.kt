package com.bangtx1.navigationr.domain.model

data class SimplePlace(
    val id: String,
    val name: String,
    val address: String,
    val latLng: LatLng
)