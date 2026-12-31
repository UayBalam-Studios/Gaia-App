package com.uaybalam.gaia.core.plan

import com.uaybalam.gaia.core.geo.GeoPoint
import com.uaybalam.gaia.core.geom.Vec2

enum class PlotShape { NONE, RECT, POLYGON }

enum class PlotSource { NONE, TYPED, EDITED, IMPORTED, WALKED }

enum class NorthSource { NONE, TYPED, FACED, IMPORTED }

data class ImportInfo(val format: String, val fileName: String, val points: Int)

data class Plot(
    val vertices: List<Vec2> = emptyList(),
    val shape: PlotShape = PlotShape.NONE,
    val source: PlotSource = PlotSource.NONE,
    val importInfo: ImportInfo? = null,
    val northBearingDeg: Double? = null,
    val northSource: NorthSource = NorthSource.NONE,
    val location: GeoPoint? = null,
) {
    val hasBoundary: Boolean get() = vertices.isNotEmpty()
}
