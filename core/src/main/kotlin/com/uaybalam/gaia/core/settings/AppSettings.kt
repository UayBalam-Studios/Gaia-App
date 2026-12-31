package com.uaybalam.gaia.core.settings

import com.uaybalam.gaia.core.config.GridConfig
import com.uaybalam.gaia.core.config.SafetyConfig
import com.uaybalam.gaia.core.editor.SnapSettings
import com.uaybalam.gaia.core.money.Region
import com.uaybalam.gaia.core.money.RegionDefaults
import com.uaybalam.gaia.core.tour.TourId
import com.uaybalam.gaia.core.units.UnitSystem
import com.uaybalam.gaia.core.units.Units
import kotlin.math.abs

enum class LabelScale(val factor: Double, val percent: Int) {
    NORMAL(1.0, 100),
    LARGE(1.25, 125),
    LARGEST(1.5, 150),
    ;

    companion object {
        fun of(factor: Double): LabelScale = parse(factor) ?: NORMAL

        fun parse(factor: Double?): LabelScale? = entries.firstOrNull { factor != null && abs(it.factor - factor) < EPSILON }

        private const val EPSILON = 1e-6
    }
}

data class AppSettings(
    val units: UnitSystem,
    val region: Region,
    val snapOn: Boolean = GridConfig.SNAP_ON,
    val gridStepM: Double = defaultStep(units),
    val showLabels: Boolean = true,
    val reduceMotion: Boolean = false,
    val labelScale: LabelScale = LabelScale.NORMAL,
    val breakMinutes: Int = SafetyConfig.BREAK_DEFAULT_MIN,
    val dockFollow: Boolean = false,
    val fadeWalking: Boolean = true,
    val gardenVolume: Boolean = false,
    val tourWindowDone: Boolean = false,
    val tourGardenDone: Boolean = false,
) {
    val snap: SnapSettings get() = SnapSettings(snapOn, gridStepM)

    fun tourDone(tour: TourId): Boolean =
        when (tour) {
            TourId.WINDOW -> tourWindowDone
            TourId.GARDEN -> tourGardenDone
        }

    fun withTourDone(tour: TourId, done: Boolean): AppSettings =
        when (tour) {
            TourId.WINDOW -> copy(tourWindowDone = done)
            TourId.GARDEN -> copy(tourGardenDone = done)
        }

    fun withUnits(next: UnitSystem): AppSettings = if (next == units) this else copy(units = next, gridStepM = defaultStep(next))

    fun withGridStep(stepM: Double): AppSettings? {
        val match = gridSteps(units).firstOrNull { abs(it - stepM) < STEP_EPSILON } ?: return null
        return copy(gridStepM = match)
    }

    companion object {
        private const val STEP_EPSILON = 1e-6

        fun defaultFor(country: String): AppSettings =
            AppSettings(units = Units.defaultFor(country), region = RegionDefaults.fromCountry(country))

        fun defaultStep(units: UnitSystem): Double = SnapSettings.defaultFor(units).stepM

        fun gridSteps(units: UnitSystem): List<Double> =
            when (units) {
                UnitSystem.METRIC -> GridConfig.STEPS_METRIC_M
                UnitSystem.IMPERIAL -> GridConfig.STEPS_IMPERIAL_FT.map { it * Units.METERS_PER_FOOT }
            }
    }
}
