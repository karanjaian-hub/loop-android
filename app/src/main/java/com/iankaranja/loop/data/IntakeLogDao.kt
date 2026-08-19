package com.iankaranja.loop.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface IntakeLogDao {
    @Insert
    suspend fun insert(log: IntakeLog): Long

    @Update
    suspend fun update(log: IntakeLog)

    @Query("SELECT * FROM intake_logs WHERE taskId = :taskId AND scheduledAtEpochMillis = :scheduledAt LIMIT 1")
    suspend fun findByOccurrence(taskId: Long, scheduledAt: Long): IntakeLog?

    @Query("SELECT * FROM intake_logs WHERE scheduledAtEpochMillis BETWEEN :from AND :to")
    fun observeLogsBetween(from: Long, to: Long): Flow<List<IntakeLog>>

    @Query("SELECT COUNT(*) FROM intake_logs WHERE status = 'TAKEN' AND scheduledAtEpochMillis BETWEEN :from AND :to")
    suspend fun countTaken(from: Long, to: Long): Int

    // "Resolved" = any outcome that isn't still PENDING -- the denominator
    // for adherence %. A dose still waiting inside its grace window
    // shouldn't count against the person yet.
    @Query("SELECT COUNT(*) FROM intake_logs WHERE status != 'PENDING' AND scheduledAtEpochMillis BETWEEN :from AND :to")
    suspend fun countResolved(from: Long, to: Long): Int

    // Used by Phase 3.3's MissedDoseWorker: any PENDING row whose
    // scheduled time is far enough in the past that its grace window has
    // definitely elapsed.
    @Query("SELECT * FROM intake_logs WHERE status = 'PENDING' AND scheduledAtEpochMillis < :graceDeadline")
    suspend fun getOverduePending(graceDeadline: Long): List<IntakeLog>
}
