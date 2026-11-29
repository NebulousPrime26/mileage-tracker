package com.nebulousprime26.mileage_tracker.ui.features.landing.changelog

object ChangelogParser {

    private val RELEASE_WITH_DATE = Regex("""^##\s+\[?([^\]\s]+)\]?\s*-\s*(.+)$""")
    private val RELEASE_ONLY     = Regex("""^##\s+\[?([^\]\s]+)\]?\s*$""")
    private val SECTION          = Regex("""^###\s+(.+)$""")
    private val BULLET           = Regex("""^[-*]\s+(.+)$""")

    fun parse(
        markdown: String,
        localizedLabels: Map<String, SectionKind> = emptyMap(),
        displayTitles: Map<SectionKind, String> = emptyMap(),
    ): List<ChangelogRelease> {
        val releases = mutableListOf<ChangelogRelease>()

        var currentVersion: String? = null
        var currentDate: String = ""
        val currentSections = mutableListOf<ChangelogSection>()

        var sectionKind: SectionKind? = null
        var sectionRawTitle: String? = null
        var sectionDisplayTitle: String? = null
        var sectionItems = mutableListOf<String>()

        fun flushSection() {
            val kind = sectionKind ?: return
            val raw = sectionRawTitle ?: ""
            currentSections += ChangelogSection(
                kind = kind,
                rawTitle = raw,
                displayTitle = sectionDisplayTitle ?: raw,
                items = sectionItems.toList(),
            )
            sectionKind = null
            sectionRawTitle = null
            sectionDisplayTitle = null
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
                    val header = SECTION.find(line)!!.groupValues[1].trim()
                    val kind = SectionKind.fromToken(header, localizedLabels)
                    sectionKind = kind
                    sectionRawTitle = header
                    sectionDisplayTitle = when (kind) {
                        SectionKind.Other -> header
                        else -> displayTitles[kind] ?: header
                    }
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