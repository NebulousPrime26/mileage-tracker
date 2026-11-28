package com.nebulousprime26.mileage_tracker.ui.features.changelog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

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
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        releases.forEachIndexed { index, release ->
            val header = if (release.date.isBlank()) {
                release.version
            } else {
                "${release.version} — ${release.date}"
            }
            Text(
                text = header,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
            release.sections.forEach { section ->
                Text(
                    text = section.title,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 8.dp),
                )
                section.items.forEach { item ->
                    Text(
                        text = "•  $item",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = 8.dp, top = 2.dp),
                    )
                }
            }
            if (index != releases.lastIndex) {
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
            }
        }
    }
}