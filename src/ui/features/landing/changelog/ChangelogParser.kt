package com.nebulousprime26.mileage_tracker.ui.features.changelog

/**
 * Minimal CHANGELOG.md parser. Supports:
 *   ## [1.2.0] - 2025-01-15   (release header, date optional)
 *   ## [1.2.0]
 *   ## 1.2.0 - 2025-01-15
 *   ## 1.2.0
 *   ### Added                  (section header)
 *   - Bullet item
 *   * Bullet item
 *
 * Blank lines are ignored. Any other line is ignored.
 * Order is preserved (newest first, matching the markdown).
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

        var sectionTitle: String? = null
        var sectionItems = mutableListOf<String>()

        fun flushSection() {
            val title = sectionTitle ?: return
            currentSections += ChangelogSection(title, sectionItems.toList())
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
                    sectionTitle = SECTION.find(line)!!.groupValues[1].trim()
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