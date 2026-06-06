    package com.bangtx1.navigationr.location

    import android.Manifest
    import android.annotation.SuppressLint
    import android.location.Location
    import android.location.LocationListener
    import android.location.LocationManager
    import android.os.Bundle
    import android.os.Looper
    import androidx.car.app.CarContext
    import androidx.core.content.ContextCompat
    import android.content.pm.PackageManager
    import com.bangtx1.navigationr.domain.model.LatLng

    class CarLocationDataSource(
        private val carContext: CarContext,
        private val locationManager: LocationManager,
        private val onLocation: (latLng: LatLng, bearing: Float?) -> Unit
    ) {
        private var listener: LocationListener? = null

        fun start() {
            if (listener != null) return

            val fine = ContextCompat.checkSelfPermission(
                carContext,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            val coarse = ContextCompat.checkSelfPermission(
                carContext,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            if (!fine && !coarse) {
                android.util.Log.e("NavR", "No runtime location permission (LocationManager)")
                return
            }

            val l = object : LocationListener {
                override fun onLocationChanged(loc: Location) {
                    android.util.Log.i("NavR", "LM loc=${loc.latitude},${loc.longitude} acc=${loc.accuracy} prov=${loc.provider}")
                    onLocation(LatLng(loc.latitude, loc.longitude), if (loc.hasBearing()) loc.bearing else null)
                }

                override fun onProviderEnabled(provider: String) {}
                override fun onProviderDisabled(provider: String) {}
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            }
            listener = l

            @SuppressLint("MissingPermission")
            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                1000L,
                0f,
                l,
                Looper.getMainLooper()
            )

            android.util.Log.i("NavR", "LocationManager.requestLocationUpdates registered")
            @SuppressLint("MissingPermission")
            val enabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
            val last = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            android.util.Log.i("NavR", "GPS enabled=$enabled lastKnown=$last")
        }

        fun stop() {
            val l = listener ?: return
            locationManager.removeUpdates(l)
            listener = null
        }
    }