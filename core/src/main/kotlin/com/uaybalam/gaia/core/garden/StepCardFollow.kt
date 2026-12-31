package com.uaybalam.gaia.core.garden

import com.uaybalam.gaia.core.config.StepCardConfig
import com.uaybalam.gaia.core.geom.Angles
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class StepCardFollow {
    var x = 0.0
        private set
    var y = 0.0
        private set
    var z = 0.0
        private set
    var yawDeg = 0.0
        private set

    var placed = false
        private set

    private var awaySinceMs = NOT_SET

    fun place(headX: Double, headY: Double, headZ: Double, headingDeg: Double) {
        val heading = Math.toRadians(headingDeg)
        x = headX + StepCardConfig.DIST_M * cos(heading)
        y = headY + StepCardConfig.LIFT_M
        z = headZ + StepCardConfig.DIST_M * sin(heading)
        yawDeg = Angles.normalize(Math.toDegrees(atan2(-(headX - x), headZ - z)))
        placed = true
        awaySinceMs = NOT_SET
    }

    fun reset() {
        placed = false
        awaySinceMs = NOT_SET
    }

    fun update(nowMs: Long, headX: Double, headY: Double, headZ: Double, headingDeg: Double): Boolean {
        if (!placed) {
            place(headX, headY, headZ, headingDeg)
            return true
        }
        val dx = x - headX
        val dz = z - headZ
        val distance = hypot(dx, dz)
        val off = if (distance <= 0.0) 0.0 else Angles.between(headingDeg, Math.toDegrees(atan2(dz, dx)))
        val away = off > StepCardConfig.AWAY_DEG || distance < StepCardConfig.MIN_M || distance > StepCardConfig.MAX_M
        if (!away) {
            awaySinceMs = NOT_SET
            return false
        }
        if (awaySinceMs == NOT_SET) awaySinceMs = nowMs
        if (nowMs - awaySinceMs < StepCardConfig.AWAY_MS) return false
        place(headX, headY, headZ, headingDeg)
        return true
    }

    private companion object {
        const val NOT_SET = Long.MIN_VALUE
    }
}
