package com.uaybalam.gaia.core.plan

import com.uaybalam.gaia.core.money.Region
import com.uaybalam.gaia.core.units.UnitSystem

data class PlanContent(
    val plot: Plot,
    val items: List<PlacedItem>,
    val pins: List<Pin>,
    val measurements: List<Measurement>,
)

data class Plan(
    val id: String,
    val name: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val units: UnitSystem,
    val region: Region,
    val plot: Plot = Plot(),
    val site: Site = Site(),
    val items: List<PlacedItem> = emptyList(),
    val pins: List<Pin> = emptyList(),
    val measurements: List<Measurement> = emptyList(),
    val sun: SunSettings = SunSettings(),
    val map: MapView = MapView(),
) {
    val content: PlanContent get() = PlanContent(plot, items, pins, measurements)

    val isEmpty: Boolean get() = items.isEmpty() && pins.isEmpty() && measurements.isEmpty() && !plot.hasBoundary

    fun item(uid: String): PlacedItem? = items.firstOrNull { it.uid == uid }

    fun withContent(content: PlanContent): Plan =
        copy(plot = content.plot, items = content.items, pins = content.pins, measurements = content.measurements)
}
