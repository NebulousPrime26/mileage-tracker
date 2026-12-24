package com.nebulousprime26.mileage_tracker.feature.trips.list

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

import com.nebulousprime26.mileage_tracker.R

private const val FILTER_SHEET_ANIM_MS = 350
private const val FILTER_SHEET_SNAP_MS = 200
private const val DISMISS_THRESHOLD_FRACTION = 0.3f
private const val DISMISS_VELOCITY_THRESHOLD = 800f

@Composable
internal fun TripFilterFab(
    isActive: Boolean,
    activeCount: Int,
    onClick: () -> Unit,
) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        containerColor = if (isActive) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        contentColor = if (isActive) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
    ) {
        Text(
            text = if (isActive) {
                stringResource(R.string.trips_filter_with_count, activeCount)
            } else {
                stringResource(R.string.trips_filter)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TripFilterSheet(
    visible: Boolean,
    initial: TripFilterSpec,
    onApply: (TripFilterSpec) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()

    var spec by remember { mutableStateOf(initial) }
    LaunchedEffect(visible) {
        if (visible) spec = initial
    }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    var sheetHeightPx by remember { mutableStateOf(0f) }
    var hasBeenMeasured by remember { mutableStateOf(false) }

    val offsetY = remember { Animatable(0f) }

    LaunchedEffect(visible, sheetHeightPx) {
        if (sheetHeightPx == 0f) return@LaunchedEffect
        if (!hasBeenMeasured) {
            hasBeenMeasured = true
            offsetY.snapTo(if (visible) 0f else sheetHeightPx)
            return@LaunchedEffect
        }
        if (visible) {
            offsetY.animateTo(
                targetValue = 0f,
                animationSpec = tween(FILTER_SHEET_ANIM_MS, easing = FastOutSlowInEasing),
            )
        } else {
            offsetY.animateTo(
                targetValue = sheetHeightPx,
                animationSpec = tween(FILTER_SHEET_ANIM_MS, easing = FastOutSlowInEasing),
            )
        }
    }

    val progress = if (sheetHeightPx > 0f) {
        (1f - offsetY.value / sheetHeightPx).coerceIn(0f, 1f)
    } else {
        if (visible) 1f else 0f
    }

    val scrimInteraction = remember { MutableInteractionSource() }

    Box(modifier = Modifier.fillMaxSize()) {
        if (progress > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f * progress),
                    )
                    .clickable(
                        interactionSource = scrimInteraction,
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .onSizeChanged { sheetHeightPx = it.height.toFloat() }
                .offset { IntOffset(0, offsetY.value.roundToInt()) }
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta ->
                        val newValue = (offsetY.value + delta)
                            .coerceIn(0f, sheetHeightPx)
                        scope.launch { offsetY.snapTo(newValue) }
                    },
                    onDragStopped = { velocity ->
                        scope.launch {
                            val pastDistance =
                                offsetY.value > sheetHeightPx * DISMISS_THRESHOLD_FRACTION
                            val pastVelocity = velocity > DISMISS_VELOCITY_THRESHOLD
                            if (pastDistance || pastVelocity) {
                                offsetY.animateTo(
                                    targetValue = sheetHeightPx,
                                    animationSpec = tween(
                                        FILTER_SHEET_SNAP_MS,
                                        easing = FastOutSlowInEasing,
                                    ),
                                )
                                onApply(spec)
                            } else {
                                offsetY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(
                                        FILTER_SHEET_SNAP_MS,
                                        easing = FastOutSlowInEasing,
                                    ),
                                )
                            }
                        }
                    },
                ),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 3.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(32.dp)
                        .height(4.dp)
                        .background(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                .copy(alpha = 0.4f),
                            shape = RoundedCornerShape(2.dp),
                        ),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.filter_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = { spec = TripFilterSpec() },
                        enabled = spec.isActive,
                    ) {
                        Text(stringResource(R.string.filter_reset))
                    }
                }

                FilterSection(label = stringResource(R.string.filter_section_dates)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DateField(
                            label = stringResource(R.string.filter_from),
                            millis = spec.startDateFrom,
                            modifier = Modifier.weight(1f),
                            onClick = { showStartDatePicker = true },
                        )
                        DateField(
                            label = stringResource(R.string.filter_to),
                            millis = spec.startDateTo,
                            modifier = Modifier.weight(1f),
                            onClick = { showEndDatePicker = true },
                        )
                    }
                }

                FilterSection(label = stringResource(R.string.filter_section_route)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CompactField(
                            value = spec.startPostalContains,
                            onValueChange = {
                                spec = spec.copy(startPostalContains = it)
                            },
                            label = stringResource(R.string.filter_start_postal),
                            modifier = Modifier.weight(1f),
                        )
                        CompactField(
                            value = spec.endPostalContains,
                            onValueChange = {
                                spec = spec.copy(endPostalContains = it)
                            },
                            label = stringResource(R.string.filter_end_postal),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                FilterSection(label = stringResource(R.string.filter_section_vehicle)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CompactField(
                            value = spec.licensePlateContains,
                            onValueChange = {
                                spec = spec.copy(licensePlateContains = it)
                            },
                            label = stringResource(R.string.filter_plate),
                            modifier = Modifier.weight(1.2f),
                        )
                        CompactNumberField(
                            value = spec.minDistanceKm,
                            onValueChange = { spec = spec.copy(minDistanceKm = it) },
                            label = stringResource(R.string.filter_min_km),
                            modifier = Modifier.weight(1f),
                        )
                        CompactNumberField(
                            value = spec.maxDistanceKm,
                            onValueChange = { spec = spec.copy(maxDistanceKm = it) },
                            label = stringResource(R.string.filter_max_km),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                FilterSection(label = stringResource(R.string.filter_section_category)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            CategoryChip(
                                label = stringResource(R.string.filter_category_both),
                                selected = spec.privateOnly == null,
                            ) { spec = spec.copy(privateOnly = null) }
                            CategoryChip(
                                label = stringResource(R.string.filter_category_private),
                                selected = spec.privateOnly == true,
                            ) { spec = spec.copy(privateOnly = true) }
                            CategoryChip(
                                label = stringResource(R.string.filter_category_business),
                                selected = spec.privateOnly == false,
                            ) { spec = spec.copy(privateOnly = false) }
                        }
                        Text(
                            text = stringResource(R.string.filter_hide_drafts),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Switch(
                            checked = spec.hideDrafts,
                            onCheckedChange = { spec = spec.copy(hideDrafts = it) },
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.common_cancel))
                    }
                    Button(
                        onClick = { onApply(spec) },
                        modifier = Modifier.weight(2f),
                    ) {
                        Text(stringResource(R.string.filter_apply))
                    }
                }
            }
        }
    }

    if (showStartDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = spec.startDateFrom?.let { toUtcDateMillis(it) }
                ?: System.currentTimeMillis(),
        )
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        spec = spec.copy(startDateFrom = startOfDayLocal(it))
                    }
                    showStartDatePicker = false
                }) { Text(stringResource(R.string.common_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showEndDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = spec.startDateTo?.let { toUtcDateMillis(it) }
                ?: System.currentTimeMillis(),
        )
        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        spec = spec.copy(startDateTo = endOfDayLocal(it))
                    }
                    showEndDatePicker = false
                }) { Text(stringResource(R.string.common_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showEndDatePicker = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun FilterSection(
    label: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
            color = MaterialTheme.colorScheme.primary,
        )
        content()
    }
}

@Composable
private fun DateField(
    label: String,
    millis: Long?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val formatter = remember { SimpleDateFormat("d MMM yyyy", Locale.getDefault()) }
    val text = millis?.let { formatter.format(Date(it)) } ?: ""

    Box(modifier = modifier) {
        OutlinedTextField(
            value = text,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = { Text(stringResource(R.string.filter_any)) },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Filled.DateRange,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(onClick = onClick),
        )
    }
}

@Composable
private fun CompactField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
        ),
        modifier = modifier,
    )
}

@Composable
private fun CompactNumberField(
    value: Double?,
    onValueChange: (Double?) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value?.toString() ?: "",
        onValueChange = { text -> onValueChange(text.toDoubleOrNull()) },
        label = { Text(label) },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}

@Composable
private fun CategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
    )
}

private fun toUtcDateMillis(localMillis: Long): Long {
    val local = Calendar.getInstance().apply { timeInMillis = localMillis }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(
            local.get(Calendar.YEAR),
            local.get(Calendar.MONTH),
            local.get(Calendar.DAY_OF_MONTH),
        )
    }.timeInMillis
}

private fun startOfDayLocal(utcDateMillis: Long): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcDateMillis
    }
    return Calendar.getInstance().apply {
        set(Calendar.YEAR, utc.get(Calendar.YEAR))
        set(Calendar.MONTH, utc.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utc.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

private fun endOfDayLocal(utcDateMillis: Long): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcDateMillis
    }
    return Calendar.getInstance().apply {
        set(Calendar.YEAR, utc.get(Calendar.YEAR))
        set(Calendar.MONTH, utc.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utc.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis
}