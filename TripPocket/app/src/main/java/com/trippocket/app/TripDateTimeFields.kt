package com.trippocket.app

import androidx.compose.ui.platform.LocalResources
import android.app.DatePickerDialog
import android.view.ViewGroup
import android.widget.NumberPicker
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val displayTime = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

@Composable
internal fun TripDateField(
    label: String,
    value: String,
    enabled: Boolean,
    onDateSelected: (String) -> Unit,
    minDate: LocalDate? = null,
    maxDate: LocalDate? = null
) {
    val strings = LocalResources.current
    val context = LocalContext.current
    val displayDate = tripDateFormat(strings.configuration.locales[0])
    val currentDate = parseTripDate(value)

    OutlinedButton(
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        onClick = {
            var initialDate = currentDate ?: LocalDate.now()
            if (minDate != null && initialDate.isBefore(minDate)) {
                initialDate = minDate
            }
            if (maxDate != null && initialDate.isAfter(maxDate)) {
                initialDate = maxDate
            }

            val zone = ZoneId.systemDefault()
            val dialog = DatePickerDialog(
                context,
                { _, year, month, day ->
                    onDateSelected(LocalDate.of(year, month + 1, day).toString())
                },
                initialDate.year,
                initialDate.monthValue - 1,
                initialDate.dayOfMonth
            )

            minDate?.let {
                dialog.datePicker.minDate = it.atStartOfDay(zone).toInstant().toEpochMilli()
            }
            maxDate?.let {
                dialog.datePicker.maxDate = it.atStartOfDay(zone).toInstant().toEpochMilli()
            }

            dialog.setTitle(label)
            dialog.show()
        }
    ) {
        Text(strings.getString(R.string.tp_field_value, label, currentDate?.format(displayDate) ?: strings.getString(R.string.tp_date_choose)))
    }
}

@Composable
internal fun TripTimeField(
    value: String,
    enabled: Boolean,
    onTimeSelected: (String) -> Unit
) {
    val strings = LocalResources.current
    var showPicker by rememberSaveable { mutableStateOf(false) }
    var hour by rememberSaveable { mutableStateOf(0) }
    var minute by rememberSaveable { mutableStateOf(0) }

    OutlinedButton(
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        onClick = {
            val initialTime = if (value.isBlank()) LocalTime.now() else LocalTime.parse(value)
            hour = initialTime.hour
            minute = initialTime.minute
            showPicker = true
        }
    ) {
        Text(if (value.isBlank()) strings.getString(R.string.tp_time_field) else strings.getString(R.string.tp_time_chosen, value))
    }

    if (showPicker) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text(strings.getString(R.string.tp_time_choose)) },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally)
                ) {
                    TimeWheel(strings.getString(R.string.tp_time_hours), 23, hour) { hour = it }
                    TimeWheel(strings.getString(R.string.tp_time_minutes), 59, minute) { minute = it }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onTimeSelected(LocalTime.of(hour, minute).format(displayTime))
                        showPicker = false
                    }
                ) {
                    Text(strings.getString(R.string.tp_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text(strings.getString(R.string.tp_cancel))
                }
            }
        )
    }
}

@Composable
private fun TimeWheel(
    label: String,
    maxValue: Int,
    value: Int,
    onChange: (Int) -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label)

        AndroidView(
            factory = { context ->
                NumberPicker(context).apply {
                    minValue = 0
                    this.maxValue = maxValue
                    setFormatter { it.toString().padStart(2, '0') }
                    wrapSelectorWheel = true
                    descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                    contentDescription = label
                }
            },
            update = { picker ->
                if (picker.value != value) {
                    picker.value = value
                }
                picker.setOnValueChangedListener { _, _, newValue ->
                    onChange(newValue)
                }
            }
        )
    }
}
