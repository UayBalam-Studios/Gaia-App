package com.uaybalam.gaia.core.plan

import com.uaybalam.gaia.core.catalog.Catalog
import com.uaybalam.gaia.core.catalog.CatalogItem
import com.uaybalam.gaia.core.money.Region

data class TypeTotal(val type: CatalogItem, val count: Int, val subtotal: Int, val uids: List<String>)

data class PlanTotals(val region: Region, val count: Int, val total: Int, val rows: List<TypeTotal>) {
    companion object {
        val EMPTY = PlanTotals(Region.US, 0, 0, emptyList())

        fun of(plan: Plan, catalog: Catalog): PlanTotals {
            val byType = plan.items.groupBy { it.typeId }
            val rows =
                catalog.items.mapNotNull { type ->
                    val items = byType[type.id] ?: return@mapNotNull null
                    TypeTotal(type, items.size, items.size * type.price.inRegion(plan.region), items.map { it.uid })
                }
            return PlanTotals(plan.region, rows.sumOf { it.count }, rows.sumOf { it.subtotal }, rows)
        }
    }
}
