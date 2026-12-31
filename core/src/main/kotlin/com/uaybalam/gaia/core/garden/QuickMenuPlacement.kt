package com.uaybalam.gaia.core.garden

import com.uaybalam.gaia.core.config.QuickMenuConfig
import com.uaybalam.gaia.core.geom.Angles
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class MenuPose(val x: Double, val y: Double, val z: Double, val yawDeg: Double)

object QuickMenuPlacement {
    fun place(
        headX: Double,
        headY: Double,
        headZ: Double,
        headingDeg: Double,
        itemX: Double,
        itemZ: Double,
        side: Double = QuickMenuConfig.SIDE_M,
        drop: Double = QuickMenuConfig.DROP_M,
    ): MenuPose {
        var dx = itemX - headX
        var dz = itemZ - headZ
        var dist = hypot(dx, dz)
        if (dist < MIN_DIR_M) {
            val heading = Math.toRadians(headingDeg)
            dx = cos(heading)
            dz = sin(heading)
            dist = 0.0
        } else {
            dx /= dist
            dz /= dist
        }
        val out = (dist - QuickMenuConfig.GAP_M).coerceIn(QuickMenuConfig.MIN_M, QuickMenuConfig.MAX_M)
        val rightX = -dz
        val rightZ = dx
        val x = headX + dx * out + rightX * side
        val z = headZ + dz * out + rightZ * side
        val yaw = Angles.normalize(Math.toDegrees(atan2(-(headX - x), headZ - z)))
        return MenuPose(x, headY - drop, z, yaw)
    }

    private const val MIN_DIR_M = 1e-6
}
