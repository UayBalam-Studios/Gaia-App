package com.uaybalam.gaia.core.safety

object SafetySchedule {
    fun breaksDue(stageOpenMs: Long, breakMinutes: Int): Int {
        if (breakMinutes <= 0 || stageOpenMs < 0) return 0
        return (stageOpenMs / (breakMinutes * MS_PER_MINUTE)).toInt()
    }

    private const val MS_PER_MINUTE = 60_000L
}
