package com.nebulousprime26.mileage_tracker.feature.trips.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.data.database.Trip
import com.nebulousprime26.mileage_tracker.feature.trips.TripsViewModel
import java.time.ZoneId
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TripsScreen(
    viewModel: TripsViewModel,
    onAddTrip: () -> Unit,
    onEditTrip: (Trip) -> Unit,
    onStats: () -> Unit,
    onBack: () -> Unit,
    fabOnRight: Boolean,
) {
    val trips by viewModel.trips.collectAsStateWithLifecycle()
    var filterSpec by rememberSaveable { mutableStateOf(TripFilterSpec()) }
    val listState = rememberLazyListState()
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    var tripPendingDelete by remember { mutableStateOf<Trip?>(null) }

    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()
    val zone = ZoneId.systemDefault()
    val format = remember(locale, zone) { TripLogFormat(locale, zone) }
    val filteredTrips = remember(trips, filterSpec) { trips.applyFilter(filterSpec) }
    val days = remember(filteredTrips, format) { filteredTrips.groupBy { format.day(it.startDate) } }

    fun applyFilter(spec: TripFilterSpec) {
        if (spec != filterSpec) {
            filterSpec = spec
            listState.requestScrollToItem(0)
        }
        showFilterSheet = false
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compact = maxWidth <= 360.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
        Scaffold(
            topBar = {
                TripsHeader(
                    total = trips.size,
                    matching = if (filterSpec.isActive) filteredTrips.size else null,
                    compact = compact,
                    onBack = onBack,
                    onStats = onStats,
                )
            },
            bottomBar = {
                FlowRow(
                    modifier = Modifier.fillMaxWidth()
                        .windowInsetsPadding(BottomAppBarDefaults.windowInsets)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, if (fabOnRight) Alignment.End else Alignment.Start),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val addButton: @Composable () -> Unit = {
                        ExtendedFloatingActionButton(
                            onClick = onAddTrip,
                            modifier = Modifier.align(Alignment.CenterVertically),
                            icon = { Icon(Icons.Default.Add, contentDescription = null) },
                            text = { Text(stringResource(R.string.trips_add)) },
                        )
                    }
                    if (!fabOnRight) addButton()
                    FilledTonalButton(
                        onClick = { showFilterSheet = true },
                        modifier = Modifier.align(Alignment.CenterVertically),
                    ) {
                        Text(
                            if (filterSpec.isActive) stringResource(R.string.trips_filter_with_count, filterSpec.activeCount)
                            else stringResource(R.string.trips_filter),
                        )
                    }
                    if (fabOnRight) addButton()
                }
            },
        ) { padding ->
            LazyColumn(
                state = listState,
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                if (filterSpec.isActive) {
                    item(key = "filters") {
                        Text(
                            filterSummary(filterSpec, format),
                            modifier = Modifier.padding(vertical = 8.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (filteredTrips.isEmpty()) {
                    item(key = "empty") {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(stringResource(if (filterSpec.isActive) R.string.trips_filter_empty else R.string.trips_empty))
                            if (filterSpec.isActive) {
                                TextButton(onClick = { applyFilter(TripFilterSpec()) }) {
                                    Text(stringResource(R.string.trips_clear_filters))
                                }
                            }
                        }
                    }
                }
                days.forEach { (day, dayTrips) ->
                    item(key = "day:$day", contentType = "day") {
                        Text(
                            format.dayHeading(day, compact),
                            modifier = Modifier.fillMaxWidth()
                                .padding(top = 20.dp, bottom = 4.dp)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.shapes.small)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .semantics { heading() },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    itemsIndexed(dayTrips, key = { _, trip -> trip.id }, contentType = { _, _ -> "trip" }) { index, trip ->
                        TripRow(trip, format, compact, onEdit = { onEditTrip(trip) }, onDelete = { tripPendingDelete = trip })
                        if (index < dayTrips.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }

        if (showFilterSheet) {
            TripFilterSheet(
                initial = filterSpec,
                trips = trips,
                format = format,
                onApply = ::applyFilter,
                onDismiss = { showFilterSheet = false },
            )
        }
    }
    tripPendingDelete?.let { trip ->
        DeleteConfirmDialog(trip, format, onConfirm = {
            viewModel.deleteTrip(trip.id)
            tripPendingDelete = null
        }, onDismiss = { tripPendingDelete = null })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TripsHeader(total: Int, matching: Int?, compact: Boolean, onBack: () -> Unit, onStats: () -> Unit) {
    val totalDescription = pluralStringResource(R.plurals.trips_count, total, total)
    val countDescription = if (matching == null) {
        totalDescription
    } else {
        stringResource(R.string.trips_count_shown, matching, totalDescription)
    }

    Row(
        modifier = Modifier.fillMaxWidth().windowInsetsPadding(TopAppBarDefaults.windowInsets)
            .heightIn(min = 64.dp).padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (compact) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.common_back))
                }
            } else {
                TextButton(onClick = onBack) { Text(stringResource(R.string.common_back)) }
            }
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                stringResource(R.string.trips_title),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Text(
                if (matching == null) total.toString() else "$matching/$total",
                modifier = Modifier.clearAndSetSemantics { contentDescription = countDescription },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            TextButton(onClick = onStats) {
                Text(stringResource(R.string.trips_stats), textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun filterSummary(spec: TripFilterSpec, format: TripLogFormat): String = buildList {
    spec.privateOnly?.let { add(stringResource(if (it) R.string.filter_category_private else R.string.filter_category_business)) }
    spec.startDateFrom?.let { add("${stringResource(R.string.filter_from)}: ${format.dateLabel(it)}") }
    spec.startDateTo?.let { add("${stringResource(R.string.filter_to)}: ${format.dateLabel(it)}") }
    if (spec.startPostalContains.isNotBlank()) add("${stringResource(R.string.filter_start_postal)}: ${spec.startPostalContains}")
    if (spec.endPostalContains.isNotBlank()) add("${stringResource(R.string.filter_end_postal)}: ${spec.endPostalContains}")
    if (spec.licensePlateContains.isNotBlank()) add("${stringResource(R.string.filter_plate)}: ${spec.licensePlateContains}")
    spec.minDistanceKm?.let { add("${stringResource(R.string.filter_min_km)}: ${format.filterBound(it)}") }
    spec.maxDistanceKm?.let { add("${stringResource(R.string.filter_max_km)}: ${format.filterBound(it)}") }
    if (spec.hideDrafts) add(stringResource(R.string.filter_hide_drafts))
}.joinToString(" · ")
