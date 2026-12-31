package com.uaybalam.gaia.core.sun

import com.uaybalam.gaia.core.config.SunConfig
import com.uaybalam.gaia.core.plan.SunMode
import com.uaybalam.gaia.core.plan.SunSettings
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

object SunClock {
    fun instantMs(sun: SunSettings, nowMs: Long, zone: ZoneId): Long =
        when (sun.mode) {
            SunMode.NOW -> nowMs
            SunMode.CHOSEN ->
                LocalDateTime.of(chosenDate(sun, nowMs, zone), LocalTime.MIDNIGHT)
                    .plusMinutes(sun.minuteOfDay.toLong())
                    .atZone(zone)
                    .toInstant()
                    .toEpochMilli()
        }

    fun chosenDate(sun: SunSettings, nowMs: Long, zone: ZoneId): LocalDate = sun.date ?: localDate(nowMs, zone)

    fun localDate(nowMs: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()

    fun minuteOfDay(sun: SunSettings, nowMs: Long, zone: ZoneId): Int =
        when (sun.mode) {
            SunMode.NOW -> Instant.ofEpochMilli(nowMs).atZone(zone).toLocalTime().let { it.hour * MINUTES_PER_HOUR + it.minute }
            SunMode.CHOSEN -> sun.minuteOfDay
        }

    fun sliderMinute(minute: Double): Int {
        val step = SunConfig.SLIDER_STEP_MIN
        return (round(minute / step).toInt() * step).coerceIn(SunConfig.SLIDER_MIN_MINUTE, SunConfig.SLIDER_MAX_MINUTE)
    }

    fun clockText(minute: Int): String = String.format(Locale.US, "%02d:%02d", minute / MINUTES_PER_HOUR, minute % MINUTES_PER_HOUR)

    fun zoneDiffers(lonDeg: Double, offsetSeconds: Int): Boolean {
        val zoneLon = offsetSeconds / SECONDS_PER_HOUR * DEG_PER_HOUR
        val apart = abs((lonDeg - zoneLon).mod(FULL_TURN))
        return minOf(apart, FULL_TURN - apart) > SunConfig.TZ_WARN_DEG
    }

    private const val MINUTES_PER_HOUR = 60
    private const val SECONDS_PER_HOUR = 3600.0
    private const val DEG_PER_HOUR = 15.0
    private const val FULL_TURN = 360.0
}
