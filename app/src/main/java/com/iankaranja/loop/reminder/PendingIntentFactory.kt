package com.iankaranja.loop.reminder

import android.app.PendingIntent
import android.content.Context
import android.content.Intent

// Centralizes PendingIntent construction so ReminderReceiver (scheduling
// itself) and AlarmActionReceiver (notification button taps) always build
// request codes and extras the same way -- avoids the two call sites
// drifting apart and silently overwriting each other's alarms.
object PendingIntentFactory {

    fun forReminderFired(context: Context, taskId: Long, reminderTimeId: Long): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderActions.EXTRA_TASK_ID, taskId)
            putExtra(ReminderActions.EXTRA_REMINDER_TIME_ID, reminderTimeId)
        }
        return PendingIntent.getBroadcast(
            context, requestCodeFor(taskId, reminderTimeId), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun forAction(
        context: Context,
        action: String,
        taskId: Long,
        reminderTimeId: Long,
        scheduledAt: Long
    ): PendingIntent {
        val intent = Intent(context, AlarmActionReceiver::class.java).apply {
            this.action = action
            putExtra(ReminderActions.EXTRA_TASK_ID, taskId)
            putExtra(ReminderActions.EXTRA_REMINDER_TIME_ID, reminderTimeId)
            putExtra(ReminderActions.EXTRA_SCHEDULED_AT, scheduledAt)
        }
        // Action is folded into the request code -- otherwise Taken/Snooze/
        // Skip on the same notification would share one PendingIntent and
        // silently overwrite each other's extras when Android deduplicates
        // by request code.
        val requestCode = requestCodeFor(taskId, reminderTimeId) + action.hashCode()
        return PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun requestCodeFor(taskId: Long, reminderTimeId: Long): Int =
        (taskId * 1000 + reminderTimeId).toInt()
}
