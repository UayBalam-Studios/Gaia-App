package com.uaybalam.gaia.core.geom

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

data class Obb(val center: Vec2, val halfW: Double, val halfD: Double, val yawDeg: Double) {
    val xAxis: Vec2 = Vec2(cos(Math.toRadians(yawDeg)), sin(Math.toRadians(yawDeg)))

    val zAxis: Vec2 = Vec2(-xAxis.z, xAxis.x)

    fun corners(): List<Vec2> {
        val x = xAxis * halfW
        val z = zAxis * halfD
        return listOf(center - x - z, center + x - z, center + x + z, center - x + z)
    }

    fun grown(by: Double): Obb = copy(halfW = halfW + by, halfD = halfD + by)

    val aabbWidth: Double
        get() = 2 * extentAlong(Vec2(1.0, 0.0))

    val aabbDepth: Double
        get() = 2 * extentAlong(Vec2(0.0, 1.0))

    fun extentAlong(axis: Vec2): Double = abs(axis.dot(xAxis)) * halfW + abs(axis.dot(zAxis)) * halfD

    fun contains(p: Vec2): Boolean {
        val d = p - center
        return abs(d.dot(xAxis)) <= halfW && abs(d.dot(zAxis)) <= halfD
    }

    fun distanceTo(p: Vec2): Double {
        val d = p - center
        val outX = (abs(d.dot(xAxis)) - halfW).coerceAtLeast(0.0)
        val outZ = (abs(d.dot(zAxis)) - halfD).coerceAtLeast(0.0)
        return kotlin.math.hypot(outX, outZ)
    }

    fun penetration(other: Obb): Double {
        val d = other.center - center
        val alongX = overlapAlong(xAxis, other, d)
        if (alongX <= 0.0) return 0.0
        val alongZ = overlapAlong(zAxis, other, d)
        if (alongZ <= 0.0) return 0.0
        val alongOtherX = overlapAlong(other.xAxis, other, d)
        if (alongOtherX <= 0.0) return 0.0
        val alongOtherZ = overlapAlong(other.zAxis, other, d)
        if (alongOtherZ <= 0.0) return 0.0
        return min(min(alongX, alongZ), min(alongOtherX, alongOtherZ))
    }

    private fun overlapAlong(axis: Vec2, other: Obb, d: Vec2): Double = extentAlong(axis) + other.extentAlong(axis) - abs(d.dot(axis))
}
