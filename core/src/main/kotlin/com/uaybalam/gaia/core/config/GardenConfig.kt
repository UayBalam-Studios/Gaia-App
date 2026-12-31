package com.uaybalam.gaia.core.config

enum class DragMode { AS_REPORTED, HAND_SCALED }

object GardenConfig {
    const val PLACE_GAP_M = 1.0
    const val PLACE_MAX_DIST_M = 12.0

    const val RAY_TAP_MAX_MS = 700L
    const val RAY_TAP_MAX_TURN_DEG = 10.0

    const val HAND_TAP_MAX_MS = 1000L

    const val LONG_PRESS_MS = 700L

    const val GROUND_MENU_MS = 1200L

    const val LONG_PRESS_RAY_MOVE_M = 0.10

    const val TWIST_MIN_DEG = 2.0

    const val TAP_DEDUPE_MS = 400L
    const val TAP_DEDUPE_M = 0.30

    const val HAND_DRAG_SLOP_M = 0.02

    const val HAND_RELEASE_REWIND_MS = 80L

    const val RAY_GROUND_EPS_M = 0.05

    const val RAY_ORIGIN_MAX_M = 3.0

    const val RAY_MIN_DROP = 0.02

    const val YAW_ROUND_DEG = 15.0
    const val QUARTER_TURN_DEG = 90.0
    const val FACE_MIN_DIST_M = 0.30
    const val NUDGE_M = 0.10
    const val DY_STEP_M = 0.02
    const val DY_MAX_M = 0.50
    val DRAG_MODE = DragMode.AS_REPORTED

    val HAND_DRAG_MODE = DragMode.AS_REPORTED

    const val HAND_DRAG_SCALE = 1.0

    val DIRECT_DRAG_MODE = DragMode.AS_REPORTED
    const val DRAG_REACH_M = 0.6
    const val DRAG_GAIN_MAX = 8.0
    const val DRAG_MIN_M = 0.01
    const val MIN_COLLIDER_M = 0.20
    const val RENDER_RADIUS_M = 60.0
    const val LOD_DIST_M = 25.0
    const val LOD_HYST_M = 2.0
    const val LOD_EVAL_HZ = 2
    const val RECENTER_JUMP_M = 0.75
    const val RECENTER_TURN_DEG = 45.0
    const val RECENTER_WINDOW_MS = 50L
    const val HMD_STALE_MS = 500L
    const val STAGE_FADE_MS = 300L
    const val ALIGN_FADE_MS = 300L
    const val PROX_FADE_M = 1.0
    const val HEAD_CLEAR_M = 0.40
    const val WALK_FADE_RADIUS_M = 4.0
    const val FADE_EVAL_HZ = 5
    const val FADE_HOLD_MS = 500L
}
