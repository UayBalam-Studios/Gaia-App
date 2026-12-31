package com.uaybalam.gaia.data.language

import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList
import com.uaybalam.gaia.core.settings.AppLanguage
import java.util.Locale

interface LanguageStore {
    fun load(): AppLanguage?

    fun save(language: AppLanguage)

    fun systemCountry(): String
}

class SystemLanguageStore(private val context: Context) : LanguageStore {
    private val manager: LocaleManager? by lazy { context.getSystemService(LocaleManager::class.java) }

    override fun load(): AppLanguage? = manager?.let { AppLanguage.ofTags(it.applicationLocales.toLanguageTags()) }

    override fun save(language: AppLanguage) {
        manager?.applicationLocales = LocaleList.forLanguageTags(language.tag)
    }

    override fun systemCountry(): String {
        val locales = manager?.systemLocales
        return if (locales == null || locales.isEmpty) Locale.getDefault().country else locales[0].country
    }
}
