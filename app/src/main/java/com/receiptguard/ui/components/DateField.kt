package com.receiptguard.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.receiptguard.core.util.Dates
import com.receiptguard.ui.icons.AppIcons
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * A read-only text field that opens a date picker. Dates round-trip through UTC midnight so
 * the picked day never shifts because of a timezone.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    label: String,
    date: LocalDate?,
    onDateChange: (LocalDate?) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Not set",
    clearable: Boolean = true,
) {
    var showPicker by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = date?.let { Dates.format(it) } ?: "",
        onValueChange = {},
        modifier = modifier.fillMaxWidth(),
        readOnly = true,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        trailingIcon = {
            if (clearable && date != null) {
                IconButton(onClick = { onDateChange(null) }) {
                    Icon(AppIcons.close, contentDescription = "Clear $label", modifier = Modifier.size(18.dp))
                }
            } else {
                IconButton(onClick = { showPicker = true }) {
                    Icon(AppIcons.calendar, contentDescription = "Pick $label", modifier = Modifier.size(18.dp))
                }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
    )

    if (showPicker) {
        val initial = date?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initial)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = pickerState.selectedDateMillis
                        if (millis != null) {
                            onDateChange(
                                Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate(),
                            )
                        }
                        showPicker = false
                    },
                ) { Text("Set date") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

/** A short list of currencies people actually buy in; the full ISO set stays available. */
val CURRENCY_CHOICES = listOf(
    "USD", "EUR", "GBP", "INR", "CAD", "AUD", "JPY", "SGD", "AED", "ZAR", "BRL", "MXN",
)

@Composable
fun LabelValueRow(label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}
