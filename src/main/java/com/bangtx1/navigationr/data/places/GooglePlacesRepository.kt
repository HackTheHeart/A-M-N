package com.bangtx1.navigationr.data.places

import com.bangtx1.navigationr.BuildConfig
import com.bangtx1.navigationr.domain.model.LatLng
import com.bangtx1.navigationr.domain.model.Place
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

class GooglePlacesRepository(
    private val client: OkHttpClient
) {
    suspend fun searchText(
        query: String,
        center: LatLng,
        radiusMeters: Double
    ): List<Place> = withContext(Dispatchers.IO) {
        val url = "https://places.googleapis.com/v1/places:searchText"

        val bodyJson = JSONObject().apply {
            put("textQuery", query)
            put("locationBias", JSONObject().apply {
                put("circle", JSONObject().apply {
                    put("center", JSONObject().apply {
                        put("latitude", center.lat)
                        put("longitude", center.lng)
                    })
                    put("radius", radiusMeters)
                })
            })
        }

        val reqBody = bodyJson.toString()
            .toRequestBody("application/json".toMediaType())

        val req = Request.Builder()
            .url(url)
            .post(reqBody)
            .header("X-Goog-Api-Key", BuildConfig.GOOGLE_API_KEY)
            .header(
                "X-Goog-FieldMask",
                "places.id,places.displayName,places.formattedAddress,places.location"
            )
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                val err = resp.body.string()
                throw RuntimeException("Places search failed HTTP ${resp.code}: $err")
            }

            val json = JSONObject(resp.body.string().orEmpty())
            val places = json.optJSONArray("places") ?: return@withContext emptyList()

            val out = ArrayList<Place>(places.length())
            for (i in 0 until places.length()) {
                val p = places.getJSONObject(i)
                val id = p.optString("id", "")
                val name = p.optJSONObject("displayName")?.optString("text") ?: ""
                val addr = p.optString("formattedAddress", "")
                val loc = p.optJSONObject("location")
                val lat = loc?.optDouble("latitude") ?: Double.NaN
                val lng = loc?.optDouble("longitude") ?: Double.NaN
                if (id.isNotBlank() && !lat.isNaN() && !lng.isNaN()) {
                    out.add(Place(id, name, addr, LatLng(lat, lng)))
                }
            }
            out
        }
    }
}