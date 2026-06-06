package com.bangtx1.navigationr.presentation.search

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.*
import androidx.car.app.navigation.model.MapController
import androidx.car.app.navigation.model.MapWithContentTemplate
import com.bangtx1.navigationr.presentation.map.MapHost

class SearchScreen(
    carContext: CarContext,
    private val mapHost: MapHost
) : Screen(carContext) {

    override fun onGetTemplate(): Template {
        val header = Header.Builder()
            .setTitle("Search")
            .setStartHeaderAction(Action.BACK)
            .build()

        val list = ItemList.Builder()
            .addItem(
                Row.Builder()
                    .setTitle("TODO: SearchTemplate + Google Places New")
                    .addText("Next step: implement search results + details")
                    .build()
            )
            .build()

        val content = ListTemplate.Builder()
            .setHeader(header)
            .setSingleList(list)
            .build()

        return MapWithContentTemplate.Builder()
            .setContentTemplate(content)
            .setMapController(MapController.Builder().build())
            .build()
    }
}