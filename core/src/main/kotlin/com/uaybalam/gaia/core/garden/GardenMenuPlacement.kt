package com.uaybalam.gaia.core.garden

import com.uaybalam.gaia.core.config.GardenMenuConfig
import com.uaybalam.gaia.core.geom.Angles
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

object GardenMenuPlacement {
    fun place(headX: Double, headY: Double, headZ: Double, headingDeg: Double): MenuPose {
        val heading = Math.toRadians(headingDeg)
        val x = headX + GardenMenuConfig.DIST_M * cos(heading)
        val z = headZ + GardenMenuConfig.DIST_M * sin(heading)
        val yaw = Angles.normalize(Math.toDegrees(atan2(-(headX - x), headZ - z)))
        return MenuPose(x, headY - GardenMenuConfig.DROP_M, z, yaw)
    }
}
