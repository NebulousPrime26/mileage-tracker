package com.nebulousprime26.mileage_tracker.feature.trips.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.core.ui.AdaptiveRow
import com.nebulousprime26.mileage_tracker.core.ui.SettingToggle
import com.nebulousprime26.mileage_tracker.data.database.Trip

private enum class FilterSection { Route, Distance }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun TripFilterSheet(
    initial: TripFilterSpec,
    trips: List<Trip>,
    format: TripLogFormat,
    onApply: (TripFilterSpec) -> Unit,
    onDismiss: () -> Unit,
) {
    var edits by rememberSaveable { mutableStateOf(initial) }
    var minText by rememberSaveable { mutableStateOf(format.distanceInput(initial.minDistanceKm)) }
    var maxText by rememberSaveable { mutableStateOf(format.distanceInput(initial.maxDistanceKm)) }
    var expanded by rememberSaveable { mutableStateOf<FilterSection?>(null) }
    fun toggle(section: FilterSection) {
        expanded = if (expanded == section) null else section
    }

    val min = remember(minText, format) { format.parseDistanceInput(minText) }
    val max = remember(maxText, format) { format.parseDistanceInput(maxText) }
    val invalidMin = minText.isNotBlank() && min == null
    val invalidMax = maxText.isNotBlank() && max == null
    val reversedDistance = min != null && max != null && min > max
    val distanceError = when {
        invalidMin || invalidMax -> R.string.filter_distance_invalid
        reversedDistance -> R.string.filter_distance_order
        else -> null
    }
    val spec = edits.copy(minDistanceKm = min, maxDistanceKm = max)
    val invalidDates = spec.startDateFrom != null && spec.startDateTo != null && spec.startDateFrom > spec.startDateTo
    val valid = !invalidDates && distanceError == null
    val count = remember(trips, spec, valid) {
        when {
            !valid -> null
            !spec.isActive -> trips.size
            else -> trips.count { it.matches(spec) }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        Column(Modifier.fillMaxWidth().imePadding().padding(horizontal = 20.dp)) {
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(stringResource(R.string.filter_title), style = MaterialTheme.typography.titleLarge)
                PeriodFilter(
                    from = spec.startDateFrom, to = spec.startDateTo, format = format,
                    onChange = { from, to -> edits = edits.copy(startDateFrom = from, startDateTo = to) },
                    invalidDates = invalidDates,
                )
                AdaptiveRow(modifier = Modifier.fillMaxWidth(), equalWidth = false) {
                    Text(stringResource(R.string.filter_section_category))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChoice(R.string.filter_category_both, spec.privateOnly == null) {
                            edits = edits.copy(privateOnly = null)
                        }
                        FilterChoice(R.string.filter_category_business, spec.privateOnly == false) {
                            edits = edits.copy(privateOnly = false)
                        }
                        FilterChoice(R.string.filter_category_private, spec.privateOnly == true) {
                            edits = edits.copy(privateOnly = true)
                        }
                    }
                }
                SettingToggle(stringResource(R.string.filter_hide_drafts), null, spec.hideDrafts) {
                    edits = edits.copy(hideDrafts = it)
                }
                HorizontalDivider()
                FilterRow(
                    stringResource(R.string.filter_section_route),
                    rangeSummary(
                        spec.startPostalContains.takeIf { it.isNotBlank() },
                        spec.endPostalContains.takeIf { it.isNotBlank() },
                        R.string.filter_any_route, R.string.filter_route_pair,
                    ),
                    expanded == FilterSection.Route,
                ) { toggle(FilterSection.Route) }
                if (expanded == FilterSection.Route) {
                    AdaptiveRow(modifier = Modifier.fillMaxWidth(), minItemWidth = 160.dp) {
                        FilterField(R.string.filter_start_postal, spec.startPostalContains) {
                            edits = edits.copy(startPostalContains = it)
                        }
                        FilterField(R.string.filter_end_postal, spec.endPostalContains) {
                            edits = edits.copy(endPostalContains = it)
                        }
                    }
                }
                AdaptiveRow(modifier = Modifier.fillMaxWidth(), minItemWidth = 140.dp) {
                    val plateLabel = stringResource(R.string.filter_plate)
                    Text(plateLabel, style = MaterialTheme.typography.bodyLarge)
                    OutlinedTextField(
                        value = spec.licensePlateContains,
                        onValueChange = { edits = edits.copy(licensePlateContains = it) },
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = plateLabel },
                        placeholder = { Text(stringResource(R.string.filter_any_plate)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    )
                }
                FilterRow(
                    stringResource(R.string.filter_section_distance),
                    when {
                        distanceError != null -> stringResource(distanceError)
                        min == null && max == null -> stringResource(R.string.filter_any_distance)
                        else -> stringResource(
                            R.string.trips_km_suffix,
                            rangeSummary(min?.let(format::filterBound), max?.let(format::filterBound), R.string.filter_any_distance),
                        )
                    },
                    expanded == FilterSection.Distance,
                ) { toggle(FilterSection.Distance) }
                if (expanded == FilterSection.Distance) {
                    AdaptiveRow(modifier = Modifier.fillMaxWidth(), minItemWidth = 130.dp) {
                        FilterField(R.string.filter_min_km, minText, numeric = true, isError = invalidMin) { minText = it }
                        FilterField(R.string.filter_max_km, maxText, numeric = true, isError = invalidMax || reversedDistance) {
                            maxText = it
                        }
                    }
                }
            }
            HorizontalDivider()
            AdaptiveRow(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                OutlinedButton(
                    enabled = spec.isActive || !valid,
                    onClick = {
                        edits = TripFilterSpec()
                        minText = ""
                        maxText = ""
                        expanded = null
                    },
                ) { Text(stringResource(R.string.trips_clear_filters)) }
                Button(onClick = { onApply(spec) }, enabled = valid) {
                    val label = if (count == null) stringResource(R.string.filter_check)
                        else pluralStringResource(R.plurals.filter_show_trips, count, count)
                    Text(label)
                }
            }
        }
    }
}

@Composable
private fun FilterRow(title: String, summary: String, expanded: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(
            role = Role.Button,
            onClickLabel = stringResource(if (expanded) R.string.filter_collapse else R.string.filter_expand),
            onClick = onToggle,
        ).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AdaptiveRow(modifier = Modifier.weight(1f), equalWidth = false) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Filled.KeyboardArrowDown, null, modifier = Modifier.rotate(if (expanded) 180f else 0f))
    }
}

@Composable
private fun FilterChoice(label: Int, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(stringResource(label)) })
}

@Composable
private fun rangeSummary(from: String?, to: String?, empty: Int, pair: Int = R.string.filter_range_pair): String = when {
    from != null && to != null -> stringResource(pair, from, to)
    from != null -> stringResource(R.string.filter_from_value, from)
    to != null -> stringResource(R.string.filter_to_value, to)
    else -> stringResource(empty)
}

@Composable
private fun FilterField(label: Int, value: String, numeric: Boolean = false, isError: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(label)) },
        singleLine = true,
        isError = isError,
        keyboardOptions = if (numeric) KeyboardOptions(keyboardType = KeyboardType.Decimal)
        else KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
    )
}
