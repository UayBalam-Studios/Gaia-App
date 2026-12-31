package com.uaybalam.gaia.core.garden

import kotlin.math.sqrt

object TwistMath {
    fun yawDelta(degree: Double, axisX: Double, axisY: Double, axisZ: Double, sign: Double): Double {
        val length = sqrt(axisX * axisX + axisY * axisY + axisZ * axisZ)
        if (length <= 0.0 || degree.isNaN()) return 0.0
        return sign * degree * axisY / length
    }
}
