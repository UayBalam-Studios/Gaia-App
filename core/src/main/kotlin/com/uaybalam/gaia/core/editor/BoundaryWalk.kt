package com.uaybalam.gaia.core.editor

import com.uaybalam.gaia.core.config.BoundaryWalkConfig
import com.uaybalam.gaia.core.config.PlotConfig
import com.uaybalam.gaia.core.geom.Vec2

sealed interface WalkStep {
    data class Added(val corner: Vec2) : WalkStep

    data class Ignored(val reason: String) : WalkStep

    data object Closes : WalkStep
}

object BoundaryWalk {
    const val TOO_CLOSE = "too_close"
    const val TOO_MANY = "too_many"

    fun add(corners: List<Vec2>, at: Vec2): WalkStep {
        val corner = Snap.rounded(at)
        if (corners.size >= MIN_TO_CLOSE && corner.distanceTo(corners.first()) <= BoundaryWalkConfig.CLOSE_M) return WalkStep.Closes
        if (corners.isNotEmpty() && corner.distanceTo(corners.last()) <= BoundaryWalkConfig.MIN_STEP_M) return WalkStep.Ignored(TOO_CLOSE)
        if (corners.size >= PlotConfig.MAX_VERTICES) return WalkStep.Ignored(TOO_MANY)
        return WalkStep.Added(corner)
    }

    private const val MIN_TO_CLOSE = 3
}
