package com.mandionline.app.util

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class LatLng(val lat: Double, val lng: Double)

object Geo {
    private const val EARTH_RADIUS_KM = 6371.0088

    /** Straight-line distance between two GPS points (Haversine formula), in km. */
    fun distanceKm(a: LatLng, b: LatLng): Double {
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLng = Math.toRadians(b.lng - a.lng)
        val h = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(a.lat)) * cos(Math.toRadians(b.lat)) * sin(dLng / 2).pow(2)
        return 2 * EARTH_RADIUS_KM * asin(sqrt(h))
    }

    /** "<1", "4.2", "37" — one decimal under 10 km, whole numbers above. */
    fun formatKm(km: Double): String = when {
        km < 1 -> "<1"
        km < 10 -> String.format(java.util.Locale.US, "%.1f", km)
        else -> km.toInt().toString()
    }

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun hasFinePermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /** Exact GPS fix for a new listing (seller stands at the crop). Accuracy in metres. */
    data class Fix(val point: LatLng, val accuracyM: Float)

    @SuppressLint("MissingPermission")
    suspend fun preciseFix(context: Context): Fix? {
        if (!hasFinePermission(context)) return null
        val client = LocationServices.getFusedLocationProviderClient(context)
        return try {
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token)
                .await()
                ?.let { Fix(LatLng(it.latitude, it.longitude), it.accuracy) }
        } catch (e: Exception) {
            null
        }
    }

    /** Phone's current location, used only on the phone. Returns null if unavailable. */
    @SuppressLint("MissingPermission")
    suspend fun currentLocation(context: Context): LatLng? {
        if (!hasPermission(context)) return null
        val client = LocationServices.getFusedLocationProviderClient(context)
        return try {
            val fresh = client.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                CancellationTokenSource().token,
            ).await()
            val loc = fresh ?: client.lastLocation.await()
            loc?.let { LatLng(it.latitude, it.longitude) }
        } catch (e: Exception) {
            null
        }
    }
}
