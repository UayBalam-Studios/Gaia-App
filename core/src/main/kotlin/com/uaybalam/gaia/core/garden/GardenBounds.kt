package com.uaybalam.gaia.core.garden

import com.uaybalam.gaia.core.config.GridConfig
import com.uaybalam.gaia.core.geom.Vec2
import com.uaybalam.gaia.core.plan.Plan

enum class BoundsSource(val evt: String) {
    BOUNDARY("boundary"),

    MARKERS("markers"),
}

data class GardenBounds(val polygon: List<Vec2>, val source: BoundsSource)

object GardenBoundsRule {
    fun of(plan: Plan): GardenBounds? {
        if (plan.plot.hasBoundary) return GardenBounds(plan.plot.vertices, BoundsSource.BOUNDARY)
        val a = plan.site.marker(MarkerId.A) ?: return null
        val b = plan.site.marker(MarkerId.B) ?: return null
        return fromMarkers(Vec2(a.x, a.z), Vec2(b.x, b.z))
    }

    fun fromMarkers(a: Vec2, b: Vec2): GardenBounds? {
        val along = b - a
        val length = along.length()
        if (length < MIN_SEPARATION_M) return null
        val across = Vec2(-along.z, along.x) * (GridConfig.MARKER_BOUNDS_DEPTH_RATIO / 2)
        return GardenBounds(listOf(a - across, b - across, b + across, a + across), BoundsSource.MARKERS)
    }

    private const val MIN_SEPARATION_M = 0.01
}
