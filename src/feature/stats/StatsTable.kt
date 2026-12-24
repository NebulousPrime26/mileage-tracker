package com.nebulousprime26.mileage_tracker.feature.stats

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.feature.stats.model.StatsMetric
import com.nebulousprime26.mileage_tracker.feature.stats.model.YearlyStats
import java.util.Locale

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

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            TableCell(stringResource(R.string.stats_table_year), weight = 1f, header = true, align = TextAlign.Start)
            TableCell(stringResource(R.string.stats_legend_private), weight = 1.4f, header = true, align = TextAlign.End)
            TableCell(stringResource(R.string.stats_legend_business), weight = 1.4f, header = true, align = TextAlign.End)
            TableCell(stringResource(R.string.stats_legend_total), weight = 1.4f, header = true, align = TextAlign.End)
        }
        HorizontalDivider()

        stats.forEach { year ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                TableCell("${year.year}", weight = 1f, align = TextAlign.Start)
                TableCell(privateText(year), weight = 1.4f, align = TextAlign.End)
                TableCell(businessText(year), weight = 1.4f, align = TextAlign.End)
                TableCell(totalText(year), weight = 1.4f, align = TextAlign.End)
            }
            HorizontalDivider()
        }

        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
            TableCell(stringResource(R.string.stats_table_all), weight = 1f, header = true, align = TextAlign.Start)
            TableCell(footerPrivate, weight = 1.4f, header = true, align = TextAlign.End)
            TableCell(footerBusiness, weight = 1.4f, header = true, align = TextAlign.End)
            TableCell(footerTotal, weight = 1.4f, header = true, align = TextAlign.End)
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
        modifier = Modifier.weight(weight),
        textAlign = align,
        style = if (header) MaterialTheme.typography.labelLarge
        else MaterialTheme.typography.bodyMedium,
    )
}
