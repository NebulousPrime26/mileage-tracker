package com.nebulousprime26.mileage_tracker.feature.stats

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.feature.stats.model.StatsMetric
import com.nebulousprime26.mileage_tracker.feature.stats.model.YearlyStats
import java.util.Locale
import kotlin.math.ceil

@Composable
internal fun StatsTable(
    stats: List<YearlyStats>,
    metric: StatsMetric,
    showAverage: Boolean,
) {
    val formatter = remember { java.text.DecimalFormat("#,##0.0") }
    val hoursFormat = stringResource(R.string.stats_duration_hours)
    val dash = "—"

    val privateText: (YearlyStats) -> String = when {
        metric == StatsMetric.MILEAGE -> { y -> formatter.format(y.privateMileage) }
        showAverage -> { y ->
            String.format(
                Locale.ROOT,
                hoursFormat,
                String.format(Locale.ROOT, "%.1f", y.privateAverageDurationMillis / MILLIS_PER_HOUR),
            )
        }
        else -> { y ->
            String.format(
                Locale.ROOT,
                hoursFormat,
                String.format(Locale.ROOT, "%.1f", y.privateDurationMillis / MILLIS_PER_HOUR),
            )
        }
    }
    val businessText: (YearlyStats) -> String = when {
        metric == StatsMetric.MILEAGE -> { y -> formatter.format(y.businessMileage) }
        showAverage -> { y ->
            String.format(
                Locale.ROOT,
                hoursFormat,
                String.format(Locale.ROOT, "%.1f", y.businessAverageDurationMillis / MILLIS_PER_HOUR),
            )
        }
        else -> { y ->
            String.format(
                Locale.ROOT,
                hoursFormat,
                String.format(Locale.ROOT, "%.1f", y.businessDurationMillis / MILLIS_PER_HOUR),
            )
        }
    }
    val totalText: (YearlyStats) -> String = when {
        metric == StatsMetric.MILEAGE -> { y -> formatter.format(y.totalMileage) }
        showAverage -> { y ->
            String.format(
                Locale.ROOT,
                hoursFormat,
                String.format(Locale.ROOT, "%.1f", y.totalAverageDurationMillis / MILLIS_PER_HOUR),
            )
        }
        else -> { y ->
            String.format(
                Locale.ROOT,
                hoursFormat,
                String.format(Locale.ROOT, "%.1f", y.totalDurationMillis / MILLIS_PER_HOUR),
            )
        }
    }

    val totalPrivateMileage = stats.sumOf { it.privateMileage }
    val totalBusinessMileage = stats.sumOf { it.businessMileage }
    val totalAllMileage = stats.sumOf { it.totalMileage }

    val totalPrivateDuration = stats.sumOf { it.privateDurationMillis }
    val totalBusinessDuration = stats.sumOf { it.businessDurationMillis }
    val totalAllDuration = stats.sumOf { it.totalDurationMillis }

    val totalPrivateTrips = stats.sumOf { it.privateTripCount }
    val totalBusinessTrips = stats.sumOf { it.businessTripCount }
    val totalAllTrips = totalPrivateTrips + totalBusinessTrips

    fun hours(value: Long): String = String.format(
        Locale.ROOT,
        hoursFormat,
        String.format(Locale.ROOT, "%.1f", value / MILLIS_PER_HOUR),
    )

    val footerPrivate: String = when {
        metric == StatsMetric.MILEAGE -> formatter.format(totalPrivateMileage)
        showAverage -> if (totalPrivateTrips > 0)
            hours(totalPrivateDuration / totalPrivateTrips) else dash
        else -> hours(totalPrivateDuration)
    }
    val footerBusiness: String = when {
        metric == StatsMetric.MILEAGE -> formatter.format(totalBusinessMileage)
        showAverage -> if (totalBusinessTrips > 0)
            hours(totalBusinessDuration / totalBusinessTrips) else dash
        else -> hours(totalBusinessDuration)
    }
    val footerTotal: String = when {
        metric == StatsMetric.MILEAGE -> formatter.format(totalAllMileage)
        showAverage -> if (totalAllTrips > 0)
            hours(totalAllDuration / totalAllTrips) else dash
        else -> hours(totalAllDuration)
    }

    val headers = listOf(
        stringResource(R.string.stats_table_year),
        stringResource(R.string.stats_legend_private),
        stringResource(R.string.stats_legend_business),
        stringResource(R.string.stats_legend_total),
    )
    val rows = stats.map { year ->
        listOf("${year.year}", privateText(year), businessText(year), totalText(year))
    }
    val footer = listOf(
        stringResource(R.string.stats_table_all), footerPrivate, footerBusiness, footerTotal,
    )
    val weights = listOf(1f, 1.4f, 1.4f, 1.4f)
    val headerStyle = MaterialTheme.typography.labelLarge
    val bodyStyle = MaterialTheme.typography.bodyMedium
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val cellPadding = with(density) { 16.dp.toPx() }
    val minimumWidthPx = headers.indices.maxOf { column ->
        val headerWidth = textMeasurer.measure(
            headers[column], style = headerStyle, softWrap = false,
        ).size.width
        val footerWidth = textMeasurer.measure(
            footer[column], style = headerStyle, softWrap = false,
        ).size.width
        val bodyWidth = rows.maxOfOrNull {
            textMeasurer.measure(it[column], style = bodyStyle, softWrap = false).size.width
        } ?: 0
        (maxOf(headerWidth, footerWidth, bodyWidth) + cellPadding + 1) *
            weights.sum() / weights[column]
    }
    val minimumWidth = with(density) { ceil(minimumWidthPx).toInt().toDp() }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .width(maxOf(maxWidth, minimumWidth)),
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                headers.forEachIndexed { index, text ->
                    TableCell(
                        text, weight = weights[index], header = true,
                        align = if (index == 0) TextAlign.Start else TextAlign.End,
                    )
                }
            }
            HorizontalDivider()

            rows.forEach { row ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                    row.forEachIndexed { index, text ->
                        TableCell(
                            text, weight = weights[index],
                            align = if (index == 0) TextAlign.Start else TextAlign.End,
                        )
                    }
                }
                HorizontalDivider()
            }

            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                footer.forEachIndexed { index, text ->
                    TableCell(
                        text, weight = weights[index], header = true,
                        align = if (index == 0) TextAlign.Start else TextAlign.End,
                    )
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.TableCell(
    text: String,
    weight: Float,
    header: Boolean = false,
    align: TextAlign = TextAlign.Start,
) {
    Text(
        text = text,
        modifier = Modifier.weight(weight).padding(horizontal = 8.dp),
        textAlign = align,
        style = if (header) MaterialTheme.typography.labelLarge
        else MaterialTheme.typography.bodyMedium,
    )
}
