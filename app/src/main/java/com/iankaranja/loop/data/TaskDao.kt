package com.iankaranja.loop.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Insert
    suspend fun insert(task: Task): Long

    @Update
    suspend fun update(task: Task)

    @Delete
    suspend fun delete(task: Task)

    @Query("SELECT * FROM tasks WHERE active = 1")
    fun observeActiveTasks(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTask(id: Long): Task?

    @Query("SELECT * FROM tasks WHERE type = 'MEDICATION' AND active = 1")
    suspend fun getActiveMedications(): List<Task>

    // Refill count only ever decrements on a confirmed Taken action
    // (Phase 3.2's AlarmActionReceiver) -- never touched anywhere else.
    @Query("UPDATE tasks SET refillCount = refillCount - 1 WHERE id = :taskId AND refillCount > 0")
    suspend fun decrementRefillCount(taskId: Long)

    @Query("UPDATE tasks SET doseCountRemaining = doseCountRemaining - 1 WHERE id = :taskId AND doseCountRemaining > 0")
    suspend fun decrementDoseCount(taskId: Long)

    @Query("UPDATE tasks SET active = 0 WHERE id = :taskId")
    suspend fun deactivateTask(taskId: Long)

    @Insert
    suspend fun insertReminderTimes(times: List<ReminderTime>)

    @Query("SELECT * FROM reminder_times WHERE taskId = :taskId")
    suspend fun getReminderTimes(taskId: Long): List<ReminderTime>

    @Query("DELETE FROM reminder_times WHERE taskId = :taskId")
    suspend fun deleteReminderTimes(taskId: Long)
}
