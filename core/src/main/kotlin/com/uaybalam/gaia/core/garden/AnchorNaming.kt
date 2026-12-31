package com.uaybalam.gaia.core.garden

import com.uaybalam.gaia.core.geom.Vec2
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

object AnchorNaming {
    fun name(planId: String, marker: MarkerId): String = "gaia:$planId:${marker.name}"

    fun yawDeg(a: Vec2, b: Vec2): Double = -Math.toDegrees(atan2(b.z - a.z, b.x - a.x))

    fun axisOf(yawDeg: Double): Vec2 {
        val radians = Math.toRadians(yawDeg)
        return Vec2(cos(radians), -sin(radians))
    }
}
