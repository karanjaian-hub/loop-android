package com.iankaranja.loop.reminder

import com.iankaranja.loop.data.RecurrenceType
import com.iankaranja.loop.data.ReminderTime
import com.iankaranja.loop.data.Task
import com.iankaranja.loop.data.TaskType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

class RecurrenceCalculatorTest {

    // Fixed reference point for every test: Wednesday, 2024-01-10, 10:00:00.
    // Using a hardcoded Calendar-built timestamp instead of
    // System.currentTimeMillis() is what makes these tests deterministic --
    // they'll produce the same result today or five years from now.
    private fun wednesdayAt(hour: Int, minute: Int): Long {
        val calendar = Calendar.getInstance()
        calendar.set(2024, Calendar.JANUARY, 10, hour, minute, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    private fun baseTask(
        recurrenceType: RecurrenceType,
        active: Boolean = true,
        daysOfWeekMask: Int = 0,
        intervalHours: Int? = null
    ) = Task(
        type = TaskType.GENERAL,
        title = "Test task",
        recurrenceType = recurrenceType,
        daysOfWeekMask = daysOfWeekMask,
        intervalHours = intervalHours,
        active = active
    )

    @Test
    fun `daily before today's slot rolls to today`() {
        val from = wednesdayAt(hour = 8, minute = 0)
        val reminderTime = ReminderTime(taskId = 1, minuteOfDay = 9 * 60) // 09:00, still ahead of "now"
        val task = baseTask(RecurrenceType.DAILY)

        val next = RecurrenceCalculator.computeNextFireTime(task, reminderTime, from)

        assertEquals(wednesdayAt(9, 0), next)
    }

    @Test
    fun `daily after today's slot rolls to tomorrow`() {
        val from = wednesdayAt(hour = 10, minute = 0)
        val reminderTime = ReminderTime(taskId = 1, minuteOfDay = 9 * 60) // 09:00, already passed
        val task = baseTask(RecurrenceType.DAILY)

        val next = RecurrenceCalculator.computeNextFireTime(task, reminderTime, from)

        val expected = wednesdayAt(9, 0) + ONE_DAY_MILLIS
        assertEquals(expected, next)
    }

    @Test
    fun `one-time already passed returns null`() {
        val from = wednesdayAt(hour = 10, minute = 0)
        val reminderTime = ReminderTime(taskId = 1, minuteOfDay = 9 * 60) // 09:00, already passed
        val task = baseTask(RecurrenceType.ONE_TIME)

        val next = RecurrenceCalculator.computeNextFireTime(task, reminderTime, from)

        assertNull(next)
    }

    @Test
    fun `one-time still ahead today returns today's slot`() {
        val from = wednesdayAt(hour = 8, minute = 0)
        val reminderTime = ReminderTime(taskId = 1, minuteOfDay = 9 * 60)
        val task = baseTask(RecurrenceType.ONE_TIME)

        val next = RecurrenceCalculator.computeNextFireTime(task, reminderTime, from)

        assertEquals(wednesdayAt(9, 0), next)
    }

    @Test
    fun `specific days crossing into next week`() {
        // Reference day is Wednesday. Mask only allows Monday (bit 0).
        // Today isn't allowed, so this must walk forward past
        // Thu/Fri/Sat/Sun to land on next Monday -- five days later.
        val from = wednesdayAt(hour = 10, minute = 0)
        val reminderTime = ReminderTime(taskId = 1, minuteOfDay = 9 * 60)
        val mondayOnlyMask = 1 // bit 0 = Monday
        val task = baseTask(RecurrenceType.SPECIFIC_DAYS, daysOfWeekMask = mondayOnlyMask)

        val next = RecurrenceCalculator.computeNextFireTime(task, reminderTime, from)

        val expectedMonday = wednesdayAt(9, 0) + (5 * ONE_DAY_MILLIS)
        assertEquals(expectedMonday, next)
    }

    @Test
    fun `interval hours before anchor returns anchor`() {
        val from = wednesdayAt(hour = 7, minute = 0)
        val reminderTime = ReminderTime(taskId = 1, minuteOfDay = 8 * 60) // anchor at 08:00
        val task = baseTask(RecurrenceType.INTERVAL_HOURS, intervalHours = 6)

        val next = RecurrenceCalculator.computeNextFireTime(task, reminderTime, from)

        assertEquals(wednesdayAt(8, 0), next)
    }

    @Test
    fun `interval hours after anchor adds interval`() {
        val from = wednesdayAt(hour = 10, minute = 0) // already past the 08:00 anchor
        val reminderTime = ReminderTime(taskId = 1, minuteOfDay = 8 * 60)
        val task = baseTask(RecurrenceType.INTERVAL_HOURS, intervalHours = 6)

        val next = RecurrenceCalculator.computeNextFireTime(task, reminderTime, from)

        // Anchor (08:00) + one 6-hour interval = 14:00
        assertEquals(wednesdayAt(14, 0), next)
    }

    @Test
    fun `inactive task always returns null`() {
        val from = wednesdayAt(hour = 8, minute = 0)
        val reminderTime = ReminderTime(taskId = 1, minuteOfDay = 9 * 60)
        val task = baseTask(RecurrenceType.DAILY, active = false)

        val next = RecurrenceCalculator.computeNextFireTime(task, reminderTime, from)

        assertNull(next)
    }

    companion object {
        private const val ONE_DAY_MILLIS = 24 * 60 * 60 * 1000L
    }
}
