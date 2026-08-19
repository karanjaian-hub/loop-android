package com.iankaranja.loop.reminder

// Shared between the notification builder (this file's actions trigger
// these) and AlarmActionReceiver (Phase 3.2 pass 2, which handles them) --
// defined once here so neither side can drift out of sync with a typo'd
// string literal.
object ReminderActions {
    const val ACTION_TAKEN = "com.iankaranja.loop.action.TAKEN"
    const val ACTION_SNOOZE = "com.iankaranja.loop.action.SNOOZE"
    const val ACTION_SKIP = "com.iankaranja.loop.action.SKIP"

    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_REMINDER_TIME_ID = "extra_reminder_time_id"
    const val EXTRA_SCHEDULED_AT = "extra_scheduled_at"
}
