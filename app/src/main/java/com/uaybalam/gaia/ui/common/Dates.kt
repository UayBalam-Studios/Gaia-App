package com.uaybalam.gaia.ui.common

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.uaybalam.gaia.R
import com.uaybalam.gaia.core.settings.AppLanguage
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

class Dates(wordsTag: String) {
    private val locale = AppLanguage.locale(wordsTag, Locale.getDefault())
    private val day = formatter(DAY)
    private val dayTime = formatter(DAY_TIME)
    private val full = formatter(FULL)

    fun day(atMs: Long): String = day.format(zoned(atMs))

    fun dayTime(atMs: Long): String = dayTime.format(zoned(atMs))

    fun full(atMs: Long): String = full.format(zoned(atMs))

    fun medium(date: LocalDate): String = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))

    private fun formatter(skeleton: String) = DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)

    private fun zoned(atMs: Long) = Instant.ofEpochMilli(atMs).atZone(ZoneId.systemDefault())

    private companion object {
        const val DAY = "MMMd"
        const val DAY_TIME = "MMMdHHmm"
        const val FULL = "yMMMd"
    }
}

@Composable
fun rememberDates(): Dates {
    val tag = stringResource(R.string.language_tag)
    return remember(tag) { Dates(tag) }
}
