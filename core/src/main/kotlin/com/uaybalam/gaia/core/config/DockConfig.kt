package com.uaybalam.gaia.core.config

object DockConfig {
    const val W_M = 0.64
    const val H_M = 0.40
    const val W_DP = 1024
    const val H_DP = 640
    const val DIST_M = 0.70
    const val DROP_M = 0.45
    const val YAW_OFFSET_DEG = -45.0
    const val TILT_DEG = 20.0
    const val FOLLOW_DIST_M = 1.5
    const val FOLLOW_ANGLE_DEG = 90.0
    const val FOLLOW_MIN_DIST_M = 0.55
    const val WALK_SPEED_MPS = 0.4
    const val WALK_WINDOW_MS = 300L
    const val STILL_MS = 800L
    const val PIN_RELEASE_DIST_M = 5.0

    const val HEAD_SMOOTH_MS = 150.0

    const val GLIDE_OMEGA = 8.0

    const val GLIDE_DONE_M = 0.005
    const val GLIDE_DONE_MPS = 0.01
    const val GLIDE_DONE_DEG = 0.5
    const val GLIDE_DONE_DEG_PER_S = 1.0

    const val DRAG_MIN_M = 0.35
    const val DRAG_MAX_M = 3.0

    const val DRAG_RAY_MAX_OFF_M = 0.5

    const val BAR_W_M = 0.16
    const val BAR_H_M = 0.018
    const val BAR_GAP_M = 0.03
    const val BAR_HIT_W_M = 0.26
    const val BAR_HIT_H_M = 0.06
    const val BAR_HIT_D_M = 0.03
    const val MINIMAP_RADIUS_M = 15.0
    const val MINIMAP_HZ = 5
    const val MINIMAP_MARGIN_DP = 8.0

    const val BLOCK_PAD_M = 0.10

    const val HAND_DROP_M = 0.50

    const val NOTICE_W_M = 0.40
    const val NOTICE_H_M = 0.08
    const val NOTICE_DIST_M = 1.2
    const val NOTICE_DROP_M = 0.15
}
