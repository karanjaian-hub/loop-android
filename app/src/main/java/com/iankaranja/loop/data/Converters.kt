package com.iankaranja.loop.data

import androidx.room.TypeConverter

// Room can only persist primitive types + a few built-ins directly --
// enums need an explicit two-way mapping to a String it can store as a
// TEXT column. Storing the enum's name() rather than its ordinal is a
// deliberate choice: if TaskType's declaration order ever changes,
// ordinal-based storage would silently corrupt every existing row's
// meaning, while name-based storage survives a reorder untouched.
class Converters {
    @TypeConverter
    fun fromTaskType(value: TaskType): String = value.name

    @TypeConverter
    fun toTaskType(value: String): TaskType = TaskType.valueOf(value)

    @TypeConverter
    fun fromRecurrenceType(value: RecurrenceType): String = value.name

    @TypeConverter
    fun toRecurrenceType(value: String): RecurrenceType = RecurrenceType.valueOf(value)

    @TypeConverter
    fun fromIntakeStatus(value: IntakeStatus): String = value.name

    @TypeConverter
    fun toIntakeStatus(value: String): IntakeStatus = IntakeStatus.valueOf(value)
}
