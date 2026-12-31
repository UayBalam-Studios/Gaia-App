package com.uaybalam.gaia.core.plan

import com.uaybalam.gaia.core.config.PreviewConfig

data class MapView(
    val zoomLevel: Int = 0,
    val centerX: Double = 0.0,
    val centerZ: Double = 0.0,
    val northUp: Boolean = false,
    val azimuthDeg: Double = PreviewConfig.DEFAULT_AZIM_DEG,
    val elevationDeg: Double = PreviewConfig.DEFAULT_ELEV_DEG,
) {
    val isUnset: Boolean get() = this == MapView()
}
