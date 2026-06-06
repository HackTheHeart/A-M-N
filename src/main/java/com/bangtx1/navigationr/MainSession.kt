package com.bangtx1.navigationr

import android.content.Intent
import android.location.LocationManager
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.bangtx1.navigationr.data.tiles.MapTilerTileSource
import com.bangtx1.navigationr.data.tiles.MemoryTileCache
import com.bangtx1.navigationr.data.tiles.OkHttpTileRepository
import com.bangtx1.navigationr.location.CarLocationDataSource
import com.bangtx1.navigationr.presentation.home.HomeScreen
import com.bangtx1.navigationr.presentation.map.MapHost
import okhttp3.OkHttpClient

class MainSession : Session(), DefaultLifecycleObserver {
    private lateinit var mapHost: MapHost
    private var stopObserverAdded = false

    override fun onCreateScreen(intent: Intent): Screen {
        val okHttp = OkHttpClient.Builder().build()

        val lm = carContext.getSystemService(LocationManager::class.java)
        val locationDs = CarLocationDataSource(carContext, lm) { latLng, bearing ->
            mapHost.updateCarPose(latLng, bearing)
        }

        val tileCache = MemoryTileCache(maxBytes = 32 * 1024 * 1024)
        val tileRepo = OkHttpTileRepository(
            client = okHttp,
            source = MapTilerTileSource(style = "streets"),
            cache = tileCache
        ) {
            if (::mapHost.isInitialized) mapHost.scheduleRender()
        }

        mapHost = MapHost(carContext, tileRepo)
        mapHost.start()

        if (!stopObserverAdded) {
            stopObserverAdded = true
            lifecycle.addObserver(object : DefaultLifecycleObserver {
                override fun onDestroy(owner: LifecycleOwner) { mapHost.stop() }
                override fun onStart(owner: LifecycleOwner) { locationDs.start() }
                override fun onStop(owner: LifecycleOwner) { locationDs.stop() }
            })
        }

        android.util.Log.i("NavR", "MainSession.onCreateScreen -> start location NOW")
        locationDs.start()

        return HomeScreen(carContext, mapHost, okHttp)
    }
}