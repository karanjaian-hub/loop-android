package com.iankaranja.loop.ui.history

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(viewModel: HistoryViewModel = hiltViewModel()) {
    val entries by viewModel.entries.collectAsState()

    // groupBy preserves insertion order of first-seen keys, and entries
    // are already sorted newest-first in the ViewModel -- so the
    // resulting day groups come out newest-day-first with no extra
    // sorting needed here.
    val grouped = entries.groupBy { dayLabel(it.log.scheduledAtEpochMillis) }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        grouped.forEach { (day, dayEntries) ->
            item {
                Text(
                    day,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                )
            }
            items(dayEntries) { entry ->
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Text("${entry.taskTitle} -- ${entry.log.status}", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

private fun dayLabel(epochMillis: Long): String {
    val formatter = SimpleDateFormat("EEEE, MMM d", Locale.getDefault())
    return formatter.format(Date(epochMillis))
}
