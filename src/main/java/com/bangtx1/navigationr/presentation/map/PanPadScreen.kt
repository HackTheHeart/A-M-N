package com.bangtx1.navigationr.presentation.map

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.*
import androidx.car.app.navigation.model.MapController
import androidx.car.app.navigation.model.MapWithContentTemplate

class PanPadScreen(
    carContext: CarContext,
    private val mapHost: MapHost
) : Screen(carContext) {

    override fun onGetTemplate(): Template {
        val header = Header.Builder()
            .setTitle("Pan")
            .setStartHeaderAction(Action.BACK)
            .build()

        val content = MessageTemplate.Builder("Use arrows to pan the map.")
            .setHeader(header)
            .build()

        val step = 220

        val actionStrip = ActionStrip.Builder()
            .addAction(Action.Builder().setTitle("←").setOnClickListener { mapHost.panByScreenPx(-step, 0) }.build())
            .addAction(Action.Builder().setTitle("→").setOnClickListener { mapHost.panByScreenPx(+step, 0) }.build())
            .addAction(Action.Builder().setTitle("↑").setOnClickListener { mapHost.panByScreenPx(0, -step) }.build())
            .addAction(Action.Builder().setTitle("↓").setOnClickListener { mapHost.panByScreenPx(0, +step) }.build())
            .build()

        return MapWithContentTemplate.Builder()
            .setContentTemplate(content)
            .setActionStrip(actionStrip)
            .setMapController(MapController.Builder().build())
            .build()
    }
}