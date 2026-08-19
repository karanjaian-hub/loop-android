package com.iankaranja.loop.data

import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class TaskRepository @Inject constructor(
    private val taskDao: TaskDao,
    private val intakeLogDao: IntakeLogDao
) {
    fun observeActiveTasks(): Flow<List<Task>> = taskDao.observeActiveTasks()

    fun observeLogsBetween(from: Long, to: Long): Flow<List<IntakeLog>> =
        intakeLogDao.observeLogsBetween(from, to)

    suspend fun adherencePercent(from: Long, to: Long): Double {
        val resolved = intakeLogDao.countResolved(from, to)
        if (resolved == 0) return 0.0

        val taken = intakeLogDao.countTaken(from, to)
        return (taken.toDouble() / resolved.toDouble()) * 100.0
    }

    suspend fun createTask(task: Task, times: List<Int>): Long {
        val taskId = taskDao.insert(task)
        val reminderTimes = times.map { minuteOfDay ->
            ReminderTime(taskId = taskId, minuteOfDay = minuteOfDay)
        }
        taskDao.insertReminderTimes(reminderTimes)
        return taskId
    }

    suspend fun deactivateTask(taskId: Long) = taskDao.deactivateTask(taskId)

    // Distinct from AlarmActionReceiver's Taken handling: that responds to
    // a specific scheduled occurrence firing a reminder. This is a manual
    // "I did this right now" tap from the Today list, with no
    // corresponding PENDING row to resolve -- so it inserts a fresh TAKEN
    // log directly rather than looking one up. Both paths converge on the
    // same refill/dose-count decrement logic, since either way a dose was
    // genuinely consumed.
    suspend fun markTaskDoneNow(task: Task) {
        val now = System.currentTimeMillis()
        intakeLogDao.insert(
            IntakeLog(taskId = task.id, scheduledAtEpochMillis = now, status = IntakeStatus.TAKEN, respondedAtEpochMillis = now)
        )
        if (task.type == TaskType.MEDICATION) {
            taskDao.decrementRefillCount(task.id)
            taskDao.decrementDoseCount(task.id)
        }
    }
}
