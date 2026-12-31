package com.uaybalam.gaia.core.ids

import java.time.LocalDate

interface Clock {
    fun elapsedMs(): Long

    fun epochMs(): Long

    fun today(): LocalDate
}

class FixedClock(var nowMs: Long = 0L, var date: LocalDate = LocalDate.of(2026, 1, 1)) : Clock {
    override fun elapsedMs(): Long = nowMs

    override fun epochMs(): Long = nowMs

    override fun today(): LocalDate = date
}
