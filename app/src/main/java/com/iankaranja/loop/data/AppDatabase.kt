package com.iankaranja.loop.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration

@Database(
    entities = [Task::class, ReminderTime::class, IntakeLog::class],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun intakeLogDao(): IntakeLogDao

    companion object {
        // Deliberately empty for now -- version 1 has no prior schema to
        // migrate from. When a real schema change happens, a Migration
        // object gets added here, e.g.:
        //
        // val MIGRATION_1_2 = object : Migration(1, 2) {
        //     override fun migrate(db: SupportSQLiteDatabase) {
        //         db.execSQL("ALTER TABLE tasks ADD COLUMN newField TEXT")
        //     }
        // }
        //
        // and registered in DatabaseModule (Phase 2.2) via
        // .addMigrations(MIGRATION_1_2). fallbackToDestructiveMigration()
        // must never appear anywhere in this class -- see Phase 2's
        // opening constraint on not silently wiping medication history.
        val MIGRATIONS: Array<Migration> = arrayOf()
    }
}
