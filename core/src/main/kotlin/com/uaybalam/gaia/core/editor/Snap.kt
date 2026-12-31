package com.uaybalam.gaia.core.editor

import com.uaybalam.gaia.core.config.GridConfig
import com.uaybalam.gaia.core.config.PlacementConfig
import com.uaybalam.gaia.core.garden.AlignMath
import com.uaybalam.gaia.core.geom.Vec2
import com.uaybalam.gaia.core.units.UnitSystem
import com.uaybalam.gaia.core.units.Units
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sign

data class SnapSettings(val on: Boolean = GridConfig.SNAP_ON, val stepM: Double = GridConfig.STEP_METRIC_M) {
    companion object {
        fun defaultFor(units: UnitSystem): SnapSettings =
            SnapSettings(
                stepM =
                    when (units) {
                        UnitSystem.METRIC -> GridConfig.STEP_METRIC_M
                        UnitSystem.IMPERIAL -> GridConfig.STEP_IMPERIAL_FT * Units.METERS_PER_FOOT
                    },
            )
    }
}

object Snap {
    fun snap(value: Double, step: Double): Double = sign(value) * floor(abs(value) / step + HALF) * step + 0.0

    fun point(p: Vec2, settings: SnapSettings, psi0Deg: Double = 0.0): Vec2 {
        if (!settings.on) return rounded(p)
        val q = AlignMath.rotate(-psi0Deg, p)
        return AlignMath.rotate(psi0Deg, Vec2(snap(q.x, settings.stepM), snap(q.z, settings.stepM)))
    }

    fun rounded(p: Vec2): Vec2 = Vec2(snap(p.x, PlacementConfig.COORD_ROUND_M), snap(p.z, PlacementConfig.COORD_ROUND_M))

    fun lineStep(stepM: Double): Double = max(stepM, GridConfig.MIN_LINE_STEP_M)

    private const val HALF = 0.5
}
