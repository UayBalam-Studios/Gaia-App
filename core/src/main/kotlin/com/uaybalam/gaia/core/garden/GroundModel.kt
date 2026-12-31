package com.uaybalam.gaia.core.garden

import com.uaybalam.gaia.core.config.GroundConfig
import com.uaybalam.gaia.core.geom.Dist
import com.uaybalam.gaia.core.geom.Polygon
import com.uaybalam.gaia.core.geom.Vec2
import com.uaybalam.gaia.core.geom.edgeEnd
import kotlin.math.abs
import kotlin.math.roundToLong

class GroundPlane(val outline: List<Vec2>, val heightM: Double, val semanticFloor: Boolean, val facesUp: Boolean) {
    val area: Double = Polygon(outline).area()
}

object GroundModel {
    fun raised(offset: Double, base: Double = 0.0): Double = stepped(offset, base, 1)

    fun lowered(offset: Double, base: Double = 0.0): Double = stepped(offset, base, -1)

    private fun stepped(offset: Double, base: Double, direction: Int): Double {
        val steps = ((offset - base) / GroundConfig.CHECK_STEP_M).roundToLong() + direction
        val next = steps * GroundConfig.CHECK_STEP_M
        return if (abs(next) > GroundConfig.CHECK_MAX_M + TOLERANCE) offset else base + next
    }

    fun fromHead(headY: Double, groundY: Double): Double? {
        val eye = headY - groundY
        if (eye >= GroundConfig.MIN_EYE_M && eye <= GroundConfig.MAX_EYE_M) return null
        return headY - GroundConfig.ASSUMED_EYE_M
    }

    fun isFloor(plane: GroundPlane, groundY: Double): Boolean =
        plane.semanticFloor || (plane.facesUp && abs(plane.heightM - groundY) <= GroundConfig.PLANE_FLOOR_MAX_DY_M)

    fun heightAt(p: Vec2, planes: List<GroundPlane>, groundY: Double): Double {
        val floors = planes.filter { isFloor(it, groundY) }
        floors.filter { Polygon(it.outline).contains(p) }.maxByOrNull { it.area }?.let { return it.heightM }
        val nearest = floors.minByOrNull { distanceTo(p, it) } ?: return groundY
        return if (distanceTo(p, nearest) <= GroundConfig.PLANE_SEARCH_M) nearest.heightM else groundY
    }

    fun autoDy(p: Vec2, planes: List<GroundPlane>, groundY: Double): Double = heightAt(p, planes, groundY) - groundY

    private fun distanceTo(p: Vec2, plane: GroundPlane): Double =
        plane.outline.indices.minOf { Dist.pointSegment(p, plane.outline[it], plane.outline.edgeEnd(it)).distance }

    private const val TOLERANCE = 1e-9
}
