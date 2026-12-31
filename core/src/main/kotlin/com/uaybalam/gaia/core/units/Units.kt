package com.uaybalam.gaia.core.units

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object Units {
    const val METERS_PER_FOOT = 0.3048
    private const val METERS_PER_INCH = 0.0254
    private const val INCHES_PER_FOOT = 12L
    private const val SQ_METERS_PER_HECTARE = 10_000.0
    private const val SQ_METERS_PER_ACRE = 4046.8564224
    private const val ACRES_SHOWN_FROM_SQ_M = 1011.71
    private const val STEP_EPSILON = 1e-6

    private val IMPERIAL_COUNTRIES = setOf("US", "LR", "MM")

    fun defaultFor(country: String): UnitSystem =
        if (country in IMPERIAL_COUNTRIES) UnitSystem.IMPERIAL else UnitSystem.METRIC

    fun length(meters: Double, system: UnitSystem): String =
        when (system) {
            UnitSystem.METRIC -> "${decimals(meters)} m"
            UnitSystem.IMPERIAL -> imperial(meters)
        }

    fun lengthBare(meters: Double, system: UnitSystem): String =
        when (system) {
            UnitSystem.METRIC -> decimals(meters)
            UnitSystem.IMPERIAL -> imperial(meters)
        }

    fun lengthShort(meters: Double, system: UnitSystem): String =
        when (system) {
            UnitSystem.METRIC -> String.format(Locale.US, "%.1f m", meters)
            UnitSystem.IMPERIAL -> imperial(meters)
        }

    fun gridStep(meters: Double, system: UnitSystem): String =
        when (system) {
            UnitSystem.METRIC -> length(meters, system)
            UnitSystem.IMPERIAL -> {
                val feet = meters / METERS_PER_FOOT
                val whole = feet.roundToLong()
                if (abs(feet - whole) < STEP_EPSILON) "$whole ft" else String.format(Locale.US, "%.1f ft", feet)
            }
        }

    fun area(squareMeters: Double, system: UnitSystem): String =
        when (system) {
            UnitSystem.METRIC ->
                if (squareMeters >= SQ_METERS_PER_HECTARE) {
                    "${decimals(squareMeters / SQ_METERS_PER_HECTARE)} ha"
                } else {
                    "${grouped(squareMeters)} m²"
                }
            UnitSystem.IMPERIAL ->
                if (squareMeters >= ACRES_SHOWN_FROM_SQ_M) {
                    "${decimals(squareMeters / SQ_METERS_PER_ACRE)} ac"
                } else {
                    "${grouped(squareMeters / (METERS_PER_FOOT * METERS_PER_FOOT))} ft²"
                }
        }

    fun parseLength(text: String, system: UnitSystem): Double? {
        val value = text.trim().replace(',', '.').toDoubleOrNull() ?: return null
        return if (system == UnitSystem.IMPERIAL) value * METERS_PER_FOOT else value
    }

    fun lengthInput(meters: Double, system: UnitSystem): String =
        decimals(if (system == UnitSystem.IMPERIAL) meters / METERS_PER_FOOT else meters)

    private fun imperial(meters: Double): String {
        val totalInches = (abs(meters) / METERS_PER_INCH).roundToLong()
        val feet = totalInches / INCHES_PER_FOOT
        val inches = totalInches % INCHES_PER_FOOT
        val sign = if (meters < 0 && totalInches > 0) "-" else ""
        return if (inches == 0L) "$sign$feet ft" else "$sign$feet ft $inches in"
    }

    private fun decimals(value: Double): String {
        val text = String.format(Locale.US, "%.2f", value)
        return if (text == "-0.00") "0.00" else text
    }

    private fun grouped(value: Double): String = String.format(Locale.US, "%,d", value.roundToLong())
}
