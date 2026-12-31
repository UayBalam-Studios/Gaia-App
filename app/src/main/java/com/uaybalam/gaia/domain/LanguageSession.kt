package com.uaybalam.gaia.domain

import com.uaybalam.gaia.core.settings.AppLanguage
import com.uaybalam.gaia.data.language.LanguageStore
import com.uaybalam.gaia.log.GaiaLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LanguageSession(
    private val store: LanguageStore,
    startTag: String,
    private val gardenOpen: () -> Boolean,
    private val scope: CoroutineScope,
) {
    private val _choice = MutableStateFlow<AppLanguage?>(null)
    private val _wordsTag = MutableStateFlow(startTag)

    val choice: StateFlow<AppLanguage?> = _choice.asStateFlow()

    val wordsTag: StateFlow<String> = _wordsTag.asStateFlow()

    fun onShown(tag: String) {
        if (tag != _wordsTag.value) {
            _wordsTag.value = tag
            GaiaLog.evt("language_shown", "tag" to tag)
        }
        scope.launch { _choice.value = platform { store.load() }.getOrNull() }
    }

    fun choose(language: AppLanguage) {
        if (language == _choice.value) return
        if (gardenOpen()) {
            GaiaLog.evt("intent_ignored", "reason" to "garden_open")
            return
        }
        GaiaLog.evt("settings_changed", "key" to "language", "value" to language.key)
        val before = _choice.value
        _choice.value = language
        scope.launch {
            val saved =
                platform {
                    store.save(language)
                    store.load()
                }
            _choice.value = saved.getOrDefault(before)
        }
    }

    private suspend fun platform(call: () -> AppLanguage?): Result<AppLanguage?> =
        withContext(Dispatchers.IO) { runCatching(call) }
            .onFailure { GaiaLog.evt("language_failed", "error" to it.javaClass.simpleName) }
}
