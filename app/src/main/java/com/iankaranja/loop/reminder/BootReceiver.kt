package com.iankaranja.loop.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.iankaranja.loop.data.TaskDao
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject lateinit var taskDao: TaskDao
    @Inject lateinit var scheduler: ReminderScheduler

    private val relevantActions = setOf(
        Intent.ACTION_BOOT_COMPLETED,
        Intent.ACTION_MY_PACKAGE_REPLACED,
        Intent.ACTION_TIMEZONE_CHANGED,
        Intent.ACTION_TIME_CHANGED
    )

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in relevantActions) return

        // Reboot clears every AlarmManager alarm outright, and a timezone
        // shift can silently make an already-scheduled absolute epoch
        // time wrong relative to the new local clock. Re-deriving from
        // scratch here -- rather than trying to patch existing alarms --
        // is what makes the whole schedule self-healing instead of
        // quietly wrong after any of these four events.
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                rescheduleAllActiveTasks(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun rescheduleAllActiveTasks(context: Context) {
        // observeActiveTasks() returns a Flow -- first() takes a one-time
        // snapshot rather than collecting indefinitely, since this
        // receiver only needs to reschedule once per triggering event,
        // not stay subscribed.
        val tasks = taskDao.observeActiveTasks().first()

        for (task in tasks) {
            val reminderTimes = taskDao.getReminderTimes(task.id)
            for (reminderTime in reminderTimes) {
                val pendingIntent = PendingIntentFactory.forReminderFired(context, task.id, reminderTime.id)
                scheduler.scheduleNext(task, reminderTime, pendingIntent)
            }
        }
    }
}
