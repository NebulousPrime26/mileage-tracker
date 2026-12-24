package com.nebulousprime26.mileage_tracker.feature.stats

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.core.time.endOfDayLocal
import com.nebulousprime26.mileage_tracker.core.time.startOfDayLocal
import com.nebulousprime26.mileage_tracker.core.time.toUtcDateMillis
import com.nebulousprime26.mileage_tracker.core.ui.AdaptiveRow
import com.nebulousprime26.mileage_tracker.feature.stats.model.StatsMetric

private val PrivateLight = Color(0xFF1976D2)
private val PrivateDark = Color(0xFF64B5F6)
private val BusinessLight = Color(0xFFF57C00)
private val BusinessDark = Color(0xFFFFB74D)
private val TotalLight = Color(0xFF424242)
private val TotalDark = Color(0xFFE0E0E0)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StatsScreen(
    viewModel: StatsViewModel,
    onBack: () -> Unit,
) {
    val yearlyStats by viewModel.yearlyStats.collectAsStateWithLifecycle()
    val monthlyStats by viewModel.monthlyStats.collectAsStateWithLifecycle()
    val filterStart by viewModel.filterStart.collectAsStateWithLifecycle()
    val filterEnd by viewModel.filterEnd.collectAsStateWithLifecycle()

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    var metric by remember { mutableStateOf(StatsMetric.MILEAGE) }

    var cumulativeMileage by remember { mutableStateOf(false) }
    var averageDuration by remember { mutableStateOf(false) }

    val isDark = isSystemInDarkTheme()
    val privateColor = if (isDark) PrivateDark else PrivateLight
    val businessColor = if (isDark) BusinessDark else BusinessLight
    val totalColor = if (isDark) TotalDark else TotalLight

    val chartData = remember(monthlyStats, cumulativeMileage, metric) {
        if (metric == StatsMetric.MILEAGE && cumulativeMileage) {
            StatsCalculator.cumulativeMileage(monthlyStats)
        } else {
            monthlyStats
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.stats_title)) },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text(stringResource(R.string.common_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = metric == StatsMetric.MILEAGE,
                    onClick = { metric = StatsMetric.MILEAGE },
                    label = { Text(stringResource(R.string.stats_metric_mileage)) },
                )
                FilterChip(
                    selected = metric == StatsMetric.DURATION,
                    onClick = { metric = StatsMetric.DURATION },
                    label = { Text(stringResource(R.string.stats_metric_duration)) },
                )
            }

            Text(
                text = stringResource(R.string.stats_filter_by_date),
                style = MaterialTheme.typography.titleMedium,
            )

            AdaptiveRow(
                modifier = Modifier.fillMaxWidth(),
                minItemWidth = 180.dp,
            ) {
                FilterDateField(
                    label = stringResource(R.string.filter_from),
                    millis = filterStart,
                    onClick = { showStartPicker = true },
                )
                FilterDateField(
                    label = stringResource(R.string.filter_to),
                    millis = filterEnd,
                    onClick = { showEndPicker = true },
                )
            }

            if (filterStart != null || filterEnd != null) {
                TextButton(onClick = { viewModel.clearFilters() }) {
                    Text(stringResource(R.string.stats_clear_filters))
                }
            }

            if (monthlyStats.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.stats_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                return@Column
            }

            val isAverageMode = metric == StatsMetric.DURATION && averageDuration

            ChartHeader(
                title = stringResource(
                    if (metric == StatsMetric.MILEAGE) R.string.stats_metric_mileage
                    else R.string.stats_metric_duration
                ),
                leftLabel = stringResource(
                    if (metric == StatsMetric.MILEAGE) R.string.stats_toggle_incremental
                    else R.string.stats_toggle_sum
                ),
                rightLabel = stringResource(
                    if (metric == StatsMetric.MILEAGE) R.string.stats_toggle_cumulative
                    else R.string.stats_toggle_average
                ),
                isRightSelected = if (metric == StatsMetric.MILEAGE) {
                    cumulativeMileage
                } else {
                    averageDuration
                },
                onToggle = {
                    if (metric == StatsMetric.MILEAGE) cumulativeMileage = it
                    else averageDuration = it
                },
            )

            MonthlyLineChart(
                stats = chartData,
                metric = metric,
                showAverage = isAverageMode,
                privateColor = privateColor,
                businessColor = businessColor,
                totalColor = totalColor,
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LegendItem(
                    stringResource(R.string.stats_legend_private),
                    privateColor,
                )
                LegendItem(
                    stringResource(R.string.stats_legend_business),
                    businessColor,
                )
                LegendItem(
                    stringResource(R.string.stats_legend_total),
                    totalColor,
                )
            }

            HorizontalDivider()

            Text(
                text = stringResource(R.string.stats_breakdown),
                style = MaterialTheme.typography.titleMedium,
            )

            StatsTable(
                stats = yearlyStats,
                metric = metric,
                showAverage = isAverageMode,
            )
        }
    }

    if (showStartPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = filterStart?.let { toUtcDateMillis(it) }
                ?: System.currentTimeMillis(),
        )
        DatePickerDialog(
            onDismissRequest = { showStartPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let {
                            viewModel.setFilterStart(startOfDayLocal(it))
                        }
                        showStartPicker = false
                    },
                ) { Text(stringResource(R.string.common_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showStartPicker = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showEndPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = filterEnd?.let { toUtcDateMillis(it) }
                ?: System.currentTimeMillis(),
        )
        DatePickerDialog(
            onDismissRequest = { showEndPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let {
                            viewModel.setFilterEnd(endOfDayLocal(it))
                        }
                        showEndPicker = false
                    },
                ) { Text(stringResource(R.string.common_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showEndPicker = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun FilterDateField(
    label: String,
    millis: Long?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val formatter = remember { SimpleDateFormat("d MMM yyyy", Locale.getDefault()) }
    val text = millis?.let { formatter.format(Date(it)) } ?: ""

    Box(modifier = modifier) {
        OutlinedTextField(
            value = text,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = { Text(stringResource(R.string.filter_any)) },
            singleLine = false,
            modifier = Modifier.fillMaxWidth(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(onClick = onClick),
        )
    }
}
