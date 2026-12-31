package com.uaybalam.gaia.core.garden

import com.uaybalam.gaia.core.geom.Angles
import com.uaybalam.gaia.core.geom.Vec2
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

data class TwoPointFit(val transform: AlignTransform, val residualM: Double)

enum class MarkerId { A, B }

object AlignMath {
    fun rotate(psiDeg: Double, p: Vec2): Vec2 {
        val radians = Math.toRadians(psiDeg)
        val c = cos(radians)
        val s = sin(radians)
        return Vec2(p.x * c - p.z * s, p.x * s + p.z * c)
    }

    fun toStage(transform: AlignTransform, p: Vec2): Vec2 =
        Vec2(transform.tx, transform.tz) + rotate(transform.psiDeg, p)

    fun toPlan(transform: AlignTransform, s: Vec2): Vec2 =
        rotate(-transform.psiDeg, s - Vec2(transform.tx, transform.tz))

    fun headingOf(forwardX: Double, forwardZ: Double): Double =
        Angles.normalize(Math.toDegrees(atan2(forwardZ, forwardX)))

    fun toPlanHeading(stageDeg: Double, psiDeg: Double): Double = Angles.normalize(stageDeg - psiDeg)

    fun toStageHeading(planDeg: Double, psiDeg: Double): Double = Angles.normalize(planDeg + psiDeg)

    fun solveTwoPoint(planA: Vec2, planB: Vec2, a: Vec2, b: Vec2, groundY: Double = 0.0): TwoPointFit {
        val psi = Angles.normalize(Math.toDegrees(directionOf(a, b) - directionOf(planA, planB)))
        val translation = midpoint(a, b) - rotate(psi, midpoint(planA, planB))
        val residual = (b - a).length() - (planB - planA).length()
        return TwoPointFit(AlignTransform(psi, translation.x, translation.z, groundY), residual)
    }

    fun solveOneAnchor(which: MarkerId, planA: Vec2, planB: Vec2, p: Vec2, u: Vec2, groundY: Double = 0.0): AlignTransform {
        val psi = Angles.normalize(Math.toDegrees(atan2(u.z, u.x) - directionOf(planA, planB)))
        val anchored = if (which == MarkerId.A) planA else planB
        val translation = p - rotate(psi, anchored)
        return AlignTransform(psi, translation.x, translation.z, groundY)
    }

    private fun directionOf(from: Vec2, to: Vec2): Double = atan2(to.z - from.z, to.x - from.x)

    private fun midpoint(a: Vec2, b: Vec2): Vec2 = (a + b) * 0.5
}
