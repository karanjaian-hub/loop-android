package com.iankaranja.loop.di

import android.content.Context
import androidx.room.Room
import com.iankaranja.loop.data.AppDatabase
import com.iankaranja.loop.data.IntakeLogDao
import com.iankaranja.loop.data.TaskDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(context, AppDatabase::class.java, "loop.db")
            // Registering MIGRATIONS (currently empty) here, rather than
            // calling fallbackToDestructiveMigration(), is what makes a
            // future schema bump fail loudly with a clear
            // IllegalStateException if a migration is missing -- instead
            // of silently deleting every row in the database. That
            // loud failure is the intended behavior, not a bug to
            // suppress.
            .addMigrations(*AppDatabase.MIGRATIONS)
            .build()
    }

    @Provides
    fun provideTaskDao(database: AppDatabase): TaskDao = database.taskDao()

    @Provides
    fun provideIntakeLogDao(database: AppDatabase): IntakeLogDao = database.intakeLogDao()
}
