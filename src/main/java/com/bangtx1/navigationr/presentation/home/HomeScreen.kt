package com.bangtx1.navigationr.presentation.home

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.*
import androidx.car.app.navigation.model.MapController
import androidx.car.app.navigation.model.MapWithContentTemplate
import com.bangtx1.navigationr.presentation.map.MapHost
import com.bangtx1.navigationr.presentation.map.PanPadScreen
import com.bangtx1.navigationr.presentation.search.SearchScreen
import okhttp3.OkHttpClient

class HomeScreen(
    carContext: CarContext,
    private val mapHost: MapHost,
    private val okHttp: OkHttpClient
) : Screen(carContext) {

    override fun onGetTemplate(): Template {
        val state = mapHost.getState()

        val header = Header.Builder()
            .setTitle("NavigationR")
            .setStartHeaderAction(Action.APP_ICON)
            .build()

        val list = ItemList.Builder()
            .addItem(Row.Builder().setTitle("Recents").addText("Empty").build())
            .addItem(
                Row.Builder()
                    .setTitle("Favorites")
                    .addText("Công viên Cầu Giấy")
                    .setOnClickListener { mapHost.focusTo(state.clampCenter, zoom = 18) }
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle("Saved")
                    .addText("Stay/Home + Work")
                    .setOnClickListener {
                        screenManager.push(SavedScreen(carContext, mapHost, okHttp))
                    }
                    .build()
            )
            .build()

        val contentTemplate = ListTemplate.Builder()
            .setHeader(header)
            .setSingleList(list)
            .build()

        val actionStrip = ActionStrip.Builder()
            .addAction(
                Action.Builder()
                    .setTitle("Search")
                    .setOnClickListener { screenManager.push(SearchScreen(carContext, mapHost /*, okHttp nếu SearchScreen cần */)) }
                    .build()
            )
            .addAction(Action.Builder().setTitle("+").setOnClickListener { mapHost.zoomBy(+1) }.build())
            .addAction(Action.Builder().setTitle("-").setOnClickListener { mapHost.zoomBy(-1) }.build())
            .addAction(
                Action.Builder()
                    .setTitle("Pan")
                    .setOnClickListener { screenManager.push(PanPadScreen(carContext, mapHost)) }
                    .build()
            )
            .build()

        return MapWithContentTemplate.Builder()
            .setContentTemplate(contentTemplate)
            .setActionStrip(actionStrip)
            .setMapController(MapController.Builder().build())
            .build()
    }
}