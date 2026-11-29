package com.nebulousprime26.mileage_tracker.ui.features.landing.changelog

import android.content.Context
import com.nebulousprime26.mileage_tracker.R

class ChangelogProvider(private val context: Context) {

    fun loadAll(): List<ChangelogRelease> {
        val markdown = context.resources
            .openRawResource(R.raw.changelog)
            .bufferedReader()
            .use { it.readText() }
        return ChangelogParser.parse(markdown)
    }
}