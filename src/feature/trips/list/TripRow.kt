package com.nebulousprime26.mileage_tracker.feature.trips.list

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.core.ui.AdaptiveRow
import com.nebulousprime26.mileage_tracker.data.database.Trip

@Composable
internal fun TripRow(trip: Trip, format: TripLogFormat, compact: Boolean, onEdit: () -> Unit, onDelete: () -> Unit) {
    val route = routeLabel(trip)
    val modifier = Modifier.fillMaxWidth().clickable(onClick = onEdit)
    if (compact) {
        Column(modifier.padding(bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TripRouteHeading(route, trip.licensePlate, modifier = Modifier.weight(1f))
                TripActions(route.text, onDelete)
            }
            TripMetadata(trip, format, includeStartDate = false, includeMetrics = true)
        }
        return
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TripDetails(
            trip, route, format, includeStartDate = false,
            modifier = Modifier.weight(1f).padding(vertical = 12.dp),
        )
        TripActions(route.text, onDelete)
    }
}

@Composable
private fun TripActions(route: String, onDelete: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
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

private const val ROUTE_ARROW = "routeArrow"
private val routeInlineContent = mapOf(
    ROUTE_ARROW to InlineTextContent(Placeholder(1.em, 1.em, PlaceholderVerticalAlign.TextCenter)) {
        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.fillMaxSize())
    },
)

@Composable
private fun routeLabel(trip: Trip): AnnotatedString {
    if (trip.startPostalCode.isBlank() && trip.endPostalCode.isBlank()) {
        return AnnotatedString(stringResource(R.string.trips_no_route))
    }
    val to = stringResource(R.string.trips_route_to)
    return buildAnnotatedString {
        append(trip.startPostalCode.ifBlank { "—" })
        append(' ')
        appendInlineContent(ROUTE_ARROW, alternateText = to)
        append(' ')
        append(trip.endPostalCode.ifBlank { "—" })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TripRouteHeading(route: AnnotatedString, plate: String, modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            route,
            modifier = Modifier.alignByBaseline(),
            inlineContent = routeInlineContent,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        if (plate.isNotBlank()) {
            Text(
                plate,
                modifier = Modifier.alignByBaseline()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.extraSmall)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelLarge,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun TripDetails(
    trip: Trip,
    route: AnnotatedString,
    format: TripLogFormat,
    includeStartDate: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AdaptiveRow(modifier = Modifier.fillMaxWidth(), equalWidth = false) {
            TripRouteHeading(route, trip.licensePlate)
            TripMetrics(trip, format)
        }
        TripMetadata(trip, format, includeStartDate, includeMetrics = false)
    }
}

@Composable
private fun TripMetrics(trip: Trip, format: TripLogFormat) {
    if (!trip.isDraft || (trip.startMileage > 0 && trip.endMileage >= trip.startMileage)) {
        Text(
            stringResource(R.string.trips_km_suffix, format.distanceLabel(trip.distance)),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
    if (trip.isDraft) {
        TripBadge(
            stringResource(R.string.trips_draft_badge),
            container = MaterialTheme.colorScheme.tertiaryContainer,
            content = MaterialTheme.colorScheme.onTertiaryContainer,
        )
    }
}

@Composable
private fun TripBadge(text: String, container: Color, content: Color) {
    Text(
        text,
        modifier = Modifier.wrapContentWidth(Alignment.Start)
            .background(container, CircleShape)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        style = MaterialTheme.typography.labelMedium,
        color = content,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TripMetadata(trip: Trip, format: TripLogFormat, includeStartDate: Boolean, includeMetrics: Boolean) {
    val time = remember(trip.startDate, trip.endDate, trip.isDraft, format, includeStartDate) {
        format.timeRange(trip, includeStartDate)
    }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (includeMetrics) TripMetrics(trip, format)
        Text(
            time,
            modifier = Modifier.align(Alignment.CenterVertically),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TripBadge(
            stringResource(if (trip.isPrivate) R.string.filter_category_private else R.string.filter_category_business),
            container = MaterialTheme.colorScheme.secondaryContainer,
            content = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}

@Composable
internal fun DeleteConfirmDialog(trip: Trip, format: TripLogFormat, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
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
