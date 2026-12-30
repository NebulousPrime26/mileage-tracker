package com.nebulousprime26.mileage_tracker.feature.trips.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.core.ui.AdaptiveRow
import com.nebulousprime26.mileage_tracker.data.database.Trip
import com.nebulousprime26.mileage_tracker.feature.trips.TripsViewModel
import java.time.ZoneId
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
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
    var fabHeight by remember { mutableIntStateOf(0) }
    val fabClearance = with(LocalDensity.current) { fabHeight.toDp() }.coerceAtLeast(56.dp) + 32.dp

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
                Column {
                    TopAppBar(
                        title = { Text(stringResource(R.string.trips_title)) },
                        navigationIcon = {
                            if (compact) {
                                IconButton(onClick = onBack) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.common_back))
                                }
                            } else {
                                TextButton(onClick = onBack) { Text(stringResource(R.string.common_back)) }
                            }
                        },
                        actions = {
                            TextButton(onClick = onStats) { Text(stringResource(R.string.trips_stats)) }
                        },
                    )
                    Text(
                        pluralStringResource(R.plurals.trips_count, filteredTrips.size, filteredTrips.size),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            floatingActionButtonPosition = FabPosition.Center,
            floatingActionButton = {
                val addButton: @Composable () -> Unit = {
                    ExtendedFloatingActionButton(
                        onClick = onAddTrip,
                        modifier = Modifier.wrapContentWidth(if (fabOnRight) Alignment.End else Alignment.Start),
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        text = { Text(stringResource(R.string.trips_add)) },
                    )
                }
                val filterButton: @Composable () -> Unit = {
                    FilledTonalButton(
                        onClick = { showFilterSheet = true },
                        modifier = Modifier.wrapContentWidth(if (fabOnRight) Alignment.Start else Alignment.End),
                    ) {
                        Text(
                            if (filterSpec.isActive) stringResource(R.string.trips_filter_with_count, filterSpec.activeCount)
                            else stringResource(R.string.trips_filter),
                        )
                    }
                }
                AdaptiveRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).onSizeChanged { fabHeight = it.height },
                    equalWidth = false,
                ) {
                    if (fabOnRight) {
                        filterButton()
                        addButton()
                    } else {
                        addButton()
                        filterButton()
                    }
                }
            },
        ) { padding ->
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = fabClearance),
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
