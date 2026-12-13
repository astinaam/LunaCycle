package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.PeriodEditorState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private enum class ActiveDatePickerTarget {
    START,
    END
}

/**
 * Modal bottom sheet for logging or editing a period's start day, end day, ongoing status, and notes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodEditorSheet(
    editorState: PeriodEditorState,
    today: LocalDate,
    onUpdateStartDate: (LocalDate) -> Unit,
    onUpdateEndDate: (LocalDate) -> Unit,
    onUpdateOngoing: (Boolean) -> Unit,
    onUpdateNotes: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activePicker by remember { mutableStateOf<ActiveDatePickerTarget?>(null) }

    val effectiveEnd = if (editorState.isOngoing) today else (editorState.endDate ?: editorState.startDate)
    val durationDays = (ChronoUnit.DAYS.between(editorState.startDate, effectiveEnd).toInt() + 1)
        .coerceAtLeast(1)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Sheet Title + Live Duration Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(
                        if (editorState.isExistingRecord) R.string.sheet_edit_period_title
                        else R.string.sheet_log_period_title
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = if (editorState.isOngoing) {
                            "Ongoing • Day $durationDays"
                        } else {
                            "$durationDays ${if (durationDays == 1) "day" else "days"}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            // Start Day Stepper + Picker
            DateAdjusterRow(
                label = stringResource(R.string.label_start_date),
                date = editorState.startDate,
                canDecrease = true,
                canIncrease = editorState.startDate.isBefore(today),
                onDecrease = { onUpdateStartDate(editorState.startDate.minusDays(1)) },
                onIncrease = { onUpdateStartDate(editorState.startDate.plusDays(1)) },
                onPickCalendar = { activePicker = ActiveDatePickerTarget.START },
                testTagPrefix = "start_date"
            )

            // Ongoing Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.label_still_ongoing),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Switch(
                    checked = editorState.isOngoing,
                    onCheckedChange = onUpdateOngoing,
                    modifier = Modifier.testTag("ongoing_period_switch")
                )
            }

            // End Day Stepper + Picker (shown when period is not marked ongoing)
            if (!editorState.isOngoing) {
                val endDate = editorState.endDate ?: editorState.startDate
                DateAdjusterRow(
                    label = stringResource(R.string.label_end_date),
                    date = endDate,
                    canDecrease = endDate.isAfter(editorState.startDate),
                    canIncrease = endDate.isBefore(today),
                    onDecrease = { onUpdateEndDate(endDate.minusDays(1)) },
                    onIncrease = { onUpdateEndDate(endDate.plusDays(1)) },
                    onPickCalendar = { activePicker = ActiveDatePickerTarget.END },
                    testTagPrefix = "end_date"
                )
            }

            // Optional Notes
            OutlinedTextField(
                value = editorState.notes,
                onValueChange = onUpdateNotes,
                label = { Text(stringResource(R.string.label_notes_optional)) },
                placeholder = { Text(stringResource(R.string.placeholder_notes)) },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("period_notes_input")
            )

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (editorState.isExistingRecord) {
                    TextButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_period_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_delete),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                } else {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("cancel_period_button")
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }

                Button(
                    onClick = onSave,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("save_period_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_save),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }

    // Material 3 Date Picker Dialog for direct calendar jumping
    activePicker?.let { target ->
        val initialDate = when (target) {
            ActiveDatePickerTarget.START -> editorState.startDate
            ActiveDatePickerTarget.END -> editorState.endDate ?: editorState.startDate
        }
        val todayUtcMillis = today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val minUtcMillis = if (target == ActiveDatePickerTarget.END) {
            editorState.startDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        } else {
            Long.MIN_VALUE
        }

        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis <= todayUtcMillis && utcTimeMillis >= minUtcMillis
                }
            }
        )

        DatePickerDialog(
            onDismissRequest = { activePicker = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            when (target) {
                                ActiveDatePickerTarget.START -> onUpdateStartDate(picked)
                                ActiveDatePickerTarget.END -> onUpdateEndDate(picked)
                            }
                        }
                        activePicker = null
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { activePicker = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun DateAdjusterRow(
    label: String,
    date: LocalDate,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onPickCalendar: () -> Unit,
    testTagPrefix: String
) {
    val formatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d, yyyy") }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onDecrease,
                    enabled = canDecrease,
                    modifier = Modifier.testTag("${testTagPrefix}_decrease")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = stringResource(R.string.cd_decrease_date)
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onPickCalendar)
                        .padding(vertical = 12.dp)
                        .testTag("${testTagPrefix}_picker"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = stringResource(R.string.cd_pick_date),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = date.format(formatter),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = onIncrease,
                    enabled = canIncrease,
                    modifier = Modifier.testTag("${testTagPrefix}_increase")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_increase_date)
                    )
                }
            }
        }
    }
}
