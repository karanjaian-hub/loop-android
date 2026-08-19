package com.iankaranja.loop.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.iankaranja.loop.NotificationHelper
import com.iankaranja.loop.data.IntakeLog
import com.iankaranja.loop.data.IntakeLogDao
import com.iankaranja.loop.data.IntakeStatus
import com.iankaranja.loop.data.Task
import com.iankaranja.loop.data.TaskDao
import com.iankaranja.loop.data.TaskType
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {

    // Field injection, not constructor injection -- BroadcastReceivers are
    // instantiated by the OS itself, not by Hilt, so @AndroidEntryPoint +
    // @Inject fields is the pattern Hilt requires here.
    @Inject lateinit var taskDao: TaskDao
    @Inject lateinit var intakeLogDao: IntakeLogDao
    @Inject lateinit var scheduler: ReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(ReminderActions.EXTRA_TASK_ID, -1L)
        val reminderTimeId = intent.getLongExtra(ReminderActions.EXTRA_REMINDER_TIME_ID, -1L)
        if (taskId == -1L || reminderTimeId == -1L) return

        // goAsync() keeps this receiver's process alive long enough for the
        // coroutine below to finish. Without it, Android is free to kill
        // the process the instant onReceive() returns -- which would
        // silently cut off the database write and, worse, the reschedule
        // call, breaking the entire future schedule for this task.
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                handleReminderFired(context, taskId, reminderTimeId)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleReminderFired(context: Context, taskId: Long, reminderTimeId: Long) {
        val task = taskDao.getTask(taskId) ?: return
        val reminderTime = taskDao.getReminderTimes(taskId).find { it.id == reminderTimeId } ?: return

        val scheduledAt = System.currentTimeMillis()

        // Insert PENDING immediately -- this row's existence is exactly
        // what lets MissedDoseWorker (Phase 3.3) later detect a reminder
        // that fired but was never acted on.
        intakeLogDao.insert(
            IntakeLog(taskId = taskId, scheduledAtEpochMillis = scheduledAt, status = IntakeStatus.PENDING)
        )

        postNotification(context, task, reminderTimeId, scheduledAt)

        if (task.escalate) {
            AlarmSoundService.start(context, taskId, task.soundUri)
        }

        // Reschedule immediately, regardless of whether the user ever
        // responds -- a reminder that gets ignored must still produce its
        // next occurrence, or the whole schedule silently dies after one
        // missed dose.
        val nextPendingIntent = PendingIntentFactory.forReminderFired(context, taskId, reminderTimeId)
        scheduler.scheduleNext(task, reminderTime, nextPendingIntent)
    }

    private fun postNotification(context: Context, task: Task, reminderTimeId: Long, scheduledAt: Long) {
        val channelId = if (task.type == TaskType.MEDICATION)
            NotificationHelper.CHANNEL_MEDICATION else NotificationHelper.CHANNEL_GENERAL

        val takenIntent = PendingIntentFactory.forAction(context, ReminderActions.ACTION_TAKEN, task.id, reminderTimeId, scheduledAt)
        val snoozeIntent = PendingIntentFactory.forAction(context, ReminderActions.ACTION_SNOOZE, task.id, reminderTimeId, scheduledAt)
        val skipIntent = if (task.type == TaskType.MEDICATION)
            PendingIntentFactory.forAction(context, ReminderActions.ACTION_SKIP, task.id, reminderTimeId, scheduledAt)
        else null

        val notification = NotificationHelper.buildReminderNotification(
            context = context,
            channelId = channelId,
            contentTitle = task.title,
            contentText = task.dosage ?: "Reminder",
            takenIntent = takenIntent,
            snoozeIntent = snoozeIntent,
            skipIntent = skipIntent,
            ongoing = task.escalate
        )

        // task.id.toInt() as the notification ID: safe here since a
        // realistic number of tasks never approaches Int overflow, but
        // worth knowing this is a simplification, not a general-purpose
        // Long-to-Int mapping.
        NotificationManagerCompat.from(context).notify(task.id.toInt(), notification)
    }
}
