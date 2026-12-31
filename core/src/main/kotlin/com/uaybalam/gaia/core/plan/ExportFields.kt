package com.uaybalam.gaia.core.plan

object ExportFields {
    fun of(plan: Plan, includeLocation: Boolean): Plan =
        plan.copy(
            plot = if (includeLocation) plan.plot else plan.plot.copy(location = null),
            site = plan.site.copy(markers = plan.site.markers.map { it.copy(anchorId = null) }),
        )

    fun encode(plan: Plan, includeLocation: Boolean): String = PlanCodec.encode(of(plan, includeLocation))
}
