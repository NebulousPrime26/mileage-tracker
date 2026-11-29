package com.nebulousprime26.mileage_tracker.ui.features.landing.changelog

import androidx.annotation.StringRes

import com.nebulousprime26.mileage_tracker.R

data class ChangelogRelease(
    val version: String,
    val date: String,
    val sections: List<ChangelogSection>,
)

data class ChangelogSection(
    val kind: SectionKind,
    val rawTitle: String,
    val displayTitle: String,
    val items: List<String>,
)

enum class SectionKind {
    Added, Fixed, Changed, Removed, Deprecated, Security, Other;

    @StringRes
    fun titleRes(): Int = when (this) {
        Added      -> R.string.changelog_section_added
        Fixed      -> R.string.changelog_section_fixed
        Changed    -> R.string.changelog_section_changed
        Removed    -> R.string.changelog_section_removed
        Deprecated -> R.string.changelog_section_deprecated
        Security   -> R.string.changelog_section_security
        Other      -> 0
    }

    companion object {
        fun fromToken(
            token: String,
            localizedLabels: Map<String, SectionKind> = emptyMap(),
        ): SectionKind {
            val normalized = token.trim().lowercase()
            localizedLabels[normalized]?.let { return it }
            return when (normalized) {
                "added", "add"               -> Added
                "fixed", "fix", "bugfix"     -> Fixed
                "changed", "change"          -> Changed
                "removed", "remove"          -> Removed
                "deprecated", "deprecate"    -> Deprecated
                "security"                   -> Security
                else                         -> Other
            }
        }
    }
}