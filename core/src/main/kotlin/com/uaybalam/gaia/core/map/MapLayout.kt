package com.uaybalam.gaia.core.map

import com.uaybalam.gaia.core.catalog.Catalog
import com.uaybalam.gaia.core.config.DockConfig
import com.uaybalam.gaia.core.config.MapConfig
import com.uaybalam.gaia.core.garden.AlignMath
import com.uaybalam.gaia.core.garden.MarkerId
import com.uaybalam.gaia.core.geom.Bounds
import com.uaybalam.gaia.core.geom.Vec2
import com.uaybalam.gaia.core.plan.MapView
import com.uaybalam.gaia.core.plan.Plan
import com.uaybalam.gaia.core.plan.SiteFrame
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class MapTransform(
    val originX: Double,
    val originY: Double,
    val scale: Double,
    val phiDeg: Double,
    val center: Vec2,
) {
    fun toCanvas(p: Vec2): Vec2 {
        val rotated = AlignMath.rotate(phiDeg, p - center)
        return Vec2(originX + scale * rotated.x, originY + scale * rotated.z)
    }

    fun toPlan(canvas: Vec2): Vec2 = center + AlignMath.rotate(-phiDeg, Vec2((canvas.x - originX) / scale, (canvas.z - originY) / scale))
}

sealed interface MapTarget {
    data class Item(val uid: String) : MapTarget

    data class Pin(val uid: String) : MapTarget

    data class Marker(val id: MarkerId) : MapTarget

    data object Ground : MapTarget
}

object MapLayout {
    fun mini(user: Vec2, headingDeg: Double, width: Double, height: Double): MapTransform =
        MapTransform(width / 2, height / 2, miniScale(width, height), MINI_PHI_DEG - headingDeg, user)

    fun miniPlanUp(center: Vec2, width: Double, height: Double): MapTransform =
        MapTransform(width / 2, height / 2, miniScale(width, height), 0.0, center)

    fun planPhi(plan: Plan, northUp: Boolean): Double {
        val north = plan.plot.northBearingDeg
        return if (northUp && north != null) north else -SiteFrame.psi0(plan.plot) + 0.0
    }

    fun plan(plan: Plan, catalog: Catalog?, width: Double, height: Double, view: MapView, pad: Double = MapConfig.PAD_DP): MapTransform {
        val phi = planPhi(plan, view.northUp)
        val box = rotatedBounds(plan, catalog, phi)
        val fit = fitScale(box, width, height, pad)
        val scale = fit * MapConfig.ZOOM_FACTOR.pow(view.zoomLevel.coerceIn(0, MapConfig.MAX_ZOOM))
        val wanted = if (view.isUnset) Vec2((box.minX + box.maxX) / 2, (box.minZ + box.maxZ) / 2) else AlignMath.rotate(phi, Vec2(view.centerX, view.centerZ))
        val clamped = Vec2(wanted.x.coerceIn(box.minX, box.maxX), wanted.z.coerceIn(box.minZ, box.maxZ))
        return MapTransform(width / 2, height / 2, scale, phi, AlignMath.rotate(-phi, clamped))
    }

    fun upHeadingDeg(phiDeg: Double): Double {
        val up = AlignMath.rotate(-phiDeg, Vec2(0.0, -1.0))
        return Math.toDegrees(kotlin.math.atan2(up.z, up.x))
    }

    fun fitScale(box: Bounds, width: Double, height: Double, pad: Double): Double =
        min((width - 2 * pad) / max(box.width, MIN_EXTENT_M), (height - 2 * pad) / max(box.depth, MIN_EXTENT_M))

    fun rotatedBounds(plan: Plan, catalog: Catalog?, phiDeg: Double): Bounds {
        val points = contentPoints(plan, catalog).map { AlignMath.rotate(phiDeg, it) }
        if (points.isEmpty()) {
            val half = MapConfig.EMPTY_EXTENT_M / 2
            return Bounds(-half, -half, half, half)
        }
        return Bounds(points.minOf { it.x }, points.minOf { it.z }, points.maxOf { it.x }, points.maxOf { it.z })
    }

    fun contentPoints(plan: Plan, catalog: Catalog?): List<Vec2> {
        val points = ArrayList<Vec2>(plan.plot.vertices)
        for (item in plan.items) {
            val type = catalog?.get(item.typeId) ?: continue
            points += item.footprint(type).corners()
        }
        points += plan.pins.map { it.position }
        points += plan.site.markers.map { Vec2(it.x, it.z) }
        return points
    }

    fun hit(transform: MapTransform, plan: Plan, catalog: Catalog?, canvas: Vec2, hitDp: Double = MapConfig.HIT_DP): Pair<Vec2, MapTarget> {
        val point = transform.toPlan(canvas)
        val holder =
            plan.items.lastOrNull { item ->
                val type = catalog?.get(item.typeId) ?: return@lastOrNull false
                item.footprint(type).contains(point)
            }
        if (holder != null) return point to MapTarget.Item(holder.uid)
        val reach = hitDp / transform.scale
        var best: MapTarget = MapTarget.Ground
        var bestDistance = reach
        for (item in plan.items) {
            val type = catalog?.get(item.typeId) ?: continue
            val d = item.footprint(type).distanceTo(point)
            if (d <= bestDistance) {
                best = MapTarget.Item(item.uid)
                bestDistance = d
            }
        }
        for (pin in plan.pins) {
            val d = pin.position.distanceTo(point)
            if (d <= bestDistance) {
                best = MapTarget.Pin(pin.uid)
                bestDistance = d
            }
        }
        for (marker in plan.site.markers) {
            val d = Vec2(marker.x, marker.z).distanceTo(point)
            if (d <= bestDistance) {
                best = MapTarget.Marker(marker.id)
                bestDistance = d
            }
        }
        return point to best
    }

    private fun miniScale(width: Double, height: Double): Double =
        (min(width, height) / 2 - DockConfig.MINIMAP_MARGIN_DP) / DockConfig.MINIMAP_RADIUS_M

    private const val MINI_PHI_DEG = -90.0

    private const val MIN_EXTENT_M = 1.0
}
