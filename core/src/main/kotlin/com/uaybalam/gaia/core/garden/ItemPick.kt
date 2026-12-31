package com.uaybalam.gaia.core.garden

import com.uaybalam.gaia.core.catalog.Catalog
import com.uaybalam.gaia.core.config.PickConfig
import com.uaybalam.gaia.core.geom.Vec2
import com.uaybalam.gaia.core.plan.PlacedItem

object ItemPick {
    fun near(
        items: List<PlacedItem>,
        catalog: Catalog,
        at: Vec2,
        hit: String? = null,
        radius: Double = PickConfig.RADIUS_M,
        max: Int = PickConfig.MAX_ITEMS,
    ): List<String> {
        class Candidate(val uid: String, val distance: Double, val area: Double, val center: Double)
        val found = ArrayList<Candidate>()
        for (item in items) {
            val type = catalog[item.typeId] ?: continue
            val footprint = item.footprint(type)
            val distance = footprint.distanceTo(at)
            if (distance > radius && item.uid != hit) continue
            found += Candidate(item.uid, distance, footprint.halfW * footprint.halfD, footprint.center.distanceTo(at))
        }
        found.sortWith(compareBy<Candidate>({ it.distance }, { it.area }, { it.center }))
        val listed = found.take(max).map { it.uid }
        if (hit == null || hit in listed || found.none { it.uid == hit }) return listed
        return listed.dropLast(1) + hit
    }
}
