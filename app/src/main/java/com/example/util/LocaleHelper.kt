package com.example.util

import android.content.Context
import android.content.res.Configuration
import com.example.data.local.PlayerPreferences
import com.example.ui.theme.AppLanguage
import java.util.Locale

object LocaleHelper {
    fun wrapContext(base: Context): Context {
        val language = runCatching {
            PlayerPreferences(base).getAppLanguage()
        }.getOrDefault(AppLanguage.BENGALI)
        AppLocaleConfig.useBengaliDigits = (language == AppLanguage.BENGALI)
        val locale = Locale.forLanguageTag(language.tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }
}
