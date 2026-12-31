package com.uaybalam.gaia.core.plan

import com.uaybalam.gaia.core.garden.MarkerId

data class SiteMarker(val id: MarkerId, val x: Double, val z: Double, val label: String, val anchorId: String? = null)
