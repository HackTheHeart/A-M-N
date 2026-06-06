package com.bangtx1.navigationr.presentation.place

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.*
import androidx.car.app.navigation.model.MapController
import androidx.car.app.navigation.model.MapWithContentTemplate
import com.bangtx1.navigationr.domain.model.DirectionsResult
import com.bangtx1.navigationr.domain.model.RoutePreview
import com.bangtx1.navigationr.domain.model.SimplePlace
import com.bangtx1.navigationr.navigation.Directions.GoogleDirectionsClient
import com.bangtx1.navigationr.presentation.map.MapHost
import com.bangtx1.navigationr.presentation.navigation.NavigationScreen
import kotlinx.coroutines.*
import okhttp3.OkHttpClient

class PlaceDetailsScreen(
    carContext: CarContext,
    private val mapHost: MapHost,
    private val place: SimplePlace,
    private val okHttp: OkHttpClient,
) : Screen(carContext) {

    private val directionsClient = GoogleDirectionsClient(okHttp = okHttp)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var previewRequested = false
    private var previewLoading = false
    private var previewError: String? = null

    private var cachedDirections: DirectionsResult? = null

    init {
        mapHost.focusTo(place.latLng, zoom = 18, renderNow = true)
    }

    override fun onGetTemplate(): Template {
        val origin = mapHost.getState().carLocation

        // ----- auto preview once -----
        if (!previewRequested && origin != null) {
            previewRequested = true
            previewLoading = true
            previewError = null

            scope.launch {
                try {
                    val result = withContext(Dispatchers.IO) {
                        directionsClient.route(origin, place.latLng)
                    }
                    cachedDirections = result

                    mapHost.setRoutePreview(
                        RoutePreview(
                            destination = place.latLng,
                            overviewPolyline = result.overviewPolyline,
                            totalDistanceMeters = result.totalDistanceMeters,
                            totalDurationSec = result.totalDurationSec
                        )
                    )
                } catch (t: Throwable) {
                    previewError = t.message ?: t.javaClass.simpleName
                } finally {
                    previewLoading = false
                    invalidate()
                }
            }
        }

        val preview = mapHost.getState().routePreview
        val previewText = when {
            origin == null -> "Waiting for GPS…"
            previewLoading -> "Calculating route…"
            previewError != null -> "Route error: $previewError"
            preview != null -> "${formatMeters(preview.totalDistanceMeters)} • ${formatDuration(preview.totalDurationSec)}"
            else -> "No route preview"
        }

        val pane = Pane.Builder()
            .addRow(Row.Builder().setTitle(place.name).addText(place.address).build())
            .addRow(Row.Builder().setTitle("Route").addText(previewText).build())
            .addRow(
                Row.Builder()
                    .setTitle("Car location")
                    .addText(origin?.let { "${it.lat}, ${it.lng}" } ?: "Unknown")
                    .build()
            )
            .build()

        val navigateAction = Action.Builder()
            .setTitle("Navigate")
            .setOnClickListener {
                val carLoc = mapHost.getState().carLocation
                if (carLoc == null) {
                    screenManager.push(MessageScreen(carContext, "Waiting for GPS…"))
                    return@setOnClickListener
                }

                // Prefer cached preview result to avoid second API call
                val cached = cachedDirections
                if (cached != null) {
                    mapHost.startNavigation(
                        destination = place.latLng,
                        overviewPolyline = cached.overviewPolyline,
                        steps = cached.steps,
                        totalDistanceMeters = cached.totalDistanceMeters,
                        totalDurationSec = cached.totalDurationSec
                    )
                    screenManager.push(NavigationScreen(carContext, mapHost, place.name))
                    return@setOnClickListener
                }

                // Fallback: if preview not ready but user presses Navigate
                scope.launch {
                    try {
                        val result = withContext(Dispatchers.IO) {
                            directionsClient.route(carLoc, place.latLng)
                        }
                        mapHost.startNavigation(
                            destination = place.latLng,
                            overviewPolyline = result.overviewPolyline,
                            steps = result.steps,
                            totalDistanceMeters = result.totalDistanceMeters,
                            totalDurationSec = result.totalDurationSec
                        )
                        screenManager.push(NavigationScreen(carContext, mapHost, place.name))
                    } catch (t: Throwable) {
                        screenManager.push(
                            MessageScreen(
                                carContext,
                                "Directions failed: ${t.message ?: t.javaClass.simpleName}"
                            )
                        )
                    }
                }
            }
            .build()

        val actionStrip = ActionStrip.Builder()
            .addAction(navigateAction)
            .build()

        val content = PaneTemplate.Builder(pane)
            .setHeader(
                Header.Builder()
                    .setTitle(place.name)
                    .setStartHeaderAction(Action.BACK)
                    .build()
            )
            .build()

        return MapWithContentTemplate.Builder()
            .setContentTemplate(content)
            .setActionStrip(actionStrip)
            .setMapController(MapController.Builder().build())
            .build()
    }

    private fun formatMeters(meters: Int): String =
        if (meters < 1000) "${meters} m" else String.format("%.1f km", meters / 1000.0)

    private fun formatDuration(totalSec: Int): String {
        val sec = totalSec.coerceAtLeast(0)
        val h = sec / 3600
        val m = (sec % 3600) / 60
        return if (h > 0) "${h} hr ${m} min" else "${m} min"
    }
}

private class MessageScreen(carContext: CarContext, private val msg: String) : Screen(carContext) {
    override fun onGetTemplate(): Template {
        return MessageTemplate.Builder(msg)
            .setHeader(
                Header.Builder()
                    .setTitle("NavigationR")
                    .setStartHeaderAction(Action.BACK)
                    .build()
            )
            .build()
    }
}