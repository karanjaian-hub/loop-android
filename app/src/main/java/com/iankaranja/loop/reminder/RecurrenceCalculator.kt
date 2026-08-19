package com.iankaranja.loop.reminder

import com.iankaranja.loop.data.RecurrenceType
import com.iankaranja.loop.data.ReminderTime
import com.iankaranja.loop.data.Task
import java.util.Calendar

// Zero Android dependencies on purpose -- only java.util.Calendar -- so this
// can be unit tested directly on the JVM without Robolectric or a device.
// This is the highest-edge-case part of the app (DST, specific days,
// interval-based short courses), which is exactly why it's isolated here
// instead of living inside a BroadcastReceiver or Service.
object RecurrenceCalculator {

    /**
     * Returns the next absolute epoch-millis fire time for [reminderTime]
     * on [task], strictly after [fromEpochMillis]. Returns null if there is
     * no next occurrence (inactive task, or a ONE_TIME slot that already
     * passed).
     */
    fun computeNextFireTime(task: Task, reminderTime: ReminderTime, fromEpochMillis: Long): Long? {
        if (!task.active) return null

        return when (task.recurrenceType) {
            RecurrenceType.ONE_TIME -> computeOneTime(reminderTime, fromEpochMillis)
            RecurrenceType.DAILY -> computeDaily(reminderTime, fromEpochMillis)
            RecurrenceType.SPECIFIC_DAYS -> computeSpecificDays(task, reminderTime, fromEpochMillis)
            RecurrenceType.INTERVAL_HOURS -> computeIntervalHours(task, reminderTime, fromEpochMillis)
        }
    }

    private fun computeOneTime(reminderTime: ReminderTime, fromEpochMillis: Long): Long? {
        val candidate = atMinuteOfDay(fromEpochMillis, reminderTime.minuteOfDay)
        // A one-time reminder has exactly one possible occurrence -- if
        // today's slot is already behind "now", there is no future
        // occurrence to roll forward to, unlike DAILY.
        return if (candidate > fromEpochMillis) candidate else null
    }

    private fun computeDaily(reminderTime: ReminderTime, fromEpochMillis: Long): Long {
        var candidate = atMinuteOfDay(fromEpochMillis, reminderTime.minuteOfDay)
        if (candidate <= fromEpochMillis) {
            candidate = addDays(candidate, 1)
        }
        return candidate
    }

    private fun computeSpecificDays(task: Task, reminderTime: ReminderTime, fromEpochMillis: Long): Long? {
        if (task.daysOfWeekMask == 0) return null // no days selected -- nothing to fire

        var candidate = atMinuteOfDay(fromEpochMillis, reminderTime.minuteOfDay)

        // Walk forward at most 7 days -- guarantees termination even if the
        // mask only allows a single day, since we're bound to hit it again
        // within one week.
        for (dayOffset in 0..7) {
            val dayAllowed = (task.daysOfWeekMask shr dayOfWeekBit(candidate)) and 1 == 1
            if (dayAllowed && candidate > fromEpochMillis) {
                return candidate
            }
            candidate = addDays(candidate, 1)
        }
        return null // unreachable if daysOfWeekMask != 0, but keeps the function total
    }

    private fun computeIntervalHours(task: Task, reminderTime: ReminderTime, fromEpochMillis: Long): Long? {
        val intervalHours = task.intervalHours ?: return null
        if (intervalHours <= 0) return null

        // First occurrence anchors to the reminder's clock time on "today" --
        // every occurrence after that is a fixed number of hours later,
        // regardless of what clock time that lands on.
        var candidate = atMinuteOfDay(fromEpochMillis, reminderTime.minuteOfDay)
        val intervalMillis = intervalHours * 60L * 60L * 1000L

        while (candidate <= fromEpochMillis) {
            candidate += intervalMillis
        }
        return candidate
    }

    // Builds "today, at this minuteOfDay" relative to fromEpochMillis's
    // calendar date -- callers then decide whether to roll it forward.
    private fun atMinuteOfDay(fromEpochMillis: Long, minuteOfDay: Int): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = fromEpochMillis
        calendar.set(Calendar.HOUR_OF_DAY, minuteOfDay / 60)
        calendar.set(Calendar.MINUTE, minuteOfDay % 60)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    private fun addDays(epochMillis: Long, days: Int): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = epochMillis
        calendar.add(Calendar.DAY_OF_YEAR, days)
        return calendar.timeInMillis
    }

    // Calendar.DAY_OF_WEEK is SUNDAY=1 .. SATURDAY=7. The proposal's mask
    // uses bit 0 = Monday .. bit 6 = Sunday, so this remaps one to the
    // other rather than forcing every caller to know Calendar's convention.
    private fun dayOfWeekBit(epochMillis: Long): Int {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = epochMillis
        val calendarDay = calendar.get(Calendar.DAY_OF_WEEK) // 1=Sunday..7=Saturday
        return (calendarDay + 5) % 7 // remaps to 0=Monday..6=Sunday
    }
}
