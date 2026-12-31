package com.uaybalam.gaia.core.garden

import com.uaybalam.gaia.core.geom.Vec2

enum class AlignSource { START, MARKERS, ANCHORS, ANCHOR_ONE, CORNERS }

enum class PinchPurpose { MARKERS, CORNERS, NEW_MARKERS, FIT }

sealed interface AlignStep {
    data object NotStarted : AlignStep

    data object LoadingAnchors : AlignStep

    data object GroundCheck : AlignStep

    data class PinchA(val purpose: PinchPurpose) : AlignStep

    data class PinchB(val purpose: PinchPurpose) : AlignStep

    data class Labels(val marker: MarkerId) : AlignStep

    data object SideOffer : AlignStep

    data object Aligned : AlignStep
}

data class AlignState(
    val step: AlignStep = AlignStep.NotStarted,
    val groundY: Double = 0.0,
    val groundBase: Double = 0.0,
    val transform: AlignTransform? = null,
    val source: AlignSource? = null,
    val residualM: Double = 0.0,
    val a: Vec2? = null,
    val b: Vec2? = null,
    val labelA: String? = null,
    val labelB: String? = null,
    val pendingFit: TwoPointFit? = null,
    val groundCheckFromAligned: Boolean = false,
    val stale: Boolean = false,
    val fromAligned: Boolean = false,
    val loadToken: Int = 0,
    val loadStartedAtMs: Long = 0L,
    val rebaseReason: String? = null,
    val anchorPoses: Map<MarkerId, AnchorPose> = emptyMap(),
    val cornerI: Int = 0,
    val cornerJ: Int = 1,
    val sideEdge: Int? = null,
)
