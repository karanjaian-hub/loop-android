package com.iankaranja.loop.ui.stats

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.iankaranja.loop.ui.today.TaskViewModel

@Composable
fun StatsScreen(viewModel: TaskViewModel = hiltViewModel()) {
    val sevenDay by viewModel.sevenDayAdherence.collectAsState()
    val thirtyDay by viewModel.thirtyDayAdherence.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Adherence", style = MaterialTheme.typography.headlineMedium)
        Text(
            "7-day: ${sevenDay.toInt()}%",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            "30-day: ${thirtyDay.toInt()}%",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}
