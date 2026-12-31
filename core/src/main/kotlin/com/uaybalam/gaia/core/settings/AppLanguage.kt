package com.uaybalam.gaia.core.settings

import java.util.Locale

enum class AppLanguage(val tag: String, val key: String) {
    SYSTEM("", "system"),
    ENGLISH("en", "en"),
    SPANISH("es", "es"),
    CHINESE("zh-Hans", "zh"),
    ;

    companion object {
        fun ofTags(tags: String): AppLanguage {
            val first = Locale.forLanguageTag(tags.substringBefore(',').trim()).language
            return entries.firstOrNull { it != SYSTEM && Locale.forLanguageTag(it.tag).language == first } ?: SYSTEM
        }

        fun ofKey(key: String?): AppLanguage? = entries.firstOrNull { it.key == key }

        fun locale(wordsTag: String, device: Locale): Locale {
            val words = Locale.forLanguageTag(wordsTag)
            return if (device.language == words.language) device else words
        }
    }
}
