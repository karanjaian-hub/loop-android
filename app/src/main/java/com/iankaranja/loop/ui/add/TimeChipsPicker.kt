package com.iankaranja.loop.ui.add

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeChipsPicker(
    selectedMinutes: List<Int>,
    onMinutesChanged: (List<Int>) -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }

    Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        LazyRow {
            items(selectedMinutes) { minute ->
                AssistChip(
                    onClick = { onMinutesChanged(selectedMinutes - minute) },
                    label = { Text(formatMinuteOfDay(minute)) },
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
        }
    }

    Button(
        onClick = { showPicker = true },
        modifier = Modifier.wrapContentWidth().padding(top = 8.dp)
    ) { Text("Add time") }

    if (showPicker) {
        val pickerState = rememberTimePickerState(is24Hour = false)

        AlertDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val minuteOfDay = pickerState.hour * 60 + pickerState.minute
                    // Avoids adding a duplicate chip for a time already
                    // selected -- two identical ReminderTime rows for the
                    // same task would just fire the same alarm twice.
                    if (minuteOfDay !in selectedMinutes) {
                        onMinutesChanged(selectedMinutes + minuteOfDay)
                    }
                    showPicker = false
                }) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Cancel") }
            },
            text = { TimePicker(state = pickerState) }
        )
    }
}

private fun formatMinuteOfDay(minuteOfDay: Int): String {
    val hour24 = minuteOfDay / 60
    val minute = minuteOfDay % 60
    val period = if (hour24 < 12) "AM" else "PM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return String.format("%d:%02d %s", hour12, minute, period)
}
