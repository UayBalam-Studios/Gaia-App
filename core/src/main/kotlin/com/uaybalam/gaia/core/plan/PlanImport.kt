package com.uaybalam.gaia.core.plan

import com.uaybalam.gaia.core.catalog.Catalog
import com.uaybalam.gaia.core.ids.IdGen

class ImportedPlan(val plan: Plan, val dropped: Int)

object PlanImport {
    fun of(source: Plan, catalog: Catalog, ids: IdGen, nowMs: Long, imported: (String) -> String): ImportedPlan {
        val (known, unknown) = source.items.partition { catalog[it.typeId] != null }
        val plan =
            source.copy(
                id = ids.planId(),
                name = PlanNaming.copy(source.name, imported),
                createdAtMs = nowMs,
                updatedAtMs = nowMs,
                site = source.site.copy(markers = source.site.markers.map { it.copy(anchorId = null) }, lastAlignedAtMs = null),
                items = known.map { it.copy(uid = ids.itemUid()) },
                pins = source.pins.map { it.copy(uid = ids.pinUid()) },
            )
        return ImportedPlan(plan, unknown.size)
    }
}
