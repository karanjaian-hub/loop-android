package com.iankaranja.loop.ui.today

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iankaranja.loop.data.RecurrenceType
import com.iankaranja.loop.data.Task
import com.iankaranja.loop.data.TaskRepository
import com.iankaranja.loop.data.TaskType
import com.iankaranja.loop.scan.LabelScanner
import com.iankaranja.loop.scan.ScannedLabel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class ScanUiState {
    object Idle : ScanUiState()
    object Scanning : ScanUiState()
    data class Result(val label: ScannedLabel) : ScanUiState()
}

@HiltViewModel
class TaskViewModel @Inject constructor(
    private val repository: TaskRepository,
    private val labelScanner: LabelScanner
) : ViewModel() {

    val activeTasks: StateFlow<List<Task>> = repository.observeActiveTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _sevenDayAdherence = MutableStateFlow(0.0)
    val sevenDayAdherence: StateFlow<Double> = _sevenDayAdherence.asStateFlow()

    private val _thirtyDayAdherence = MutableStateFlow(0.0)
    val thirtyDayAdherence: StateFlow<Double> = _thirtyDayAdherence.asStateFlow()

    private val _completedTodayIds = MutableStateFlow<Set<Long>>(emptySet())
    val completedTodayIds: StateFlow<Set<Long>> = _completedTodayIds.asStateFlow()

    private val _scanState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val scanState: StateFlow<ScanUiState> = _scanState.asStateFlow()

    init {
        refreshAdherence()
    }

    private fun refreshAdherence() {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            _sevenDayAdherence.value = repository.adherencePercent(now - SEVEN_DAYS_MILLIS, now)
            _thirtyDayAdherence.value = repository.adherencePercent(now - THIRTY_DAYS_MILLIS, now)
        }
    }

    fun markDone(task: Task) {
        viewModelScope.launch {
            repository.markTaskDoneNow(task)
            _completedTodayIds.value = _completedTodayIds.value + task.id
            refreshAdherence()
        }
    }

    // times is now real user-chosen minute-of-day values from the Add
    // screen's TimePicker, not hardcoded defaults -- Phase 8.1 replaces
    // what was previously a fixed single/double time per task type.
    fun addTodo(title: String, notes: String?, times: List<Int>) {
        viewModelScope.launch {
            val task = Task(
                type = TaskType.GENERAL,
                title = title,
                notes = notes,
                recurrenceType = RecurrenceType.DAILY
            )
            repository.createTask(task, times = times)
        }
    }

    fun addMedication(title: String, dosage: String?, soundUri: String?, times: List<Int>) {
        viewModelScope.launch {
            val task = Task(
                type = TaskType.MEDICATION,
                title = title,
                dosage = dosage,
                soundUri = soundUri,
                recurrenceType = RecurrenceType.DAILY,
                escalate = true
            )
            repository.createTask(task, times = times)
        }
    }

    fun scanLabel(bitmap: Bitmap) {
        viewModelScope.launch {
            _scanState.value = ScanUiState.Scanning
            val result = labelScanner.scan(bitmap)
            _scanState.value = ScanUiState.Result(result)
        }
    }

    fun resetScanState() {
        _scanState.value = ScanUiState.Idle
    }

    companion object {
        private const val SEVEN_DAYS_MILLIS = 7 * 24 * 60 * 60 * 1000L
        private const val THIRTY_DAYS_MILLIS = 30 * 24 * 60 * 60 * 1000L

        // Sensible starting suggestions only -- the person can add, remove,
        // or change every one of these via the TimePicker before saving.
        const val DEFAULT_TODO_MINUTE = 9 * 60
        const val DEFAULT_MED_MORNING_MINUTE = 8 * 60
        const val DEFAULT_MED_EVENING_MINUTE = 20 * 60
    }
}
