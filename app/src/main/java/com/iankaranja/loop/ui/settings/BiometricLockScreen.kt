package com.iankaranja.loop.ui.settings

import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

@Composable
fun BiometricLockScreen(activity: FragmentActivity, onUnlocked: () -> Unit) {

    fun launchPrompt() {
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Loop")
            .setSubtitle("Confirm it's you to see your reminders")
            // BIOMETRIC_WEAK or DEVICE_CREDENTIAL, not BIOMETRIC_STRONG
            // alone -- this is what lets the prompt fall back to PIN/
            // pattern on a device with no fingerprint hardware, per the
            // proposal's requirement that app lock work regardless of
            // biometric hardware availability.
            .setAllowedAuthenticators(BIOMETRIC_WEAK or DEVICE_CREDENTIAL)
            .build()

        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onUnlocked()
                }
                // Deliberately no action on error/failure -- the lock
                // screen simply stays up, and the person can retry via
                // the button below. No lockout or retry-limit logic here;
                // that's the OS's own biometric subsystem's job, not
                // Loop's.
            }
        )
        prompt.authenticate(promptInfo)
    }

    LaunchedEffect(Unit) { launchPrompt() }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Loop is locked", style = MaterialTheme.typography.headlineMedium)
        Button(onClick = ::launchPrompt) { Text("Unlock") }
    }
}
