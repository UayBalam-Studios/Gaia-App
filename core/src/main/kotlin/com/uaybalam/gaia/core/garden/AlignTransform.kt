package com.uaybalam.gaia.core.garden

data class AlignTransform(val psiDeg: Double, val tx: Double, val tz: Double, val groundY: Double = 0.0) {
    companion object {
        val IDENTITY = AlignTransform(0.0, 0.0, 0.0)
    }
}
