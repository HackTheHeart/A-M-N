package com.bangtx1.navigationr.domain.model

data class IncidentReport (
    val type: IncidentType,
    val description: String,
    val timestampMs: Long = System.currentTimeMillis()
)