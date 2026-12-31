package com.uaybalam.gaia.core.plan

import com.uaybalam.gaia.core.log.Evt

class PlanResult(
    val plan: Plan,
    val events: List<Evt> = emptyList(),
    val rejection: Rejection? = null,
    val newUid: String? = null,
    val newPinUid: String? = null,
)
