package com.iankaranja.loop.ui.add

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.iankaranja.loop.ui.today.ScanUiState
import com.iankaranja.loop.ui.today.TaskViewModel

private enum class ItemType { TODO, MEDICATION }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddItemScreen(
    onSaved: () -> Unit = {},
    viewModel: TaskViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scanState by viewModel.scanState.collectAsState()

    var selectedType by remember { mutableStateOf(ItemType.TODO) }
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var dosage by remember { mutableStateOf("") }
    var soundUri by remember { mutableStateOf<String?>(null) }

    var todoMinutes by remember { mutableStateOf(listOf(TaskViewModel.DEFAULT_TODO_MINUTE)) }
    var medicationMinutes by remember {
        mutableStateOf(listOf(TaskViewModel.DEFAULT_MED_MORNING_MINUTE, TaskViewModel.DEFAULT_MED_EVENING_MINUTE))
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) viewModel.scanLabel(bitmap)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) cameraLauncher.launch(null)
    }

    val ringtoneLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.getParcelableExtra<android.net.Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            soundUri = uri?.toString()
        }
    }

    LaunchedEffectOnScanResult(scanState) { label ->
        if (title.isBlank()) label.suggestedName?.let { title = it }
        if (dosage.isBlank()) label.suggestedDosage?.let { dosage = it }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = selectedType == ItemType.TODO,
                onClick = { selectedType = ItemType.TODO },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
            ) { Text("Todo") }
            SegmentedButton(
                selected = selectedType == ItemType.MEDICATION,
                onClick = { selectedType = ItemType.MEDICATION },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
            ) { Text("Medication") }
        }

        // Details section -- title always, plus notes (todo) or the scan
        // flow + dosage (medication). Grouping these in one card signals
        // "this is what the item is," separate from "when it fires."
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Details", style = MaterialTheme.typography.titleSmall)

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (selectedType == ItemType.TODO) {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes") },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    val scanButtonLabel = when (scanState) {
                        is ScanUiState.Scanning -> "Reading label..."
                        else -> "Scan label or prescription (results may need editing, especially for handwriting)"
                    }

                    Button(
                        onClick = { cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(scanButtonLabel) }

                    val currentScanState = scanState
                    if (currentScanState is ScanUiState.Result && !currentScanState.label.isConfident) {
                        Text(
                            "Couldn't read this clearly -- fill in manually.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    OutlinedTextField(
                        value = dosage,
                        onValueChange = { dosage = it },
                        label = { Text("Dosage") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Schedule section -- when it fires, separate from what it is.
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Schedule", style = MaterialTheme.typography.titleSmall)
                if (selectedType == ItemType.TODO) {
                    TimeChipsPicker(
                        selectedMinutes = todoMinutes,
                        onMinutesChanged = { todoMinutes = it }
                    )
                } else {
                    TimeChipsPicker(
                        selectedMinutes = medicationMinutes,
                        onMinutesChanged = { medicationMinutes = it }
                    )
                }
            }
        }

        // Sound is medication-only, since todos don't escalate -- kept as
        // its own card rather than folded into Schedule, since it's a
        // distinct concern (how it alerts, not when).
        if (selectedType == ItemType.MEDICATION) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Alert sound", style = MaterialTheme.typography.titleSmall)
                    Button(
                        onClick = {
                            val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                            }
                            ringtoneLauncher.launch(intent)
                        },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    ) { Text(if (soundUri == null) "Choose reminder sound" else "Sound selected") }
                }
            }
        }

        Button(
            onClick = {
                if (selectedType == ItemType.TODO) {
                    viewModel.addTodo(title, notes.ifBlank { null }, todoMinutes)
                } else {
                    viewModel.addMedication(title, dosage.ifBlank { null }, soundUri, medicationMinutes)
                }
                viewModel.resetScanState()
                onSaved()
            },
            enabled = title.isNotBlank() && (if (selectedType == ItemType.TODO) todoMinutes else medicationMinutes).isNotEmpty(),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Save") }
    }
}
