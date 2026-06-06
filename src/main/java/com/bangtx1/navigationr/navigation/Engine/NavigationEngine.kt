package com.bangtx1.navigationr.navigation.engine

import com.bangtx1.navigationr.domain.model.LatLng
import com.bangtx1.navigationr.domain.model.NavState
import kotlin.math.*

object NavigationEngine {
    fun update(nav: NavState, car: LatLng): NavState {
        val idx = nav.stepIndex.coerceIn(0, nav.steps.lastIndex)
        val step = nav.steps[idx]
        val distToEnd = haversineMeters(car, step.end)

        var newIdx = idx
        if (distToEnd < 25 && idx < nav.steps.lastIndex) newIdx++

        // remaining = sum from newIdx..end
        var remDist = 0
        var remDur = 0
        for (i in newIdx..nav.steps.lastIndex) {
            remDist += nav.steps[i].distanceMeters
            remDur += nav.steps[i].durationSec
        }

        return nav.copy(stepIndex = newIdx, remainingDistanceMeters = remDist, remainingDurationSec = remDur)
    }

    private fun haversineMeters(a: LatLng, b: LatLng): Int {
        val R = 6371000.0
        val lat1 = Math.toRadians(a.lat)
        val lat2 = Math.toRadians(b.lat)
        val dLat = lat2 - lat1
        val dLng = Math.toRadians(b.lng - a.lng)
        val s = sin(dLat / 2) * sin(dLat / 2) +
                cos(lat1) * cos(lat2) *
                sin(dLng / 2) * sin(dLng / 2)
        val d = 2 * R * asin(sqrt(s))
        return d.toInt()
    }
}