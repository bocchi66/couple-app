package com.er.forever.feature.map

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import com.amap.api.maps.CoordinateConverter
import com.amap.api.maps.model.LatLng

object DeviceLocationHelper {

    @SuppressLint("MissingPermission")
    fun startLocationUpdates(
        context: Context,
        onLocation: (lat: Double, lng: Double) -> Unit
    ): () -> Unit {
        val appContext = context.applicationContext
        val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return {}

        fun toGcj02(location: Location): Pair<Double, Double> {
            return runCatching {
                val converted = CoordinateConverter(appContext)
                    .from(CoordinateConverter.CoordType.GPS)
                    .coord(LatLng(location.latitude, location.longitude))
                    .convert()
                converted.latitude to converted.longitude
            }.getOrElse {
                location.latitude to location.longitude
            }
        }

        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
        }

        // 先读取最近一次已知定位，避免首次打开长时间等待
        val lastKnown = (providers + LocationManager.PASSIVE_PROVIDER)
            .distinct()
            .mapNotNull { provider ->
                runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
            }
            .filter { it.latitude != 0.0 || it.longitude != 0.0 }
            .maxByOrNull { it.time }

        if (lastKnown != null) {
            val (lat, lng) = toGcj02(lastKnown)
            onLocation(lat, lng)
        }

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                if (location.latitude == 0.0 && location.longitude == 0.0) return
                val (lat, lng) = toGcj02(location)
                onLocation(lat, lng)
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) = Unit
        }

        providers.forEach { provider ->
            runCatching {
                if (locationManager.isProviderEnabled(provider)) {
                    locationManager.requestLocationUpdates(
                        provider,
                        10_000L,
                        10f,
                        listener,
                        Looper.getMainLooper()
                    )
                }
            }
        }

        return {
            runCatching {
                locationManager.removeUpdates(listener)
            }
        }
    }
}
