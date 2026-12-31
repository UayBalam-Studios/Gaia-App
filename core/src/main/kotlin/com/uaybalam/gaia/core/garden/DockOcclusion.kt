package com.uaybalam.gaia.core.garden

import com.uaybalam.gaia.core.config.DockConfig
import com.uaybalam.gaia.core.geom.Vec2
import com.uaybalam.gaia.core.geom.Vec3
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

object DockOcclusion {
    fun blockers(items: List<FadeItem>, eye: Vec3, dockCenter: Vec3, dockAxisX: Vec2, halfW: Double, halfH: Double): Set<String> {
        if (items.isEmpty()) return emptySet()
        val origins = listOf(eye, Vec3(eye.x, max(eye.y - DockConfig.HAND_DROP_M, 0.0), eye.z))
        val across = Vec3(dockAxisX.x * halfW, 0.0, dockAxisX.z * halfW)
        val up = Vec3(0.0, halfH, 0.0)
        val targets =
            listOf(dockCenter, dockCenter - across - up, dockCenter + across - up, dockCenter + across + up, dockCenter - across + up)
        val blocking = HashSet<String>()
        for (item in items) {
            if (origins.any { from -> targets.any { to -> crosses(item, from, to) } }) blocking += item.uid
        }
        return blocking
    }

    internal fun crosses(item: FadeItem, from: Vec3, to: Vec3): Boolean {
        val box = item.footprint.grown(DockConfig.BLOCK_PAD_M)
        val p = Vec2(from.x, from.z) - box.center
        val q = Vec2(to.x, to.z) - box.center
        val start = doubleArrayOf(p.dot(box.xAxis), from.y, p.dot(box.zAxis))
        val end = doubleArrayOf(q.dot(box.xAxis), to.y, q.dot(box.zAxis))
        val lo = doubleArrayOf(-box.halfW, item.baseM, -box.halfD)
        val hi = doubleArrayOf(box.halfW, item.topM, box.halfD)
        var tMin = 0.0
        var tMax = 1.0
        for (axis in 0 until AXES) {
            val d = end[axis] - start[axis]
            if (abs(d) < EPS) {
                if (start[axis] < lo[axis] || start[axis] > hi[axis]) return false
                continue
            }
            val t1 = (lo[axis] - start[axis]) / d
            val t2 = (hi[axis] - start[axis]) / d
            tMin = max(tMin, min(t1, t2))
            tMax = min(tMax, max(t1, t2))
            if (tMin > tMax) return false
        }
        return true
    }

    private const val AXES = 3
    private const val EPS = 1e-12
}
