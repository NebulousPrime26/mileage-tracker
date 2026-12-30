package com.nebulousprime26.mileage_tracker.feature.trips.list

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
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
        DateField(R.string.filter_from, from?.let(format::periodDateLabel)) { pickingStart = true }
        DateField(R.string.filter_to, to?.let(format::periodDateLabel)) { pickingStart = false }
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
            onClear = { if (start) onChange(null, to) else onChange(from, null) },
            onDismiss = { pickingStart = null },
        )
    }
}

@Composable
private fun DateField(label: Int, date: String?, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Text(stringResource(R.string.filter_date_value, stringResource(label), date ?: stringResource(R.string.filter_any)))
    }
}
