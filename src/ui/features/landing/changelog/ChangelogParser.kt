package com.nebulousprime26.mileage_tracker.ui.features.landing.changelog

/**
 * Minimal CHANGELOG.md parser. Supports:
 *   ## [1.2.0] - 2025-01-15   (release header with date)
 *   ## [1.2.0]                (release header without date)
 *   ## 1.2.0 - 2025-01-15
 *   ## 1.2.0
 *   ### added                 (section header — canonical token, case-insensitive)
 *   ### Fixed                 (tolerated; lowercased before matching)
 *   - Bullet item
 *   * Bullet item
 *
 * Blank lines are ignored. Any other line is ignored.
 * Order is preserved (newest first, matching the markdown).
 *
 * Section headers are expected to be language-neutral tokens (`added`,
 * `fixed`, `changed`, …). Known tokens become [SectionKind] enum values
 * and the UI renders the localized title from string resources. Unknown
 * tokens land in [SectionKind.Other] and the raw header text is shown
 * verbatim — no per-language mapping is required here.
 */
object ChangelogParser {

    private val RELEASE_WITH_DATE = Regex("""^##\s+\[?([^\]\s]+)\]?\s*-\s*(.+)$""")
    private val RELEASE_ONLY     = Regex("""^##\s+\[?([^\]\s]+)\]?\s*$""")
    private val SECTION          = Regex("""^###\s+(.+)$""")
    private val BULLET           = Regex("""^[-*]\s+(.+)$""")

    fun parse(markdown: String): List<ChangelogRelease> {
        val releases = mutableListOf<ChangelogRelease>()

        var currentVersion: String? = null
        var currentDate: String = ""
        val currentSections = mutableListOf<ChangelogSection>()

        var sectionKind: SectionKind? = null
        var sectionTitle: String? = null
        var sectionItems = mutableListOf<String>()

        fun flushSection() {
            val kind = sectionKind ?: return
            currentSections += ChangelogSection(
                kind = kind,
                rawTitle = sectionTitle ?: "",
                items = sectionItems.toList(),
            )
            sectionKind = null
            sectionTitle = null
            sectionItems = mutableListOf()
        }

        fun flushRelease() {
            flushSection()
            val version = currentVersion
            if (version != null) {
                releases += ChangelogRelease(
                    version = version,
                    date = currentDate,
                    sections = currentSections.toList(),
                )
            }
            currentVersion = null
            currentDate = ""
            currentSections.clear()
        }

        markdown.lineSequence().map { it.trim() }.forEach { line ->
            when {
                line.isEmpty() -> Unit

                RELEASE_WITH_DATE.matches(line) -> {
                    flushRelease()
                    val m = RELEASE_WITH_DATE.find(line)!!
                    currentVersion = m.groupValues[1].trim()
                    currentDate = m.groupValues[2].trim()
                }

                RELEASE_ONLY.matches(line) -> {
                    flushRelease()
                    currentVersion = RELEASE_ONLY.find(line)!!.groupValues[1].trim()
                    currentDate = ""
                }

                SECTION.matches(line) -> {
                    flushSection()
                    val token = SECTION.find(line)!!.groupValues[1].trim()
                    sectionKind = SectionKind.fromToken(token)
                    sectionTitle = token
                }

                BULLET.matches(line) -> {
                    sectionItems += BULLET.find(line)!!.groupValues[1].trim()
                }
            }
        }
        flushRelease()
        return releases
    }
}