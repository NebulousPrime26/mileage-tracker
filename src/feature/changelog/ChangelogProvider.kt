package com.nebulousprime26.mileage_tracker.feature.changelog

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import com.nebulousprime26.mileage_tracker.R
import java.util.Locale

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

        return parse(markdown, localized)
    }

    internal fun parseVersion(markdown: String, version: String): ChangelogRelease? =
        parse(markdown, localizedContext()).firstOrNull { release ->
            release.version == version && release.sections.any { it.items.isNotEmpty() }
        }

    private fun parse(markdown: String, localized: Context): List<ChangelogRelease> =
        ChangelogParser.parse(markdown, buildLabelToKindMap(localized), buildKindToTitleMap(localized))

    private fun localizedContext(): Context {
        val locale = resolveEffectiveLocale() ?: return baseContext
        val config = Configuration(baseContext.resources.configuration).apply {
            setLocale(locale)
        }
        return baseContext.createConfigurationContext(config)
    }

    private fun resolveEffectiveLocale(): Locale? {
        if (!languageTag.isNullOrBlank()) {
            return Locale.forLanguageTag(languageTag)
        }
        val appLocales = AppCompatDelegate.getApplicationLocales()
        if (!appLocales.isEmpty) {
            return appLocales[0]
        }
        return null
    }

    private fun buildLabelToKindMap(ctx: Context): Map<String, SectionKind> {
        val map = mutableMapOf<String, SectionKind>()
        SectionKind.entries.forEach { kind ->
            val resId = kind.titleRes()
            if (resId != 0) {
                map[ctx.getString(resId).lowercase()] = kind
            }
        }
        return map
    }

    private fun buildKindToTitleMap(ctx: Context): Map<SectionKind, String> {
        val map = mutableMapOf<SectionKind, String>()
        SectionKind.entries.forEach { kind ->
            val resId = kind.titleRes()
            if (resId != 0) {
                map[kind] = ctx.getString(resId)
            }
        }
        return map
    }
}