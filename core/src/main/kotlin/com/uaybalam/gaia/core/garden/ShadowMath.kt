package com.uaybalam.gaia.core.garden

import com.uaybalam.gaia.core.config.ShadowConfig
import com.uaybalam.gaia.core.geom.Hull
import com.uaybalam.gaia.core.geom.Obb
import com.uaybalam.gaia.core.geom.Vec2
import com.uaybalam.gaia.core.geom.Vec3

class ShadowCaster(val hull: List<Vec3>, val baseM: Double, val footprint: Obb)

object ShadowMath {
    fun shows(elevationDeg: Double): Boolean = elevationDeg > ShadowConfig.MIN_ELEV_DEG

    fun boxHull(w: Double, h: Double, d: Double): List<Vec3> =
        listOf(0.0, h).flatMap { y ->
            listOf(Vec3(-w / 2, y, -d / 2), Vec3(w / 2, y, -d / 2), Vec3(w / 2, y, d / 2), Vec3(-w / 2, y, d / 2))
        }

    fun polygon(caster: ShadowCaster, sun: Vec3): List<Vec2> {
        val footprint = caster.footprint
        val points = ArrayList<Vec2>(caster.hull.size + FOOTPRINT_CORNERS)
        for (p in caster.hull) {
            val at = footprint.center + footprint.xAxis * p.x + footprint.zAxis * p.z
            points += at + offset(caster.baseM + p.y, sun)
        }
        points += footprint.corners()
        return Hull.of(points)
    }

    private fun offset(height: Double, sun: Vec3): Vec2 {
        val reach = Vec2(sun.x, sun.z) * (-height / sun.y)
        val length = reach.length()
        return if (length > ShadowConfig.MAX_LEN_M) reach * (ShadowConfig.MAX_LEN_M / length) else reach
    }

    private const val FOOTPRINT_CORNERS = 4
}
