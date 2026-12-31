package com.uaybalam.gaia.core.sheet

import com.uaybalam.gaia.core.config.ExportConfig
import java.util.Locale

object Slug {
    fun of(name: String): String =
        name.lowercase(Locale.ROOT)
            .replace(OUTSIDE, "-")
            .trim('-')
            .take(ExportConfig.SLUG_MAX_CHARS)
            .trimEnd('-')
            .ifEmpty { ExportConfig.SLUG_EMPTY }

    fun fileName(planName: String, stamp: String, extension: String): String = "${ExportConfig.FILE_PREFIX}-${of(planName)}-$stamp.$extension"

    private val OUTSIDE = Regex("[^a-z0-9]+")
}
