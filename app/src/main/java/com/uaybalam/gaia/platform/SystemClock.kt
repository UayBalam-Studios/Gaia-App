package com.uaybalam.gaia.platform

import com.uaybalam.gaia.core.ids.Clock
import java.time.LocalDate

object SystemClock : Clock {
    override fun elapsedMs(): Long = android.os.SystemClock.elapsedRealtime()

    override fun epochMs(): Long = System.currentTimeMillis()

    override fun today(): LocalDate = LocalDate.now()
}
