package com.iankaranja.loop.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Task
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.iankaranja.loop.data.Task
import com.iankaranja.loop.data.TaskType
import kotlinx.coroutines.delay

@Composable
fun TodayScreen(
    onAddClick: () -> Unit = {},
    viewModel: TaskViewModel = hiltViewModel()
) {
    val tasks by viewModel.activeTasks.collectAsState()
    val completedIds by viewModel.completedTodayIds.collectAsState()
    val adherence by viewModel.sevenDayAdherence.collectAsState()

    val visibleTasks = tasks.filterNot { completedIds.contains(it.id) }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        // A small stat surface rather than bare text -- gives the header
        // real visual weight instead of looking like a stray label.
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 16.dp)
        ) {
            Text(
                text = "${adherence.toInt()}% adherence this week",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(16.dp)
            )
        }

        if (visibleTasks.isEmpty()) {
            EmptyTodayState(onAddClick = onAddClick)
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(visibleTasks, key = { it.id }) { task ->
                    TaskRow(task = task, onComplete = { viewModel.markDone(task) })
                }
            }
        }
    }
}

@Composable
private fun EmptyTodayState(onAddClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Filled.Task,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            "Nothing here yet",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            "Add a todo or a medication to get your first reminder set up.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
        )
        Button(onClick = onAddClick) {
            Text("Add your first item")
        }
    }
}

@Composable
private fun TaskRow(task: Task, onComplete: () -> Unit) {
    var showCheckmark by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(true) }

    AnimatedVisibility(
        visible = visible,
        exit = shrinkVertically(animationSpec = tween(300)) + fadeOut(animationSpec = tween(300))
    ) {
        Card(
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Type icon in a tinted circle -- gives an at-a-glance
                // todo/medication distinction without reading the text.
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = if (task.type == TaskType.MEDICATION) Icons.Filled.Medication else Icons.Filled.Task,
                        contentDescription = null,
                        modifier = Modifier.padding(8.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(task.title, style = MaterialTheme.typography.bodyLarge)
                    task.dosage?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall)
                    }
                }

                IconButton(onClick = { showCheckmark = true }) {
                    if (showCheckmark) {
                        AnimatedVisibility(visible = true, enter = scaleIn()) {
                            Icon(Icons.Filled.Check, contentDescription = "Marked done")
                        }
                    } else {
                        Icon(Icons.Filled.RadioButtonUnchecked, contentDescription = "Mark done")
                    }
                }
            }
        }
    }

    LaunchedEffect(showCheckmark) {
        if (showCheckmark) {
            onComplete()
            delay(500)
            visible = false
        }
    }
}
