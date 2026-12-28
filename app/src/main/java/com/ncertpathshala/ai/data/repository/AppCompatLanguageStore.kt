package com.ncertpathshala.ai.data.repository

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.ncertpathshala.ai.domain.model.ProfileLimits
import com.ncertpathshala.ai.domain.repository.LanguageStore
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Wraps AppCompat's per-app language. Call from the main thread. */
@Singleton
class AppCompatLanguageStore @Inject constructor() : LanguageStore {
    private val _tag = MutableStateFlow("")
    override val tag: StateFlow<String> = _tag.asStateFlow()

    override fun apply(tag: String) {
        refresh()
        if (tag == _tag.value) return
        _tag.value = tag
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
    }

    override fun refresh() {
        val stored = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        _tag.value = ProfileLimits.LANGUAGES.firstOrNull { stored.startsWith(it) }.orEmpty()
    }
}
