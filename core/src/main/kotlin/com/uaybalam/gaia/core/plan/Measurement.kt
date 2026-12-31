package com.uaybalam.gaia.core.plan

import com.uaybalam.gaia.core.geom.Vec2

data class Measurement(val a: Vec2, val b: Vec2) {
    val length: Double get() = a.distanceTo(b)
}
