package com.iankaranja.loop.onboarding

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private enum class OnboardingStep { NOTIFICATIONS, EXACT_ALARMS, BATTERY, DONE }

@Composable
fun PermissionOnboardingScreen(onComplete: () -> Unit) {
    val context = LocalContext.current

    // Steps that don't apply on this device/API level are skipped
    // automatically as the user advances -- e.g. notification permission
    // is a no-op below API 33, since it didn't exist as a runtime grant
    // before then.
    var step by remember { mutableIntStateOf(0) }
    val steps = remember { relevantSteps(context) }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { advance(steps, step) { step = it } }

    fun advanceStep() = advance(steps, step) { step = it }

    if (step >= steps.size) {
        onComplete()
        return
    }

    when (steps[step]) {
        OnboardingStep.NOTIFICATIONS -> PermissionStepScreen(
            title = "Stay notified",
            reason = "Loop needs permission to show reminder notifications -- without this, nothing will ever alert you.",
            onGrant = { notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
            onSkip = ::advanceStep
        )
        OnboardingStep.EXACT_ALARMS -> PermissionStepScreen(
            title = "Precise reminder timing",
            reason = "Loop needs permission to schedule exact-time alarms, so a medication reminder fires right on schedule rather than being delayed by the system.",
            onGrant = {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                context.startActivity(intent)
                advanceStep()
            },
            onSkip = ::advanceStep
        )
        OnboardingStep.BATTERY -> PermissionStepScreen(
            title = "Reliable reminders",
            reason = "Exempting Loop from battery optimization stops the system from delaying or silently dropping a scheduled reminder to save power.",
            onGrant = {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
                context.startActivity(intent)
                advanceStep()
            },
            onSkip = ::advanceStep
        )
        OnboardingStep.DONE -> onComplete()
    }
}

@Composable
private fun PermissionStepScreen(
    title: String,
    reason: String,
    onGrant: () -> Unit,
    onSkip: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        Text(reason, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 16.dp, bottom = 24.dp))
        Button(onClick = onGrant, modifier = Modifier.padding(bottom = 8.dp)) { Text("Continue") }
        TextButton(onClick = onSkip) { Text("Skip for now") }
    }
}

// Skipping already-irrelevant steps up front (rather than showing a dead
// screen the user has to Skip through manually) -- e.g. a device already
// exempt from battery optimization, or an API level below 33 where
// notification permission is granted automatically at install time.
private fun relevantSteps(context: Context): List<OnboardingStep> {
    val steps = mutableListOf<OnboardingStep>()

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        steps.add(OnboardingStep.NOTIFICATIONS)
    }

    val alarmManager = context.getSystemService(AlarmManager::class.java)
    val needsExactAlarmGrant = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        !alarmManager.canScheduleExactAlarms()
    if (needsExactAlarmGrant) {
        steps.add(OnboardingStep.EXACT_ALARMS)
    }

    val powerManager = context.getSystemService(PowerManager::class.java)
    val needsBatteryExemption = !powerManager.isIgnoringBatteryOptimizations(context.packageName)
    if (needsBatteryExemption) {
        steps.add(OnboardingStep.BATTERY)
    }

    return steps
}

private fun advance(steps: List<OnboardingStep>, current: Int, setStep: (Int) -> Unit) {
    setStep(current + 1)
}
