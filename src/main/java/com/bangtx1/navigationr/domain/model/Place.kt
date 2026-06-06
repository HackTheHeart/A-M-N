package com.bangtx1.navigationr.domain.model

data class Place (
    val id: String,
    val name: String,
    val address: String,
    val location: LatLng,
//    val category: String = "poi"
)