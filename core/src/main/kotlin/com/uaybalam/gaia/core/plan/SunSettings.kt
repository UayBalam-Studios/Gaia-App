package com.uaybalam.gaia.core.plan

import java.time.LocalDate

enum class SunMode { NOW, CHOSEN }

data class SunSettings(
    val mode: SunMode = SunMode.NOW,
    val date: LocalDate? = null,
    val minuteOfDay: Int = DEFAULT_MINUTE,
    val shadows: Boolean = false,
) {
    private companion object {
        const val DEFAULT_MINUTE = 600
    }
}
