package com.nebulousprime26.mileage_tracker.ui.features.landing.changelog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Width the section title is pushed in by the icon + spacer. Bullets align here. */
private val SectionIndent = 22.dp

/**
 * Renders a list of releases in the CHANGELOG.md visual style.
 * Reused by both the popup and the full-changelog dialog.
 */
@Composable
fun ChangelogContent(
    releases: List<ChangelogRelease>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
    ) {
        releases.forEachIndexed { index, release ->
            ChangelogReleaseBlock(release)
            if (index != releases.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
        }
    }
}

@Composable
private fun ChangelogReleaseBlock(release: ChangelogRelease) {
    Column(modifier = Modifier.fillMaxWidth()) {

        // ── Version pill + date ─────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Text(
                    text = release.version,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
            if (release.date.isNotBlank()) {
                Text(
                    text = release.date,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // ── Sections ────────────────────────────────────────────────
        release.sections.forEach { section ->
            ChangelogSectionBlock(section)
        }
    }
}

@Composable
private fun ChangelogSectionBlock(section: ChangelogSection) {
    // Known kinds → localized title from string resources.
    // Unknown kinds → raw markdown header shown verbatim.
    val title = when (section.kind) {
        SectionKind.Other -> section.rawTitle.ifBlank { "Changes" }
        else -> stringResource(section.kind.titleRes())
    }

    Column(modifier = Modifier.padding(top = 14.dp)) {

        // Section header: icon + title.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = section.kind.icon(),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
            )
        }

        // Bullets indented under the title text, so the hierarchy reads
        // title → items instead of two parallel columns.
        Column(
            modifier = Modifier.padding(start = SectionIndent),
        ) {
            section.items.forEach { item ->
                ChangelogBullet(item)
            }
        }
    }
}

@Composable
private fun ChangelogBullet(text: String) {
    val primary = MaterialTheme.colorScheme.primary

    // Highlight issue refs like (#27) inline.
    val annotated = buildAnnotatedString {
        val regex = Regex("""\(#\d+\)""")
        var last = 0
        regex.findAll(text).forEach { match ->
            append(text.substring(last, match.range.first))
            pushStyle(
                SpanStyle(
                    color = primary,
                    fontFamily = FontFamily.Monospace,
                )
            )
            append(match.value)
            pop()
            last = match.range.last + 1
        }
        append(text.substring(last))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
    ) {
        Text(
            text = "•",
            style = MaterialTheme.typography.bodyMedium,
            color = primary,
            modifier = Modifier.padding(end = 8.dp),
        )
        Text(
            text = annotated,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun SectionKind.icon(): ImageVector = when (this) {
    SectionKind.Added      -> Icons.Default.Add
    SectionKind.Fixed      -> Icons.Default.Check
    SectionKind.Changed    -> Icons.Default.Edit
    SectionKind.Removed    -> Icons.Default.Delete
    SectionKind.Deprecated -> Icons.Default.Warning
    SectionKind.Security   -> Icons.Default.Lock
    SectionKind.Other      -> Icons.Default.Star
}