package com.uaybalam.gaia.core.importing

import com.uaybalam.gaia.core.geo.GeoPoint
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

object GeoJsonReader {
    fun read(text: String): List<GeoPoint> {
        val root =
            try {
                Json.parseToJsonElement(text)
            } catch (e: SerializationException) {
                throw UnreadableFile("not JSON")
            }
        val geometry = geometryOf(root as? JsonObject ?: return emptyList()) ?: return emptyList()
        val coordinates = geometry["coordinates"] as? JsonArray ?: return emptyList()
        val ring =
            when (typeOf(geometry)) {
                POLYGON -> coordinates.getOrNull(0)
                MULTI_POLYGON -> (coordinates.getOrNull(0) as? JsonArray)?.getOrNull(0)
                else -> null
            } as? JsonArray ?: return emptyList()
        return ring.mapNotNull(::position)
    }

    private fun geometryOf(node: JsonObject): JsonObject? =
        when (typeOf(node)) {
            FEATURE_COLLECTION ->
                (node["features"] as? JsonArray)
                    ?.mapNotNull { (it as? JsonObject)?.let(::geometryOf) }
                    ?.firstOrNull()
            FEATURE -> (node["geometry"] as? JsonObject)?.takeIf { typeOf(it) in POLYGONS }
            in POLYGONS -> node
            else -> null
        }

    private fun typeOf(node: JsonObject): String? = (node["type"] as? JsonPrimitive)?.content

    private fun position(element: JsonElement): GeoPoint? {
        val pair = element as? JsonArray ?: return null
        if (pair.size < 2) return null
        val lon = (pair[0] as? JsonPrimitive)?.doubleOrNull ?: return null
        val lat = (pair[1] as? JsonPrimitive)?.doubleOrNull ?: return null
        return GeoPoint(lat, lon)
    }

    private const val FEATURE_COLLECTION = "FeatureCollection"
    private const val FEATURE = "Feature"
    private const val POLYGON = "Polygon"
    private const val MULTI_POLYGON = "MultiPolygon"
    private val POLYGONS = setOf(POLYGON, MULTI_POLYGON)
}
