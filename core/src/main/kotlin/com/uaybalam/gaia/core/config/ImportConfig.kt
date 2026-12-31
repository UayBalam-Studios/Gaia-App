package com.uaybalam.gaia.core.config

object ImportConfig {
    const val MAX_BYTES = 5_000_000

    val BOUNDARY_MIME_TYPES =
        listOf(
            "application/vnd.google-earth.kml+xml",
            "application/geo+json",
            "application/json",
            "application/gpx+xml",
            "text/csv",
            "text/plain",
        )

    val PLAN_MIME_TYPES = listOf("application/json", "text/plain", "application/octet-stream")

    const val CLOSE_EPS_DEG = 1e-7

    const val MERGE_M = 0.05

    const val MAX_POINTS = 64

    const val SIMPLIFY_TOLERANCE_M = 0.10
}
