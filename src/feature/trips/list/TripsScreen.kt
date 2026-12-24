package com.nebulousprime26.mileage_tracker.feature.trips.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FabPosition
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.core.ui.AdaptiveRow
import com.nebulousprime26.mileage_tracker.data.database.Trip
import com.nebulousprime26.mileage_tracker.feature.trips.TripsViewModel
import kotlinx.coroutines.delay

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

    var filterSpec by remember { mutableStateOf(TripFilterSpec()) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var selectedTrip by remember { mutableStateOf<Trip?>(null) }
    var tripPendingDelete by remember { mutableStateOf<Trip?>(null) }
    var fabHeight by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val fabClearance = with(density) { fabHeight.toDp() }.coerceAtLeast(56.dp) + 32.dp

    val filteredTrips = remember(trips, filterSpec) {
        trips.applyFilter(filterSpec)
    }

    LaunchedEffect(selectedTrip) {
        val trip = selectedTrip ?: return@LaunchedEffect
        delay(SWEEP_DURATION_MS.toLong())
        onEditTrip(trip)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.trips_title)) },
                    navigationIcon = {
                        TextButton(onClick = onBack) {
                            Text(stringResource(R.string.common_back))
                        }
                    },
                    actions = {
                        TextButton(onClick = onStats) {
                            Text(stringResource(R.string.trips_stats))
                        }
                    },
                )
            },
            floatingActionButtonPosition =
                if (fabOnRight) FabPosition.End else FabPosition.Start,
            floatingActionButton = {
                BoxWithConstraints {
                    AdaptiveRow(
                        modifier = Modifier
                            .widthIn(max = (maxWidth - 32.dp).coerceAtLeast(0.dp))
                            .onSizeChanged { fabHeight = it.height },
                        spacing = 12.dp,
                    ) {
                        if (fabOnRight) {
                            TripFilterFab(
                                isActive = filterSpec.isActive,
                                activeCount = filterSpec.activeCount,
                                onClick = { showFilterSheet = true },
                            )
                            ExtendedFloatingActionButton(onClick = onAddTrip) {
                                Text(stringResource(R.string.trips_add))
                            }
                        } else {
                            ExtendedFloatingActionButton(onClick = onAddTrip) {
                                Text(stringResource(R.string.trips_add))
                            }
                            TripFilterFab(
                                isActive = filterSpec.isActive,
                                activeCount = filterSpec.activeCount,
                                onClick = { showFilterSheet = true },
                            )
                        }
                    }
                }
            },
        ) { padding ->
            if (filteredTrips.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(bottom = fabClearance)
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = when {
                            trips.isEmpty() -> stringResource(R.string.trips_empty)
                            filterSpec.isActive -> stringResource(R.string.trips_filter_empty)
                            else -> stringResource(R.string.trips_none)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        bottom = fabClearance,
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filteredTrips, key = { it.id }) { trip ->
                        TripRow(
                            trip = trip,
                            isSelected = selectedTrip?.id == trip.id,
                            onClick = {
                                if (selectedTrip == null) selectedTrip = trip
                            },
                            onDelete = { tripPendingDelete = trip },
                        )
                    }
                }
            }
        }

        TripFilterSheet(
            visible = showFilterSheet,
            initial = filterSpec,
            onApply = {
                filterSpec = it
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false },
        )
    }

    tripPendingDelete?.let { trip ->
        DeleteConfirmDialog(
            trip = trip,
            onConfirm = {
                viewModel.deleteTrip(trip.id)
                tripPendingDelete = null
            },
            onDismiss = { tripPendingDelete = null },
        )
    }
}
