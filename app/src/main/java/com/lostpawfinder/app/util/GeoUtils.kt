package com.lostpawfinder.app.util

import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class AreaPreset(
    val label: String,
    val latitude: Double,
    val longitude: Double
)

object GeoUtils {
    private const val EARTH_RADIUS_KM = 6371.0

    val DefaultPresets = listOf(
        AreaPreset("Central Park Area", 40.785091, -73.968285),
        AreaPreset("Downtown District", 40.758896, -73.985130),
        AreaPreset("Riverside Gardens", 40.800690, -73.971283),
        AreaPreset("Greenwood Heights", 40.660204, -73.997704),
        AreaPreset("Oakridge Market", 40.728224, -73.994214),
        AreaPreset("Sunset Boulevard", 40.742054, -74.004724)
    )

    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)
        val a = sin(dLat / 2).pow(2) +
            cos(rLat1) * cos(rLat2) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_KM * c
    }

    fun formatDistance(km: Double): String {
        return when {
            km < 1.0 -> "${(km * 1000).toInt()} m away"
            km < 10.0 -> String.format(Locale.US, "%.1f km away", km)
            else -> String.format(Locale.US, "%.0f km away", km)
        }
    }

    fun isValidCoordinate(lat: Double, lon: Double): Boolean =
        lat in -90.0..90.0 && lon in -180.0..180.0
}
