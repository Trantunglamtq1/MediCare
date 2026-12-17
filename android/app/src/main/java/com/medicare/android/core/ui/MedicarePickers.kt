package com.medicare.android.core.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.medicare.android.core.designsystem.MedicareColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
    label: String,
    isoDate: String,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    allowClear: Boolean = false,
    maxDateUtcMillis: Long? = null,
) {
    var open by remember { mutableStateOf(false) }
    val displayValue = if (isoDate.isBlank()) "" else MedicareFormatters.formatIsoDate(isoDate)

    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = displayValue,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = { Text("Chọn ngày...") },
            singleLine = true,
            trailingIcon = {
                Row {
                    if (allowClear && isoDate.isNotBlank()) {
                        IconButton(onClick = { onDateSelected("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Xoá ngày", tint = MedicareColors.Muted)
                        }
                    }
                    IconButton(onClick = { open = true }) {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = "Chọn ngày", tint = MedicareColors.Primary)
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        // Transparent overlay on the text area (leaving trailing icons clickable)
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(end = if (allowClear && isoDate.isNotBlank()) 96.dp else 48.dp)
                .clickable { open = true },
        )
    }

    if (open) {
        val initialMillis = remember(isoDate) {
            runCatching { LocalDate.parse(isoDate) }
                .getOrNull()
                ?.atStartOfDay(ZoneOffset.UTC)
                ?.toInstant()
                ?.toEpochMilli()
        }
        val selectable = remember(maxDateUtcMillis) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    maxDateUtcMillis == null || utcTimeMillis <= maxDateUtcMillis
            }
        }
        val state = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            selectableDates = selectable,
        )
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            onDateSelected(picked.toString())
                        }
                        open = false
                    },
                ) { Text("Chọn") }
            },
            dismissButton = {
                TextButton(onClick = { open = false }) { Text("Huỷ") }
            },
        ) {
            DatePicker(state = state)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerField(
    label: String,
    localTime: String,
    onTimeSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = localTime,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = { Text("Chọn giờ...") },
            singleLine = true,
            trailingIcon = {
                IconButton(onClick = { open = true }) {
                    Icon(Icons.Outlined.Schedule, contentDescription = "Chọn giờ", tint = MedicareColors.Primary)
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(end = 48.dp)
                .clickable { open = true },
        )
    }

    if (open) {
        val parts = localTime.split(":")
        val initialHour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 8
        val initialMinute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        val state = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(label) },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onTimeSelected(String.format(Locale.US, "%02d:%02d", state.hour, state.minute))
                        open = false
                    },
                ) { Text("Chọn") }
            },
            dismissButton = {
                TextButton(onClick = { open = false }) { Text("Huỷ") }
            },
        )
    }
}
