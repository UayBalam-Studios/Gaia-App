package com.uaybalam.gaia.core.plan

import com.uaybalam.gaia.core.garden.MarkerId

data class Site(val markers: List<SiteMarker> = emptyList(), val lastAlignedAtMs: Long? = null) {
    val hasMarkers: Boolean get() = markers.size == 2

    fun marker(id: MarkerId): SiteMarker? = markers.firstOrNull { it.id == id }
}
