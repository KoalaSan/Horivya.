package com.horivya.app.ui.common

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
const val DEFAULT_APP_LANGUAGE = "es"

/** Applies the explicit app language; an empty tag follows the system language. */
fun applyAppLanguage(context: Context, language: String) {
    val tag = language.takeIf { it == "es" || it == "en" }.orEmpty()
    context.getSharedPreferences("app_locale", Context.MODE_PRIVATE).edit().putString("language", tag).apply()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.getSystemService(LocaleManager::class.java)?.applicationLocales =
            if (tag.isEmpty()) android.os.LocaleList.getEmptyLocaleList() else android.os.LocaleList.forLanguageTags(tag)
    } else {
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocales(if (tag.isEmpty()) android.os.LocaleList.getEmptyLocaleList() else android.os.LocaleList.forLanguageTags(tag))
        context.resources.updateConfiguration(configuration, context.resources.displayMetrics)
    }
}

fun savedAppLanguage(context: Context): String {
    val preferences = context.getSharedPreferences("app_locale", Context.MODE_PRIVATE)
    return if (!preferences.contains("language")) DEFAULT_APP_LANGUAGE
    else preferences.getString("language", "").orEmpty()
}

/** Returns a context with the selected app locale, including for Glance receivers and widget configuration UIs. */
fun localizedContext(context: Context): Context {
    val language = savedAppLanguage(context)
    if (language.isBlank()) return context
    val configuration = Configuration(context.resources.configuration)
    configuration.setLocales(android.os.LocaleList.forLanguageTags(language))
    return context.createConfigurationContext(configuration)
}

