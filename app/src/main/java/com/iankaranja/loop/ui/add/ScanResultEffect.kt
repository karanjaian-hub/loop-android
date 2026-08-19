package com.iankaranja.loop.ui.add

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.iankaranja.loop.scan.ScannedLabel
import com.iankaranja.loop.ui.today.ScanUiState

// Keyed on the scanState reference itself so this only re-fires when a new
// scan result actually arrives -- not on every recomposition triggered by
// unrelated state (title/dosage text changes) elsewhere on the screen.
@Composable
fun LaunchedEffectOnScanResult(scanState: ScanUiState, onResult: (ScannedLabel) -> Unit) {
    LaunchedEffect(scanState) {
        if (scanState is ScanUiState.Result) {
            onResult(scanState.label)
        }
    }
}
