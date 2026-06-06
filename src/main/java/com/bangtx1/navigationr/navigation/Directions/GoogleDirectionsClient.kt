package com.bangtx1.navigationr.navigation.Directions

import android.text.Html
import com.bangtx1.navigationr.BuildConfig
import com.bangtx1.navigationr.domain.model.DirectionsResult
import com.bangtx1.navigationr.domain.model.LatLng
import com.bangtx1.navigationr.domain.model.NavStep
import com.bangtx1.navigationr.navigation.Polyline.Polyline
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

class GoogleDirectionsClient(
    private val okHttp: OkHttpClient
) {
    suspend fun route(origin: LatLng, dest: LatLng): DirectionsResult {
        val base = "https://maps.googleapis.com/maps/api/directions/json".toHttpUrl()
        val url = base.newBuilder()
            .addQueryParameter("origin", "${origin.lat},${origin.lng}")
            .addQueryParameter("destination", "${dest.lat},${dest.lng}")
            .addQueryParameter("mode", "driving")
            .addQueryParameter("key", BuildConfig.GOOGLE_API_KEY)
            .build()

        val req = Request.Builder().url(url).build()
        val respStr = okHttp.newCall(req).execute().use { r ->
            if (!r.isSuccessful) error("Directions HTTP ${r.code}")
            r.body?.string() ?: error("Directions empty body")
        }

        val root = JSONObject(respStr)
        val routes = root.getJSONArray("routes")
        if (routes.length() == 0) error("No routes")
        val route0 = routes.getJSONObject(0)

        val overviewEnc = route0.getJSONObject("overview_polyline").getString("points")
        val overview = Polyline.decode(overviewEnc)

        val legs = route0.getJSONArray("legs")
        val leg0 = legs.getJSONObject(0)

        val totalDist = leg0.getJSONObject("distance").getInt("value")
        val totalDur = leg0.getJSONObject("duration").getInt("value")

        val stepsJson = leg0.getJSONArray("steps")
        val steps = ArrayList<NavStep>(stepsJson.length())
        for (i in 0 until stepsJson.length()) {
            val s = stepsJson.getJSONObject(i)
            val start = s.getJSONObject("start_location")
            val end = s.getJSONObject("end_location")
            val htmlInstr = s.getString("html_instructions")
            val instr = Html.fromHtml(htmlInstr, Html.FROM_HTML_MODE_LEGACY).toString()

            steps.add(
                NavStep(
                    start = LatLng(start.getDouble("lat"), start.getDouble("lng")),
                    end = LatLng(end.getDouble("lat"), end.getDouble("lng")),
                    instruction = instr,
                    distanceMeters = s.getJSONObject("distance").getInt("value"),
                    durationSec = s.getJSONObject("duration").getInt("value")
                )
            )
        }

        return DirectionsResult(overview, steps, totalDist, totalDur)
    }
}