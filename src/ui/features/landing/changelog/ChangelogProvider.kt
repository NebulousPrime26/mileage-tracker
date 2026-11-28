package com.nebulousprime26.mileage_tracker.ui.features.changelog

import android.content.Context
import com.nebulousprime26.mileage_tracker.R

class ChangelogProvider(private val context: Context) {

    /** All releases, newest first, localized by the current device locale. */
    fun loadAll(): List<ChangelogRelease> =
        ChangelogParser.parse(context.getString(R.string.changelog_markdown))
}