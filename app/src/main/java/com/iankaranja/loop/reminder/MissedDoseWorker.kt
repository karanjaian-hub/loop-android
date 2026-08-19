package com.iankaranja.loop.reminder

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.iankaranja.loop.data.IntakeLogDao
import com.iankaranja.loop.data.IntakeStatus
import com.iankaranja.loop.data.TaskDao
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

@HiltWorker
class MissedDoseWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val taskDao: TaskDao,
    private val intakeLogDao: IntakeLogDao
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            checkOverdueDoses()
            Result.success()
        } catch (e: Exception) {
            // Retry rather than fail outright -- a transient DB or
            // scheduling hiccup shouldn't permanently stop future checks
            // from running.
            Result.retry()
        }
    }

    private suspend fun checkOverdueDoses() {
        val now = System.currentTimeMillis()

        // Pulls every PENDING row already at/past its scheduled time --
        // this deliberately over-fetches (some may still be inside their
        // grace window), because grace length varies per task and can't
        // be expressed as a single SQL threshold. The real MISSED decision
        // happens per-row below, against that task's own graceMinutes.
        val duePending = intakeLogDao.getOverduePending(graceDeadline = now)

        for (log in duePending) {
            val task = taskDao.getTask(log.taskId) ?: continue
            val graceDeadline = log.scheduledAtEpochMillis + (task.graceMinutes * 60_000L)

            if (now >= graceDeadline) {
                intakeLogDao.update(log.copy(status = IntakeStatus.MISSED))
            }
        }
    }

    companion object {
        private const val WORK_NAME = "missed_dose_check"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<MissedDoseWorker>(15, TimeUnit.MINUTES).build()
            // KEEP, not REPLACE -- if this is called again (e.g. app
            // restart), an already-scheduled periodic check should not be
            // reset and lose its current cycle position.
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request
            )
        }
    }
}
