package com.iankaranja.loop.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,

    val type: TaskType,
    val title: String,
    val notes: String? = null,

    val recurrenceType: RecurrenceType,
    // Bit 0 = Monday ... bit 6 = Sunday. Only meaningful when
    // recurrenceType == SPECIFIC_DAYS; RecurrenceCalculator (Phase 3.1)
    // ignores this field for every other recurrence type.
    val daysOfWeekMask: Int = 0,
    // Only meaningful when recurrenceType == INTERVAL_HOURS.
    val intervalHours: Int? = null,
    // Only meaningful for short medication courses with a fixed number of
    // doses remaining (e.g. a 7-day antibiotic course) rather than an
    // open-ended daily schedule.
    val doseCountRemaining: Int? = null,

    val active: Boolean = true,
    val soundUri: String? = null,
    val escalate: Boolean = false,
    val graceMinutes: Int = 30,

    // ---- Medication-only fields below; always null when type == GENERAL ----
    val dosage: String? = null,
    val form: String? = null,
    val refillCount: Int? = null,
    val refillThreshold: Int? = null,
    val expiryDateEpochMillis: Long? = null,
    val labelPhotoPath: String? = null
)
