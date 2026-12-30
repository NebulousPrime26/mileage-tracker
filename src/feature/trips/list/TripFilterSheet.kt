package com.nebulousprime26.mileage_tracker.feature.trips.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.core.ui.AdaptiveRow
import com.nebulousprime26.mileage_tracker.data.database.Trip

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
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(stringResource(R.string.filter_title), style = MaterialTheme.typography.titleLarge)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterHeading(R.string.filter_section_dates)
                    PeriodFilter(
                        from = spec.startDateFrom, to = spec.startDateTo, format = format,
                        onChange = { from, to -> edits = edits.copy(startDateFrom = from, startDateTo = to) },
                        invalidDates = invalidDates,
                    )
                }
                AdaptiveRow(modifier = Modifier.fillMaxWidth(), equalWidth = false) {
                    FilterHeading(R.string.filter_section_category)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)) {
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
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                        value = spec.hideDrafts,
                        role = Role.Switch,
                        onValueChange = { edits = edits.copy(hideDrafts = it) },
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterHeading(R.string.filter_hide_drafts, Modifier.weight(1f))
                    Switch(checked = spec.hideDrafts, onCheckedChange = null)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilterHeading(R.string.filter_plate, Modifier.align(Alignment.CenterVertically))
                    FilterField(
                        R.string.filter_plate, spec.licensePlateContains,
                        modifier = Modifier.width(128.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)),
                        externalLabel = true,
                    ) { edits = edits.copy(licensePlateContains = it) }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterHeading(R.string.filter_section_route)
                    AdaptiveRow(modifier = Modifier.fillMaxWidth(), minItemWidth = 128.dp) {
                        FilterField(R.string.filter_from, spec.startPostalContains) {
                            edits = edits.copy(startPostalContains = it)
                        }
                        FilterField(R.string.filter_to, spec.endPostalContains) {
                            edits = edits.copy(endPostalContains = it)
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterHeading(R.string.filter_section_distance)
                    AdaptiveRow(modifier = Modifier.fillMaxWidth(), minItemWidth = 130.dp) {
                        FilterField(R.string.filter_min, minText, numeric = true, isError = invalidMin) { minText = it }
                        FilterField(R.string.filter_max, maxText, numeric = true, isError = invalidMax || reversedDistance) {
                            maxText = it
                        }
                    }
                    if (distanceError != null) {
                        Text(stringResource(distanceError), color = MaterialTheme.colorScheme.error)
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
private fun FilterHeading(label: Int, modifier: Modifier = Modifier) {
    Text(
        stringResource(label),
        modifier = modifier.semantics { heading() },
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun FilterChoice(label: Int, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(stringResource(label)) })
}

@Composable
private fun FilterField(
    label: Int,
    value: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    numeric: Boolean = false,
    isError: Boolean = false,
    externalLabel: Boolean = false,
    onChange: (String) -> Unit,
) {
    val title = stringResource(label)
    TextField(
        value = value,
        onValueChange = onChange,
        modifier = if (externalLabel) modifier.semantics { contentDescription = title } else modifier,
        label = if (externalLabel) null else { { Text(title) } },
        placeholder = { Text(stringResource(R.string.filter_any), style = MaterialTheme.typography.bodyMedium) },
        textStyle = MaterialTheme.typography.bodyMedium,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            errorContainerColor = Color.Transparent,
            unfocusedIndicatorColor = MaterialTheme.colorScheme.outline,
        ),
        trailingIcon = if (value.isEmpty() || externalLabel) null else {
            {
                IconButton(onClick = { onChange("") }) {
                    Icon(Icons.Filled.Close, stringResource(R.string.filter_clear_field, title), Modifier.size(16.dp))
                }
            }
        },
        singleLine = true,
        isError = isError,
        keyboardOptions = if (numeric) KeyboardOptions(keyboardType = KeyboardType.Decimal)
        else KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
    )
}
