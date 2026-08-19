package com.iankaranja.loop

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat

object NotificationHelper {
    const val CHANNEL_MEDICATION = "medication_reminders"
    const val CHANNEL_GENERAL = "general_reminders"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = context.getSystemService(NotificationManager::class.java)

        val medicationChannel = NotificationChannel(
            CHANNEL_MEDICATION,
            "Medication reminders",
            NotificationManager.IMPORTANCE_HIGH
        )

        val generalChannel = NotificationChannel(
            CHANNEL_GENERAL,
            "Todo reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        )

        manager.createNotificationChannel(medicationChannel)
        manager.createNotificationChannel(generalChannel)
    }

    /**
     * Builds the actionable reminder notification. Medications get
     * Taken/Snooze/Skip; plain todos only get Taken/Snooze (there's no
     * meaningful "skip" state tracked for a general task the way there is
     * for a dose).
     *
     * [ongoing] should be true only for escalating medication reminders --
     * setOngoing(true) is what prevents the notification from being
     * swiped away while AlarmSoundService is still looping the alarm
     * sound, so the person has to explicitly act on it rather than
     * dismissing it by accident.
     */
    fun buildReminderNotification(
        context: Context,
        channelId: String,
        contentTitle: String,
        contentText: String,
        takenIntent: PendingIntent,
        snoozeIntent: PendingIntent,
        skipIntent: PendingIntent?,
        ongoing: Boolean
    ): Notification {
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm) // placeholder -- real launcher/notification icon comes in Phase 7 visual identity pass
            .setContentTitle(contentTitle)
            .setContentText(contentText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(ongoing)
            .setAutoCancel(!ongoing)
            .addAction(0, "Taken", takenIntent)
            .addAction(0, "Snooze", snoozeIntent)

        if (skipIntent != null) {
            builder.addAction(0, "Skip", skipIntent)
        }

        return builder.build()
    }
}
