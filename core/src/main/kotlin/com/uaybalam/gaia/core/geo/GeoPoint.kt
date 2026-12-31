package com.uaybalam.gaia.core.geo

import kotlin.math.abs

data class GeoPoint(val lat: Double, val lon: Double) {
    companion object {
        private const val MAX_LAT_DEG = 90.0
        private const val MAX_LON_DEG = 180.0

        fun parse(lat: String, lon: String): GeoPoint? {
            val latitude = number(lat) ?: return null
            val longitude = number(lon) ?: return null
            return GeoPoint(latitude, longitude).takeIf { it.inRange }
        }

        private fun number(text: String): Double? = text.trim().replace(',', '.').replace('−', '-').toDoubleOrNull()
    }

    val inRange: Boolean get() = abs(lat) <= MAX_LAT_DEG && abs(lon) <= MAX_LON_DEG
}
