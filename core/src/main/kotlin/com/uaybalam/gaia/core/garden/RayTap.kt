package com.uaybalam.gaia.core.garden

import com.uaybalam.gaia.core.config.GardenConfig
import com.uaybalam.gaia.core.geom.Quat
import com.uaybalam.gaia.core.geom.Vec2
import com.uaybalam.gaia.core.geom.Vec3
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sqrt

object RayTap {
    fun isTap(durationMs: Long, turnDeg: Double): Boolean =
        durationMs in 0..GardenConfig.RAY_TAP_MAX_MS && turnDeg <= GardenConfig.RAY_TAP_MAX_TURN_DEG

    fun turnDeg(a: Quat, b: Quat): Double {
        val dot = abs(a.x * b.x + a.y * b.y + a.z * b.z + a.w * b.w)
        val na = a.x * a.x + a.y * a.y + a.z * a.z + a.w * a.w
        val nb = b.x * b.x + b.y * b.y + b.z * b.z + b.w * b.w
        if (na <= 0.0 || nb <= 0.0) return 0.0
        return Math.toDegrees(2 * acos(min(1.0, dot / sqrt(na * nb))))
    }

    fun groundPoint(hit: Vec3, groundY: Double): Vec2? =
        if (abs(hit.y - groundY) <= GardenConfig.RAY_GROUND_EPS_M) Vec2(hit.x, hit.z) else null

    fun groundFromRay(origin: Vec3, direction: Vec3, groundY: Double): Vec2? {
        val height = origin.y - groundY
        if (height <= 0.0 || height > GardenConfig.RAY_ORIGIN_MAX_M) return null
        val length = sqrt(direction.x * direction.x + direction.y * direction.y + direction.z * direction.z)
        if (length <= 0.0) return null
        val down = -direction.y / length
        if (down < GardenConfig.RAY_MIN_DROP) return null
        val t = height / down
        val dx = direction.x / length * t
        val dz = direction.z / length * t
        if (hypot(dx, dz) > GardenConfig.PLACE_MAX_DIST_M) return null
        return Vec2(origin.x + dx, origin.z + dz)
    }
}
