package com.iankaranja.loop.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.iankaranja.loop.onboarding.AppLockPrefs

@Composable
fun SettingsScreen(appLockPrefs: AppLockPrefs) {
    val context = LocalContext.current

    val powerManager = remember { context.getSystemService(PowerManager::class.java) }
    val isBatteryExempt = remember {
        powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }
    // Dismissal is separate, session-only UI state -- deliberately not
    // persisted. If the underlying battery-exemption status is still bad
    // next time Settings opens, the banner should reappear rather than
    // staying hidden forever just because it was dismissed once.
    var bannerDismissed by remember { mutableStateOf(false) }

    var appLockEnabled by remember { mutableStateOf(appLockPrefs.isAppLockEnabled) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)

        if (!isBatteryExempt && !bannerDismissed) {
            Card(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Reminders may be delayed. Loop isn't exempt from battery optimization.")
                    Row(modifier = Modifier.padding(top = 8.dp)) {
                        TextButton(onClick = {
                            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            context.startActivity(intent)
                        }) { Text("Fix this") }
                        TextButton(onClick = { bannerDismissed = true }) { Text("Dismiss") }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("App lock")
            Switch(
                checked = appLockEnabled,
                onCheckedChange = { enabled ->
                    appLockEnabled = enabled
                    appLockPrefs.isAppLockEnabled = enabled
                }
            )
        }

        Text(
            "Loop is a reminder tool, not medical advice. Always consult your doctor or pharmacist about your medications and dosages.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 32.dp)
        )
    }
}
