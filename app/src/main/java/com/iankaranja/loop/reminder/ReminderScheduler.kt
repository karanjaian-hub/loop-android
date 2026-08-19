package com.iankaranja.loop.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import android.os.Build
import com.iankaranja.loop.data.ReminderTime
import com.iankaranja.loop.data.Task
import javax.inject.Inject
import javax.inject.Singleton

// Deliberately takes a caller-built PendingIntent rather than constructing
// one itself: this class owns "when does the next alarm fire," not "what
// receiver handles it." That split keeps it usable/testable without
// depending on ReminderReceiver's concrete implementation.
@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val alarmManager: AlarmManager by lazy {
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    }

    /**
     * Computes the next fire time for [task]/[reminderTime] and schedules
     * [pendingIntent] to fire then. Returns false (and cancels any existing
     * alarm on this PendingIntent) if there is no next occurrence -- an
     * inactive task, or a ONE_TIME slot already in the past.
     */
    fun scheduleNext(task: Task, reminderTime: ReminderTime, pendingIntent: PendingIntent): Boolean {
        val nextFireTime = RecurrenceCalculator.computeNextFireTime(
            task, reminderTime, System.currentTimeMillis()
        )

        if (nextFireTime == null) {
            cancel(pendingIntent)
            return false
        }

        // canScheduleExactAlarms() can return false if the user denies the
        // exact-alarm permission (Phase 6 onboarding asks for this
        // explicitly) -- falling back to the inexact variant means
        // reminders still fire, just without the same precision
        // guarantee, rather than silently never firing at all.
        val canScheduleExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager.canScheduleExactAlarms()

        if (canScheduleExact) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP, nextFireTime, pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP, nextFireTime, pendingIntent
            )
        }

        return true
    }

    fun cancel(pendingIntent: PendingIntent) {
        alarmManager.cancel(pendingIntent)
    }
}
