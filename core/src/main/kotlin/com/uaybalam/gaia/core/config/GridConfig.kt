package com.uaybalam.gaia.core.config

object GridConfig {
    const val GRID_RADIUS_M = 4.0

    const val MARKER_BOUNDS_DEPTH_RATIO = 1.0

    const val MAX_LINES_PER_AXIS = 300

    const val BOUNDS_LINE_WIDTH_M = 0.035
    const val BOUNDS_DASH_M = 0.40
    const val BOUNDS_GAP_M = 0.20
    const val BOUNDS_LIFT_M = 0.004
    const val CHECK_GRID_STEP_M = 0.5
    const val MIN_LINE_STEP_M = 0.25
    const val REBUILD_MOVE_M = 1.0
    const val LINE_WIDTH_M = 0.01
    const val LINE_LIFT_M = 0.002

    const val SNAP_ON = true
    const val STEP_METRIC_M = 0.25
    const val STEP_IMPERIAL_FT = 1.0
    val STEPS_METRIC_M = listOf(0.10, 0.25, 0.50, 1.00)
    val STEPS_IMPERIAL_FT = listOf(0.5, 1.0, 2.0, 3.0)
}
