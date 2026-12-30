package com.nebulousprime26.mileage_tracker.feature.trips.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.core.time.endOfDayLocal
import com.nebulousprime26.mileage_tracker.core.time.startOfDayLocal
import com.nebulousprime26.mileage_tracker.core.ui.AdaptiveRow
import com.nebulousprime26.mileage_tracker.core.ui.FilterDateDialog
import java.time.YearMonth
import java.time.ZoneId

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PeriodFilter(
    spec: TripFilterSpec,
    format: TripLogFormat,
    expanded: Boolean,
    onToggle: () -> Unit,
    onChange: (Long?, Long?) -> Unit,
    invalidDates: Boolean,
) {
    val zone = ZoneId.systemDefault()
    val month = remember(zone) { YearMonth.now(zone) }
    val current = remember(month, zone) { month.millisRange(zone) }
    val previous = remember(month, zone) { month.minusMonths(1).millisRange(zone) }
    val from = spec.startDateFrom
    val to = spec.startDateTo
    val preset = when {
        from == null && to == null -> R.string.filter_any_time
        from == current.first && to == current.last -> R.string.filter_this_month
        from == previous.first && to == previous.last -> R.string.filter_last_month
        else -> R.string.filter_custom
    }
    val fromLabel = from?.let(format::dateLabel)
    val toLabel = to?.let(format::dateLabel)
    FilterRow(
        stringResource(R.string.filter_section_dates),
        when {
            invalidDates -> stringResource(R.string.filter_date_order)
            preset == R.string.filter_custom -> rangeSummary(fromLabel, toLabel, R.string.filter_any_time)
            else -> stringResource(preset)
        },
        expanded, onToggle,
    )
    if (!expanded) return

    var custom by rememberSaveable { mutableStateOf(preset == R.string.filter_custom) }
    fun select(range: LongRange?) {
        onChange(range?.first, range?.last)
        onToggle()
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChoice(R.string.filter_any_time, !custom && preset == R.string.filter_any_time) { select(null) }
        FilterChoice(R.string.filter_this_month, !custom && preset == R.string.filter_this_month) { select(current) }
        FilterChoice(R.string.filter_last_month, !custom && preset == R.string.filter_last_month) { select(previous) }
        FilterChoice(R.string.filter_custom, custom) { custom = true }
    }
    if (!custom) return

    var pickingStart by rememberSaveable { mutableStateOf<Boolean?>(null) }
    AdaptiveRow(modifier = Modifier.fillMaxWidth(), minItemWidth = 180.dp) {
        DateField(R.string.filter_from, fromLabel, onClick = { pickingStart = true }, onClear = { onChange(null, to) })
        DateField(R.string.filter_to, toLabel, onClick = { pickingStart = false }, onClear = { onChange(from, null) })
    }
    pickingStart?.let { start ->
        FilterDateDialog(
            initialLocalMillis = (if (start) from ?: to else to ?: from) ?: System.currentTimeMillis(),
            onDateSelected = {
                if (start) onChange(startOfDayLocal(it), to) else onChange(from, endOfDayLocal(it))
            },
            onDismiss = { pickingStart = null },
        )
    }
}

@Composable
private fun DateField(label: Int, date: String?, onClick: () -> Unit, onClear: () -> Unit) {
    val title = stringResource(label)
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = onClick, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.filter_date_value, title, date ?: stringResource(R.string.filter_any)))
        }
        if (date != null) {
            IconButton(onClick = onClear) {
                Icon(Icons.Filled.Close, stringResource(R.string.filter_clear_date, title))
            }
        }
    }
}
