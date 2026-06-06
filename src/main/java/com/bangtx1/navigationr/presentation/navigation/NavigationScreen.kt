package com.bangtx1.navigationr.presentation.navigation

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.*
import androidx.car.app.navigation.model.MapController
import androidx.car.app.navigation.model.MapWithContentTemplate
import com.bangtx1.navigationr.presentation.map.MapHost
import kotlin.math.roundToInt

class NavigationScreen(
    carContext: CarContext,
    private val mapHost: MapHost,
    private val destinationName: String
) : Screen(carContext) {

    private var listenerRegistered = false
    private val listener: () -> Unit = { invalidate() }

    override fun onGetTemplate(): Template {
        if (!listenerRegistered) {
            listenerRegistered = true
            mapHost.addListener(listener)
        }

        val nav = mapHost.getState().nav
        if (nav == null || nav.steps.isEmpty()) {
            cleanupListener()
            return MessageTemplate.Builder("No active navigation.")
                .setHeader(
                    Header.Builder()
                        .setTitle("Navigation")
                        .setStartHeaderAction(Action.BACK)
                        .build()
                )
                .build()
        }

        val idx = nav.stepIndex.coerceIn(0, nav.steps.lastIndex)
        val step = nav.steps[idx]

        val pane = Pane.Builder()
            .addRow(
                Row.Builder()
                    .setTitle(step.instruction.ifBlank { "Continue" })
                    .addText("${formatMeters(step.distanceMeters)} • Step ${idx + 1}/${nav.steps.size}")
                    .build()
            )
            .addRow(
                Row.Builder()
                    .setTitle("Destination")
                    .addText(destinationName)
                    .build()
            )
            .addRow(
                Row.Builder()
                    .setTitle("Remaining")
                    .addText("${formatMeters(nav.remainingDistanceMeters)} • ${formatDuration(nav.remainingDurationSec)}")
                    .build()
            )
            .build()

        val content = PaneTemplate.Builder(pane)
            .setHeader(
                Header.Builder()
                    .setTitle("Navigation")
                    .setStartHeaderAction(Action.BACK) // NO onClick here
                    .build()
            )
            .build()

        val exitAction = Action.Builder()
            .setTitle("Exit")
            .setOnClickListener {
                mapHost.stopNavigation()
                cleanupListener()
                screenManager.pop()
            }
            .build()

        val actionStrip = ActionStrip.Builder()
            .addAction(exitAction)
            .build()

        return MapWithContentTemplate.Builder()
            .setContentTemplate(content)
            .setActionStrip(actionStrip)
            .setMapController(MapController.Builder().build())
            .build()
    }

    private fun cleanupListener() {
        if (!listenerRegistered) return
        mapHost.removeListener(listener)
        listenerRegistered = false
    }

    private fun formatMeters(meters: Int): String {
        return if (meters < 1000) "${meters} m"
        else "${((meters / 1000.0) * 10).roundToInt() / 10.0} km"
    }

    private fun formatDuration(totalSec: Int): String {
        val sec = totalSec.coerceAtLeast(0)
        val h = sec / 3600
        val m = (sec % 3600) / 60
        return if (h > 0) "${h} hr ${m} min" else "${m} min"
    }
}