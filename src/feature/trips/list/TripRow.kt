package com.nebulousprime26.mileage_tracker.feature.trips.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.core.ui.AdaptiveRow
import com.nebulousprime26.mileage_tracker.data.database.Trip

@Composable
internal fun TripRow(trip: Trip, format: TripLogFormat, onEdit: () -> Unit, onDelete: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    val route = routeLabel(trip)
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onEdit),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TripDetails(
            trip, route, format, includeStartDate = false,
            modifier = Modifier.weight(1f).padding(vertical = 12.dp),
        )
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.trips_actions, route))
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.trips_delete)) },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    },
                )
            }
        }
    }
}

@Composable
private fun routeLabel(trip: Trip): String =
    if (trip.startPostalCode.isBlank() && trip.endPostalCode.isBlank()) {
        stringResource(R.string.trips_no_route)
    } else {
        stringResource(R.string.trips_route, trip.startPostalCode.ifBlank { "—" }, trip.endPostalCode.ifBlank { "—" })
    }

@Composable
private fun TripDetails(
    trip: Trip,
    route: String,
    format: TripLogFormat,
    includeStartDate: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AdaptiveRow(modifier = Modifier.fillMaxWidth(), equalWidth = false) {
            Text(route, style = MaterialTheme.typography.titleMedium)
            if (!trip.isDraft || (trip.startMileage > 0 && trip.endMileage >= trip.startMileage)) {
                Text(
                    stringResource(R.string.trips_km_suffix, format.distanceLabel(trip.distance)),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (trip.isDraft) {
                Text(
                    stringResource(R.string.trips_draft_badge),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
        val category = stringResource(if (trip.isPrivate) R.string.filter_category_private else R.string.filter_category_business)
        val time = remember(trip.startDate, trip.endDate, trip.isDraft, format, includeStartDate) {
            format.timeRange(trip, includeStartDate)
        }
        Text(
            listOf(time, trip.licensePlate, category).filter { it.isNotBlank() }.joinToString(" · "),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun DeleteConfirmDialog(trip: Trip, format: TripLogFormat, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TripDetails(trip, routeLabel(trip), format, includeStartDate = true)
                Text(stringResource(R.string.delete_warning), style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.trips_delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        },
    )
}
