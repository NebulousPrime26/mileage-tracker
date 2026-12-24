package com.nebulousprime26.mileage_tracker.feature.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.core.ui.AdaptiveRow
import com.nebulousprime26.mileage_tracker.feature.stats.model.MonthlyStats
import com.nebulousprime26.mileage_tracker.feature.stats.model.StatsMetric
import java.util.Locale

internal const val MILLIS_PER_HOUR = 3_600_000.0

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChartHeader(
    title: String,
    leftLabel: String,
    rightLabel: String,
    isRightSelected: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    AdaptiveRow(
        modifier = Modifier.fillMaxWidth(),
        equalWidth = false,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
        )
        FlowRow(
            horizontalArrangement = Arrangement.End,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = leftLabel,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.align(Alignment.CenterVertically),
                color = if (isRightSelected) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.primary
                },
            )
            Switch(
                checked = isRightSelected,
                onCheckedChange = onToggle,
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .padding(horizontal = 8.dp),
            )
            Text(
                text = rightLabel,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.align(Alignment.CenterVertically),
                color = if (isRightSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
internal fun LegendItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .background(color, RoundedCornerShape(3.dp)),
        )
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
internal fun MonthlyLineChart(
    stats: List<MonthlyStats>,
    metric: StatsMetric,
    showAverage: Boolean,
    privateColor: Color,
    businessColor: Color,
    totalColor: Color,
) {
    val textMeasurer = rememberTextMeasurer()
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    val kSuffix = stringResource(R.string.stats_axis_mileage_k)
    val hoursIntFormat = stringResource(R.string.stats_axis_hours_int)
    val hoursDecFormat = stringResource(R.string.stats_axis_hours_dec)

    val privateValues = stats.map { m ->
        when {
            metric == StatsMetric.MILEAGE -> m.privateMileage
            showAverage -> m.privateAverageDurationMillis / MILLIS_PER_HOUR
            else -> m.privateDurationMillis / MILLIS_PER_HOUR
        }
    }
    val businessValues = stats.map { m ->
        when {
            metric == StatsMetric.MILEAGE -> m.businessMileage
            showAverage -> m.businessAverageDurationMillis / MILLIS_PER_HOUR
            else -> m.businessDurationMillis / MILLIS_PER_HOUR
        }
    }
    val totalValues = stats.map { m ->
        when {
            metric == StatsMetric.MILEAGE -> m.totalMileage
            showAverage -> m.totalAverageDurationMillis / MILLIS_PER_HOUR
            else -> m.totalDurationMillis / MILLIS_PER_HOUR
        }
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp),
    ) {
        if (stats.isEmpty()) return@Canvas

        val maxValue = totalValues.maxOrNull()?.coerceAtLeast(1e-6) ?: 1.0
        val gridLines = 4
        val labelStyle = TextStyle(fontSize = 10.sp, color = labelColor)
        val axisLabels = (0..gridLines).map { i ->
            val fraction = i.toFloat() / gridLines
            val axisLabel = if (metric == StatsMetric.MILEAGE) {
                formatMileageAxis(maxValue * fraction, kSuffix)
            } else {
                formatHoursAxis(maxValue * fraction, hoursIntFormat, hoursDecFormat)
            }
            textMeasurer.measure(text = axisLabel, style = labelStyle)
        }
        val firstMonthLabel = textMeasurer.measure(stats.first().label, style = labelStyle)
        val lastMonthLabel = textMeasurer.measure(stats.last().label, style = labelStyle)
        val leftPad = maxOf(
            52.dp.toPx(),
            axisLabels.maxOf { it.size.width } + 6.dp.toPx(),
            firstMonthLabel.size.width / 2f,
        )
        val rightPad = maxOf(12.dp.toPx(), lastMonthLabel.size.width / 2f)
        val topPad = maxOf(12.dp.toPx(), axisLabels.maxOf { it.size.height } / 2f)
        val bottomPad = maxOf(
            40.dp.toPx(),
            maxOf(firstMonthLabel.size.height, lastMonthLabel.size.height) + 8.dp.toPx(),
        )

        val chartWidth = size.width - leftPad - rightPad
        val chartHeight = size.height - topPad - bottomPad

        for (i in 0..gridLines) {
            val fraction = i.toFloat() / gridLines
            val y = topPad + chartHeight * (1 - fraction)
            drawLine(
                color = gridColor,
                start = Offset(leftPad, y),
                end = Offset(leftPad + chartWidth, y),
                strokeWidth = 1.dp.toPx(),
            )
            val layout = axisLabels[i]
            drawText(
                textLayoutResult = layout,
                topLeft = Offset(
                    leftPad - layout.size.width - 6.dp.toPx(),
                    y - layout.size.height / 2f,
                ),
            )
        }

        val n = stats.size
        val stepX = if (n > 1) chartWidth / (n - 1) else 0f

        fun xFor(i: Int): Float = leftPad + stepX * i
        fun yFor(value: Double): Float =
            topPad + chartHeight *
                (1f - (value / maxValue).toFloat().coerceIn(0f, 1f))

        val maxLabels = 6
        val labelStep = maxOf(1, (n + maxLabels - 1) / maxLabels)
        val labelGap = 8.dp.toPx()
        // Reserve space for the final month before accepting earlier labels.
        val lastLabelLeft = (xFor(n - 1) - lastMonthLabel.size.width / 2f)
            .coerceIn(0f, (size.width - lastMonthLabel.size.width).coerceAtLeast(0f))
        var previousLabelRight = Float.NEGATIVE_INFINITY
        stats.forEachIndexed { i, month ->
            if (i % labelStep == 0 || i == n - 1) {
                val layout = textMeasurer.measure(
                    text = month.label,
                    style = labelStyle,
                )
                val labelLeft = (xFor(i) - layout.size.width / 2f)
                    .coerceIn(0f, (size.width - layout.size.width).coerceAtLeast(0f))
                val labelRight = labelLeft + layout.size.width
                if (labelLeft >= previousLabelRight + labelGap &&
                    (i == n - 1 || labelRight + labelGap <= lastLabelLeft)
                ) {
                    drawText(
                        textLayoutResult = layout,
                        topLeft = Offset(labelLeft, topPad + chartHeight + 8.dp.toPx()),
                    )
                    previousLabelRight = labelRight
                }
            }
        }

        fun drawSeries(values: List<Double>, color: Color, strokeWidth: Float) {
            if (values.isEmpty()) return

            if (values.size == 1) {
                drawCircle(
                    color = color,
                    radius = 3.dp.toPx(),
                    center = Offset(xFor(0), yFor(values[0])),
                )
                return
            }

            val path = Path()
            values.forEachIndexed { i, v ->
                val x = xFor(i)
                val y = yFor(v)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color = color, style = Stroke(width = strokeWidth))

            values.forEachIndexed { i, v ->
                drawCircle(
                    color = color,
                    radius = 2.5.dp.toPx(),
                    center = Offset(xFor(i), yFor(v)),
                )
            }
        }

        drawSeries(totalValues, totalColor, 3.dp.toPx())
        drawSeries(privateValues, privateColor, 2.dp.toPx())
        drawSeries(businessValues, businessColor, 2.dp.toPx())
    }
}

private fun formatMileageAxis(value: Double, kSuffix: String): String = when {
    value <= 0.0 -> "0"
    value >= 1000 -> String.format(Locale.ROOT, kSuffix, (value / 1000).toInt())
    value >= 100 -> value.toInt().toString()
    else -> String.format(Locale.ROOT, "%.0f", value)
}

private fun formatHoursAxis(
    value: Double,
    intFormat: String,
    decFormat: String,
): String = when {
    value <= 0.0 -> "0"
    value >= 100 -> String.format(Locale.ROOT, intFormat, value.toInt())
    value >= 10 -> String.format(Locale.ROOT, decFormat, String.format(Locale.ROOT, "%.0f", value))
    else -> String.format(Locale.ROOT, decFormat, String.format(Locale.ROOT, "%.1f", value))
}
