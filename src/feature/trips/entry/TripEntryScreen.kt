package com.nebulousprime26.mileage_tracker.feature.trips.entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.core.ui.AdaptiveRow
import com.nebulousprime26.mileage_tracker.data.database.Trip

private val mileageFormatter = DecimalFormat("#,##0.##")
private val shortDateFormatter = SimpleDateFormat("d MMM yyyy", Locale.getDefault())

private fun sanitizePostalCode(input: String, allowSpaces: Boolean): String {
    val withoutSpaces = if (allowSpaces) input else input.filterNot { it.isWhitespace() }
    return withoutSpaces.uppercase(Locale.ROOT)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripEntryScreen(
    existingTrip: Trip? = null,
    existingTrips: List<Trip> = emptyList(),
    defaultStartMileage: Double? = null,
    defaultStartPostalCode: String? = null,
    defaultEndPostalCode: String? = null,
    defaultLicensePlate: String? = null,
    postalFirst: Boolean = true,
    draftLeft: Boolean = true,
    autoFillEndTime: Boolean = true,
    allowSpacesInPostal: Boolean = false,
    onSave: (Trip) -> Unit,
    onCancel: () -> Unit,
) {
    val isEditing = existingTrip != null
    val tripId = existingTrip?.id ?: 0L

    var startPostalCode by remember(existingTrip?.id) {
        mutableStateOf(existingTrip?.startPostalCode ?: "")
    }
    var endPostalCode by remember(existingTrip?.id) {
        mutableStateOf(existingTrip?.endPostalCode ?: "")
    }
    var licensePlate by remember(existingTrip?.id) {
        mutableStateOf(existingTrip?.licensePlate ?: "")
    }
    var startMileageText by remember(existingTrip?.id) {
        val v = existingTrip?.startMileage
        mutableStateOf(if (v == null || v == 0.0) "" else v.toString())
    }
    var endMileageText by remember(existingTrip?.id) {
        val v = existingTrip?.endMileage
        mutableStateOf(if (v == null || v == 0.0) "" else v.toString())
    }
    var isPrivate by remember(existingTrip?.id) {
        mutableStateOf(existingTrip?.isPrivate ?: false)
    }
    var notes by remember(existingTrip?.id) {
        mutableStateOf(existingTrip?.notes ?: "")
    }
    var startDateMillis by remember(existingTrip?.id) {
        mutableStateOf(existingTrip?.startDate ?: System.currentTimeMillis())
    }
    var endDateMillis by remember(existingTrip?.id) {
        mutableStateOf(existingTrip?.endDate ?: System.currentTimeMillis())
    }

    LaunchedEffect(
        existingTrip?.id,
        defaultStartMileage,
        defaultStartPostalCode,
        defaultEndPostalCode,
        defaultLicensePlate,
    ) {
        if (existingTrip == null) {
            if (startMileageText.isEmpty() && defaultStartMileage != null) {
                startMileageText = defaultStartMileage.toString()
            }
            if (startPostalCode.isEmpty() && !defaultStartPostalCode.isNullOrBlank()) {
                startPostalCode = sanitizePostalCode(defaultStartPostalCode, allowSpacesInPostal)
            }
            if (endPostalCode.isEmpty() && !defaultEndPostalCode.isNullOrBlank()) {
                endPostalCode = sanitizePostalCode(defaultEndPostalCode, allowSpacesInPostal)
            }
            if (licensePlate.isEmpty() && !defaultLicensePlate.isNullOrBlank()) {
                licensePlate = defaultLicensePlate.uppercase(Locale.ROOT)
            }
        }
    }

    // Auto-fill the end time when the end mileage is entered.
    //
    // The transition is detected on the blank → non-blank edge, so it
    // fires exactly once per entry. It applies to:
    //   • a brand-new trip, and
    //   • a draft being completed (the trip is still in progress, so
    //     "now" is still the right time to record).
    //
    // It is deliberately skipped when editing a *completed* trip, since
    // that would overwrite the stored end time just because the user
    // touched the mileage field.
    val isDraft = existingTrip?.isDraft == true
    val autoFillAllowed = existingTrip == null || isDraft

    var lastEndMileageWasBlank by remember(existingTrip?.id) {
        mutableStateOf(endMileageText.isBlank())
    }
    LaunchedEffect(endMileageText, existingTrip?.id, autoFillEndTime) {
        val nowBlank = endMileageText.isBlank()
        if (autoFillAllowed && autoFillEndTime &&
            lastEndMileageWasBlank && !nowBlank
        ) {
            endDateMillis = System.currentTimeMillis()
        }
        lastEndMileageWasBlank = nowBlank
    }

    val startMileage = startMileageText.toDoubleOrNull()
    val endMileage = endMileageText.toDoubleOrNull()

    // ── Validation ───────────────────────────────────────────────────

    val dateOrderError: String? = if (endDateMillis < startDateMillis) {
        stringResource(R.string.entry_error_date_order)
    } else {
        null
    }

    val conflictingTrip: Trip? = if (
        startMileage == null ||
        endMileage == null ||
        endMileage < startMileage
    ) {
        null
    } else {
        existingTrips.firstOrNull { other ->
            other.id != existingTrip?.id &&
                startMileage < other.endMileage &&
                other.startMileage < endMileage
        }
    }

    val earlierTrip: Trip? = if (startMileage == null) {
        null
    } else {
        existingTrips
            .filter { it.id != existingTrip?.id && it.startDate < startDateMillis }
            .maxByOrNull { it.endMileage }
    }

    val laterTrip: Trip? = if (endMileage == null) {
        null
    } else {
        existingTrips
            .filter { it.id != existingTrip?.id && it.startDate > startDateMillis }
            .minByOrNull { it.startMileage }
    }

    val chronologyError: String? = when {
        startMileage == null || endMileage == null || endMileage < startMileage -> null

        earlierTrip != null && startMileage < earlierTrip.endMileage ->
            stringResource(
                R.string.entry_error_chronology_start,
                mileageFormatter.format(earlierTrip.endMileage),
                shortDateFormatter.format(Date(earlierTrip.startDate)),
            )

        laterTrip != null && endMileage > laterTrip.startMileage ->
            stringResource(
                R.string.entry_error_chronology_end,
                mileageFormatter.format(laterTrip.startMileage),
                shortDateFormatter.format(Date(laterTrip.startDate)),
            )

        else -> null
    }

    // Full save requires every field. Draft save only requires that
    // something has been typed — the plate, or any other field.
    val canSave = licensePlate.isNotBlank() &&
        startPostalCode.isNotBlank() &&
        endPostalCode.isNotBlank() &&
        startMileage != null &&
        endMileage != null &&
        endMileage >= startMileage &&
        dateOrderError == null &&
        conflictingTrip == null &&
        chronologyError == null

    val hasDraftContent = licensePlate.isNotBlank() ||
        startPostalCode.isNotBlank() ||
        endPostalCode.isNotBlank() ||
        startMileageText.isNotBlank() ||
        endMileageText.isNotBlank() ||
        notes.isNotBlank()
    val canSaveDraft = hasDraftContent

    val postalGroup: @Composable (Modifier) -> Unit = { modifier ->
        VerticalFieldGroup(modifier = modifier) {
            OutlinedTextField(
                value = startPostalCode,
                onValueChange = {
                    startPostalCode = sanitizePostalCode(it, allowSpacesInPostal)
                },
                label = { Text(stringResource(R.string.entry_start_postal)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = endPostalCode,
                onValueChange = {
                    endPostalCode = sanitizePostalCode(it, allowSpacesInPostal)
                },
                label = { Text(stringResource(R.string.entry_end_postal)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    val mileageGroup: @Composable (Modifier) -> Unit = { modifier ->
        VerticalFieldGroup(modifier = modifier) {
            OutlinedTextField(
                value = startMileageText,
                onValueChange = { startMileageText = it },
                label = { Text(stringResource(R.string.entry_start_mileage)) },
                singleLine = true,
                isError = conflictingTrip != null || chronologyError != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = endMileageText,
                onValueChange = { endMileageText = it },
                label = { Text(stringResource(R.string.entry_end_mileage)) },
                singleLine = true,
                isError = conflictingTrip != null || chronologyError != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    val draftButton: @Composable (Modifier) -> Unit = { modifier ->
        OutlinedButton(
            onClick = {
                onSave(
                    Trip(
                        id = tripId,
                        startDate = startDateMillis,
                        endDate = endDateMillis,
                        startPostalCode = startPostalCode,
                        endPostalCode = endPostalCode,
                        licensePlate = licensePlate,
                        startMileage = startMileage ?: 0.0,
                        endMileage = endMileage ?: 0.0,
                        isPrivate = isPrivate,
                        notes = notes,
                        isDraft = true,
                    )
                )
            },
            enabled = canSaveDraft,
            modifier = modifier,
        ) {
            Text(
                stringResource(
                    if (existingTrip?.isDraft == true) R.string.entry_update_draft
                    else R.string.entry_save_draft
                ),
                textAlign = TextAlign.Center,
            )
        }
    }

    val saveButton: @Composable (Modifier) -> Unit = { modifier ->
        Button(
            onClick = {
                onSave(
                    Trip(
                        id = tripId,
                        startDate = startDateMillis,
                        endDate = endDateMillis,
                        startPostalCode = startPostalCode,
                        endPostalCode = endPostalCode,
                        licensePlate = licensePlate,
                        startMileage = startMileage!!,
                        endMileage = endMileage!!,
                        isPrivate = isPrivate,
                        notes = notes,
                        isDraft = false,
                    )
                )
            },
            enabled = canSave,
            modifier = modifier,
        ) {
            Text(
                stringResource(
                    when {
                        !isEditing -> R.string.entry_save
                        existingTrip.isDraft -> R.string.entry_complete_trip
                        else -> R.string.entry_save_changes
                    }
                ),
                textAlign = TextAlign.Center,
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (isEditing) R.string.entry_title_edit
                            else R.string.entry_title_new
                        )
                    )
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            VerticalFieldGroup(modifier = Modifier.fillMaxWidth()) {
                AdaptiveRow(modifier = Modifier.fillMaxWidth(), equalWidth = false) {
                    OutlinedTextField(
                        value = licensePlate,
                        onValueChange = { licensePlate = it.uppercase(Locale.ROOT) },
                        label = { Text(stringResource(R.string.entry_license_plate)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                        ),
                        modifier = Modifier.width(180.dp * LocalDensity.current.fontScale),
                    )
                    FilterChip(
                        selected = isPrivate,
                        onClick = { isPrivate = !isPrivate },
                        label = { Text(stringResource(R.string.entry_private)) },
                        leadingIcon = if (isPrivate) {
                            {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                )
                            }
                        } else null,
                    )
                }
            }

            HorizontalFieldGroup {
                DateTimePickerField(
                    label = stringResource(R.string.entry_start),
                    value = startDateMillis,
                    onValueChange = { startDateMillis = it },
                    compact = true,
                )
                DateTimePickerField(
                    label = stringResource(R.string.entry_end),
                    value = endDateMillis,
                    onValueChange = { endDateMillis = it },
                    compact = true,
                )
            }

            if (dateOrderError != null) {
                SectionError(dateOrderError)
            }

            AdaptiveRow(
                modifier = Modifier.fillMaxWidth(),
                minItemWidth = 180.dp,
            ) {
                if (postalFirst) {
                    postalGroup(Modifier)
                    mileageGroup(Modifier)
                } else {
                    mileageGroup(Modifier)
                    postalGroup(Modifier)
                }
            }

            if (startMileage != null && endMileage != null && endMileage < startMileage) {
                SectionError(stringResource(R.string.entry_error_mileage_order))
            }
            if (conflictingTrip != null) {
                SectionError(
                    stringResource(
                        R.string.entry_error_conflict,
                        mileageFormatter.format(conflictingTrip.startMileage),
                        mileageFormatter.format(conflictingTrip.endMileage),
                        shortDateFormatter.format(Date(conflictingTrip.startDate)),
                    )
                )
            }
            if (chronologyError != null) {
                SectionError(chronologyError)
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(stringResource(R.string.entry_notes)) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

            if (!canSave) {
                Text(
                    text = stringResource(
                        if (hasDraftContent) R.string.entry_hint_required
                        else R.string.entry_hint_empty
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AdaptiveRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            ) {
                if (draftLeft) {
                    draftButton(Modifier)
                    saveButton(Modifier)
                } else {
                    saveButton(Modifier)
                    draftButton(Modifier)
                }
            }

            TextButton(
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.common_cancel))
            }
        }
    }
}

@Composable
private fun HorizontalFieldGroup(
    content: @Composable () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        AdaptiveRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            minItemWidth = 180.dp,
            content = content,
        )
    }
}

@Composable
private fun VerticalFieldGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

@Composable
private fun SectionError(message: String) {
    Text(
        text = "⚠ $message",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.padding(start = 4.dp),
    )
}
