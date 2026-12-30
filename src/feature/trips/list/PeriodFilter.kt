package com.nebulousprime26.mileage_tracker.feature.trips.list

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.core.time.endOfDayLocal
import com.nebulousprime26.mileage_tracker.core.time.startOfDayLocal
import com.nebulousprime26.mileage_tracker.core.ui.AdaptiveRow
import com.nebulousprime26.mileage_tracker.core.ui.FilterDateDialog

@Composable
internal fun PeriodFilter(
    from: Long?,
    to: Long?,
    format: TripLogFormat,
    onChange: (Long?, Long?) -> Unit,
    invalidDates: Boolean,
) {
    var pickingStart by rememberSaveable { mutableStateOf<Boolean?>(null) }
    AdaptiveRow(modifier = Modifier.fillMaxWidth(), minItemWidth = 128.dp) {
        DateField(R.string.filter_from, from?.let(format::dateLabel), onClick = { pickingStart = true }, onClear = { onChange(null, to) })
        DateField(R.string.filter_to, to?.let(format::dateLabel), onClick = { pickingStart = false }, onClear = { onChange(from, null) })
    }
    if (invalidDates) {
        Text(stringResource(R.string.filter_date_order), color = MaterialTheme.colorScheme.error)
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
        OutlinedButton(
            onClick = onClick,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        ) {
            val description = stringResource(R.string.filter_date_value, title, date ?: stringResource(R.string.filter_any))
            Text(date ?: description, modifier = Modifier.clearAndSetSemantics { contentDescription = description })
        }
        if (date != null) {
            IconButton(onClick = onClear) {
                Icon(Icons.Filled.Close, stringResource(R.string.filter_clear_date, title))
            }
        }
    }
}
