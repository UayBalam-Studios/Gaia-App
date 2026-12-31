package com.uaybalam.gaia.core.map

import com.uaybalam.gaia.core.config.MapConfig
import com.uaybalam.gaia.core.units.UnitSystem
import com.uaybalam.gaia.core.units.Units
import java.util.Locale

data class ScaleBarSpec(val value: Double, val units: UnitSystem, val length: Double) {
    val text: String
        get() =
            when (units) {
                UnitSystem.METRIC -> "${number(value)} m"
                UnitSystem.IMPERIAL -> "${number(value)} ft"
            }

    private fun number(v: Double): String = if (v == Math.rint(v)) v.toLong().toString() else String.format(Locale.US, "%.1f", v)
}

object ScaleBar {
    fun pick(scale: Double, units: UnitSystem, max: Double = MapConfig.SCALE_BAR_MAX_DP): ScaleBarSpec {
        val steps = if (units == UnitSystem.METRIC) MapConfig.SCALE_STEPS_M else MapConfig.SCALE_STEPS_FT
        val metersPerStep = if (units == UnitSystem.METRIC) 1.0 else Units.METERS_PER_FOOT
        val value = steps.lastOrNull { it * metersPerStep * scale <= max } ?: steps.first()
        return ScaleBarSpec(value, units, value * metersPerStep * scale)
    }
}
