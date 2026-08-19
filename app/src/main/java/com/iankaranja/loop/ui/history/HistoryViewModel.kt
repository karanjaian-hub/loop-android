package com.iankaranja.loop.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iankaranja.loop.data.IntakeLog
import com.iankaranja.loop.data.TaskDao
import com.iankaranja.loop.data.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class HistoryEntry(val log: IntakeLog, val taskTitle: String)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val repository: TaskRepository,
    private val taskDao: TaskDao
) : ViewModel() {

    // 30 days back is enough for a meaningful history view without an
    // unbounded query -- if this needs to be user-adjustable later, that's
    // a straightforward extension, not a redesign.
    val entries: StateFlow<List<HistoryEntry>> = run {
        val now = System.currentTimeMillis()
        val from = now - THIRTY_DAYS_MILLIS

        repository.observeLogsBetween(from, now).combine(repository.observeActiveTasks()) { logs, tasks ->
            // Active-tasks lookup only covers currently-active tasks;
            // a log referencing a since-deactivated task falls back to
            // "Deleted item" rather than crashing on a missing title.
            val titleById = tasks.associate { it.id to it.title }
            logs.map { log -> HistoryEntry(log, titleById[log.taskId] ?: "Deleted item") }
                .sortedByDescending { it.log.scheduledAtEpochMillis }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    companion object {
        private const val THIRTY_DAYS_MILLIS = 30 * 24 * 60 * 60 * 1000L
    }
}
