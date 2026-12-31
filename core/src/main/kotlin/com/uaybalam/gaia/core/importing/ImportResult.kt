package com.uaybalam.gaia.core.importing

import com.uaybalam.gaia.core.geo.GeoPoint
import com.uaybalam.gaia.core.geom.Vec2

enum class ImportFormat(val evt: String) { KML("KML"), GEOJSON("GeoJSON"), GPX("GPX"), CSV("CSV") }

enum class ImportError { NO_POLYGON, SELF_INTERSECTS, TOO_LARGE, TOO_SMALL, UNREADABLE }

sealed interface ImportResult {
    data class Ok(val format: ImportFormat, val vertices: List<Vec2>, val origin: GeoPoint, val points: Int, val areaM2: Double) : ImportResult

    data class Failed(val error: ImportError, val format: ImportFormat?) : ImportResult
}

class UnreadableFile(message: String) : Exception(message)
