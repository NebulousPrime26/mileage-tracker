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
    /** Raw `### <token>` text from the markdown. Only used for [SectionKind.Other]. */
    val rawTitle: String,
    val items: List<String>,
)

enum class SectionKind {
    Added, Fixed, Changed, Removed, Deprecated, Security, Other;

    /** Resource ID for the localized section header. */
    @StringRes
    fun titleRes(): Int = when (this) {
        Added      -> R.string.changelog_section_added
        Fixed      -> R.string.changelog_section_fixed
        Changed    -> R.string.changelog_section_changed
        Removed    -> R.string.changelog_section_removed
        Deprecated -> R.string.changelog_section_deprecated
        Security   -> R.string.changelog_section_security
        Other      -> 0 // never used; caller falls back to rawTitle
    }

    companion object {
        /** Canonical, language-neutral tokens. Aliases are cheap and cost nothing. */
        fun fromToken(token: String): SectionKind = when (token.trim().lowercase()) {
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