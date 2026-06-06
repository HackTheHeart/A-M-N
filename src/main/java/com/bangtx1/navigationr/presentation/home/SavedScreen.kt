package com.bangtx1.navigationr.presentation.home

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.*
import androidx.car.app.navigation.model.MapController
import androidx.car.app.navigation.model.MapWithContentTemplate
import com.bangtx1.navigationr.domain.model.LatLng
import com.bangtx1.navigationr.domain.model.SimplePlace
import com.bangtx1.navigationr.presentation.map.MapHost
import com.bangtx1.navigationr.presentation.place.PlaceDetailsScreen
import okhttp3.OkHttpClient

class SavedScreen(
    carContext: CarContext,
    private val mapHost: MapHost,
    private val okHttp: OkHttpClient
) : Screen(carContext) {

    override fun onGetTemplate(): Template {
        val header = Header.Builder()
            .setTitle("Saved")
            .setStartHeaderAction(Action.BACK)
            .build()

        val stay = SimplePlace(
            id = "stay-hnue",
            name = "Đại học Sư phạm Hà Nội",
            address = "136 Xuân Thủy, Cầu Giấy, Hà Nội",
            latLng = LatLng(21.03727, 105.78256)
        )

        val work = SimplePlace(
            id = "work-viettel",
            name = "Viettel Complex Duy Tân",
            address = "Duy Tân, Cầu Giấy, Hà Nội",
            latLng = LatLng(21.0289, 105.7826)
        )

        val office = SimplePlace(
            id = "work-flc-pham-hung",
            name = "FLC Landmark Tower",
            address = "Lê Đức Thọ, Mỹ Đình 2, Nam Từ Liêm, Hà Nội",
            latLng = LatLng(21.02806, 105.76873)
        )

        val building = SimplePlace(
            id = "viettel-hq",
            name = "Tập đoàn Viettel",
            address = "1 Trần Hữu Dực, Nam Từ Liêm, Hà Nội",
            latLng = LatLng(21.02863, 105.78198)
        )

        val park = SimplePlace(
            id = "cau-giay-park",
            name = "Công viên hồ điều hoà Cầu Giấy",
            address = "Thành Thái, Dịch Vọng, Cầu Giấy, Hà Nội",
            latLng = LatLng(21.03072, 105.79083)
        )

        val hanoiZoo = SimplePlace(
            id = "hanoi-zoo",
            name = "Vườn Thú Hà Nội",
            address = "Đ. Bưởi, Giảng Võ, Hà Nội 100000, Việt Nam",
            latLng = LatLng(21.03378, 105.81398)
        )

        fun openDetails(p: SimplePlace) {
            mapHost.focusTo(p.latLng, zoom = 18)
            screenManager.push(PlaceDetailsScreen(carContext, mapHost, p, okHttp))
        }

        val list = ItemList.Builder()
            .addItem(Row.Builder().setTitle("Stay").addText(stay.name).setOnClickListener { openDetails(stay) }.build())
            .addItem(Row.Builder().setTitle("Work").addText(work.name).setOnClickListener { openDetails(work) }.build())
            .addItem(Row.Builder().setTitle("Office").addText(office.name).setOnClickListener { openDetails(office) }.build())
            .addItem(Row.Builder().setTitle("Building").addText(building.name).setOnClickListener { openDetails(building) }.build())
            .addItem(Row.Builder().setTitle("Park").addText(park.name).setOnClickListener { openDetails(park) }.build())
            .addItem(Row.Builder().setTitle("Zoo").addText(hanoiZoo.name).setOnClickListener { openDetails(hanoiZoo) }.build())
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