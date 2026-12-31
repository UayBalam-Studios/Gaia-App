package com.uaybalam.gaia.core.garden

import com.uaybalam.gaia.core.config.GardenConfig
import com.uaybalam.gaia.core.geom.Angles
import kotlin.math.sqrt

class RecenterDetector {
    private var hasLast = false
    private var lastT = 0L
    private var lastX = 0.0
    private var lastY = 0.0
    private var lastZ = 0.0
    private var lastHeading = 0.0

    var dposM = 0.0
        private set

    var dyawDeg = 0.0
        private set

    fun update(tMs: Long, x: Double, y: Double, z: Double, headingDeg: Double): Boolean {
        var detected = false
        if (hasLast && tMs - lastT < GardenConfig.RECENTER_WINDOW_MS) {
            val dx = x - lastX
            val dy = y - lastY
            val dz = z - lastZ
            val dpos = sqrt(dx * dx + dy * dy + dz * dz)
            val dyaw = Angles.between(lastHeading, headingDeg)
            if (dpos > GardenConfig.RECENTER_JUMP_M || dyaw > GardenConfig.RECENTER_TURN_DEG) {
                dposM = dpos
                dyawDeg = dyaw
                detected = true
            }
        }
        hasLast = true
        lastT = tMs
        lastX = x
        lastY = y
        lastZ = z
        lastHeading = headingDeg
        return detected
    }

    fun reset() {
        hasLast = false
    }
}
