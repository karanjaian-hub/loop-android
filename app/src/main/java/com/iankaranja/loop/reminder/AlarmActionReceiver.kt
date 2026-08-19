package com.iankaranja.loop.reminder

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.iankaranja.loop.data.IntakeLogDao
import com.iankaranja.loop.data.IntakeStatus
import com.iankaranja.loop.data.TaskDao
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AlarmActionReceiver : BroadcastReceiver() {

    @Inject lateinit var taskDao: TaskDao
    @Inject lateinit var intakeLogDao: IntakeLogDao

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(ReminderActions.EXTRA_TASK_ID, -1L)
        val reminderTimeId = intent.getLongExtra(ReminderActions.EXTRA_REMINDER_TIME_ID, -1L)
        val scheduledAt = intent.getLongExtra(ReminderActions.EXTRA_SCHEDULED_AT, -1L)
        if (taskId == -1L || scheduledAt == -1L) return

        // Stop the alarm sound and dismiss the notification immediately --
        // before any database work -- so tapping any action silences the
        // phone right away instead of waiting on a DB write to complete.
        AlarmSoundService.stop(context)
        NotificationManagerCompat.from(context).cancel(taskId.toInt())

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ReminderActions.ACTION_TAKEN -> handleTaken(taskId, scheduledAt)
                    ReminderActions.ACTION_SNOOZE -> handleSnooze(context, taskId, reminderTimeId, scheduledAt)
                    ReminderActions.ACTION_SKIP -> handleSkip(taskId, scheduledAt)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleTaken(taskId: Long, scheduledAt: Long) {
        updateLog(taskId, scheduledAt, IntakeStatus.TAKEN)
        // Decrementing counts only ever happens on a confirmed Taken --
        // never on Snooze or Skip, since neither of those means the dose
        // was actually consumed.
        taskDao.decrementRefillCount(taskId)
        taskDao.decrementDoseCount(taskId)
    }

    private suspend fun handleSnooze(context: Context, taskId: Long, reminderTimeId: Long, scheduledAt: Long) {
        updateLog(taskId, scheduledAt, IntakeStatus.SNOOZED)

        // A snooze is a one-off alarm, not a recurrence -- it deliberately
        // does not go through RecurrenceCalculator, since it's not part of
        // the task's real schedule, just a temporary delay on this one
        // occurrence. The task's actual next scheduled time is untouched.
        val snoozeIntent = PendingIntentFactory.forReminderFired(context, taskId, reminderTimeId)
        val snoozeFireTime = System.currentTimeMillis() + TEN_MINUTES_MILLIS

        val alarmManager = context.getSystemService(AlarmManager::class.java)
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, snoozeFireTime, snoozeIntent)
    }

    private suspend fun handleSkip(taskId: Long, scheduledAt: Long) {
        updateLog(taskId, scheduledAt, IntakeStatus.SKIPPED)
    }

    private suspend fun updateLog(taskId: Long, scheduledAt: Long, status: IntakeStatus) {
        val log = intakeLogDao.findByOccurrence(taskId, scheduledAt) ?: return
        intakeLogDao.update(log.copy(status = status, respondedAtEpochMillis = System.currentTimeMillis()))
    }

    companion object {
        private const val TEN_MINUTES_MILLIS = 10 * 60 * 1000L
    }
}
