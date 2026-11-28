package com.nebulousprime26.mileage_tracker.ui.features.changelog

/**
 * One released version as parsed from the CHANGELOG.md-style markdown.
 */
data class ChangelogRelease(
    val version: String,
    val date: String,
    val sections: List<ChangelogSection>,
)

/**
 * One `### <title>` block inside a release (e.g. "Added", "Fixed").
 */
data class ChangelogSection(
    val title: String,
    val items: List<String>,
)