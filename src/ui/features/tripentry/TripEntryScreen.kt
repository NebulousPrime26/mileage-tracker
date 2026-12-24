package com.nebulousprime26.mileage_tracker.ui.features.tripentry

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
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
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

import com.nebulousprime26.mileage_tracker.R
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
                )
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
                )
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
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HorizontalFieldGroup {
                OutlinedTextField(
                    value = licensePlate,
                    onValueChange = { licensePlate = it.uppercase(Locale.ROOT) },
                    label = { Text(stringResource(R.string.entry_license_plate)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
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

            HorizontalFieldGroup {
                DateTimePickerField(
                    label = stringResource(R.string.entry_start),
                    value = startDateMillis,
                    onValueChange = { startDateMillis = it },
                    compact = true,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                DateTimePickerField(
                    label = stringResource(R.string.entry_end),
                    value = endDateMillis,
                    onValueChange = { endDateMillis = it },
                    compact = true,
                    modifier = Modifier.weight(1f),
                )
            }

            if (dateOrderError != null) {
                SectionError(dateOrderError)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (postalFirst) {
                    postalGroup(Modifier.weight(1f))
                    mileageGroup(Modifier.weight(1f))
                } else {
                    mileageGroup(Modifier.weight(1f))
                    postalGroup(Modifier.weight(1f))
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (draftLeft) {
                    draftButton(Modifier.weight(1f))
                    saveButton(Modifier.weight(1f))
                } else {
                    saveButton(Modifier.weight(1f))
                    draftButton(Modifier.weight(1f))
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
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateTimePickerField(
    label: String,
    value: Long,
    onValueChange: (Long) -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var pendingDateUtcMillis by remember { mutableStateOf<Long?>(null) }

    val formatter = remember(compact) {
        SimpleDateFormat(
            if (compact) "d MMM · HH:mm" else "EEE, d MMM yyyy · HH:mm",
            Locale.getDefault(),
        )
    }
    val formatted = formatter.format(Date(value))

    Box(modifier = modifier) {
        OutlinedTextField(
            value = formatted,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(onClick = { showDatePicker = true }),
        )
    }

    if (showDatePicker) {
        val initialUtcDateMillis = remember(value) {
            val local = Calendar.getInstance().apply { timeInMillis = value }
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(
                    local.get(Calendar.YEAR),
                    local.get(Calendar.MONTH),
                    local.get(Calendar.DAY_OF_MONTH),
                )
            }.timeInMillis
        }

        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialUtcDateMillis,
        )

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDateUtcMillis = pickerState.selectedDateMillis
                        showDatePicker = false
                        if (pendingDateUtcMillis != null) showTimePicker = true
                    },
                ) {
                    Text(stringResource(R.string.common_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showTimePicker) {
        val current = remember(value) {
            Calendar.getInstance().apply { timeInMillis = value }
        }
        val timePickerState = rememberTimePickerState(
            initialHour = current.get(Calendar.HOUR_OF_DAY),
            initialMinute = current.get(Calendar.MINUTE),
            is24Hour = true,
        )

        AlertDialog(
            onDismissRequest = {
                pendingDateUtcMillis = null
                showTimePicker = false
            },
            title = { Text(stringResource(R.string.entry_select_time)) },
            text = {
                Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val dateUtc = pendingDateUtcMillis ?: return@TextButton
                        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                            timeInMillis = dateUtc
                        }
                        val localCal = Calendar.getInstance().apply {
                            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                            set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                            set(Calendar.MINUTE, timePickerState.minute)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        onValueChange(localCal.timeInMillis)
                        pendingDateUtcMillis = null
                        showTimePicker = false
                    },
                ) {
                    Text(stringResource(R.string.common_ok))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingDateUtcMillis = null
                        showTimePicker = false
                    },
                ) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}