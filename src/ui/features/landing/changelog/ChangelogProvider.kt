package com.nebulousprime26.mileage_tracker.ui.features.landing.changelog

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

import com.nebulousprime26.mileage_tracker.R

/**
 * Loads the CHANGELOG.md-style markdown from `res/raw/changelog.md`,
 * resolving the `raw-nl`, `raw-de`, … variant that matches [languageTag].
 * Pass [languageTag] = null to follow the ambient system locale.
 */
class ChangelogProvider(
    private val baseContext: Context,
    private val languageTag: String?,
) {

    fun loadAll(): List<ChangelogRelease> {
        val localized = localizedContext()
        val markdown = localized.resources
            .openRawResource(R.raw.changelog)
            .bufferedReader()
            .use { it.readText() }
        return ChangelogParser.parse(markdown)
    }

    private fun localizedContext(): Context {
        if (languageTag.isNullOrBlank()) return baseContext

        val locale = Locale.forLanguageTag(languageTag)
        val config = Configuration(baseContext.resources.configuration).apply {
            setLocale(locale)
        }
        return baseContext.createConfigurationContext(config)
    }
}