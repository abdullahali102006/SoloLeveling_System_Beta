package com.hunter.system.system

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.hunter.system.data.SystemEngine
import com.hunter.system.data.SystemRepository
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/**
 * One worker class, three jobs:
 *  - MODE_CHECK    : hourly periodic day-rollover / penalty enforcement
 *  - MODE_MIDNIGHT : fires just after 00:00 so the penalty lands right at the day boundary
 *  - MODE_WARNING  : fires at 22:00 and warns if any daily quest is still incomplete
 */
class PenaltyCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repository = SystemRepository(applicationContext)
        val mode = inputData.getString(KEY_MODE) ?: MODE_CHECK
        return try {
            runPenaltyCheck(applicationContext, repository)
            when (mode) {
                MODE_WARNING -> {
                    val save = repository.current()
                    val today = LocalDate.now().toString()
                    val incomplete = save.quests.count { !it.isComplete }
                    if (save.settings.warningEnabled &&
                        !save.penalty.active &&
                        save.questDate == today &&
                        save.lastClearDate != today &&
                        incomplete > 0
                    ) {
                        NotificationHelper.showWarning(applicationContext, incomplete)
                    }
                    SystemScheduler.scheduleWarning(applicationContext, save.settings.warningEnabled, fromWorker = true)
                }
                MODE_MIDNIGHT -> SystemScheduler.scheduleMidnight(applicationContext, fromWorker = true)
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val KEY_MODE = "mode"
        const val MODE_CHECK = "check"
        const val MODE_MIDNIGHT = "midnight"
        const val MODE_WARNING = "warning"

        /** Shared with the ViewModel: runs the rollover and alerts if the penalty was just triggered. */
        suspend fun runPenaltyCheck(context: Context, repository: SystemRepository): Boolean {
            var triggered = false
            var taskTitle: String? = null
            repository.update { save ->
                val result = SystemEngine.rollover(save, LocalDate.now())
                triggered = result.penaltyTriggered
                taskTitle = result.data.penalty.task?.title
                result.data
            }
            if (triggered) NotificationHelper.showPenalty(context, taskTitle ?: "Penalty Quest")
            return triggered
        }
    }
}

object SystemScheduler {

    private const val WORK_PERIODIC = "system_penalty_periodic"
    private const val WORK_MIDNIGHT = "system_penalty_midnight"
    private const val WORK_WARNING = "system_warning_2200"

    private val WARNING_TIME: LocalTime = LocalTime.of(22, 0)
    private val MIDNIGHT_TIME: LocalTime = LocalTime.of(0, 0, 30)

    fun scheduleAll(context: Context, warningEnabled: Boolean) {
        schedulePeriodic(context)
        scheduleMidnight(context, fromWorker = false)
        scheduleWarning(context, warningEnabled, fromWorker = false)
    }

    fun schedulePeriodic(context: Context) {
        val request = PeriodicWorkRequestBuilder<PenaltyCheckWorker>(1, TimeUnit.HOURS)
            .setInputData(workDataOf(PenaltyCheckWorker.KEY_MODE to PenaltyCheckWorker.MODE_CHECK))
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK_PERIODIC, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /**
     * From the app we use KEEP so a cold start (which also happens when WorkManager wakes the
     * process to run this very job) never cancels a pending run. From inside the worker we
     * append the next run after the current one.
     */
    fun scheduleMidnight(context: Context, fromWorker: Boolean) {
        val request = OneTimeWorkRequestBuilder<PenaltyCheckWorker>()
            .setInitialDelay(millisUntil(MIDNIGHT_TIME), TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(PenaltyCheckWorker.KEY_MODE to PenaltyCheckWorker.MODE_MIDNIGHT))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_MIDNIGHT,
            if (fromWorker) ExistingWorkPolicy.APPEND_OR_REPLACE else ExistingWorkPolicy.KEEP,
            request
        )
    }

    fun scheduleWarning(context: Context, enabled: Boolean, fromWorker: Boolean) {
        val workManager = WorkManager.getInstance(context)
        if (!enabled) {
            workManager.cancelUniqueWork(WORK_WARNING)
            return
        }
        val request = OneTimeWorkRequestBuilder<PenaltyCheckWorker>()
            .setInitialDelay(millisUntil(WARNING_TIME), TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(PenaltyCheckWorker.KEY_MODE to PenaltyCheckWorker.MODE_WARNING))
            .build()
        workManager.enqueueUniqueWork(
            WORK_WARNING,
            if (fromWorker) ExistingWorkPolicy.APPEND_OR_REPLACE else ExistingWorkPolicy.KEEP,
            request
        )
    }

    /** Called when the user toggles the 10 PM warning in Settings. */
    fun rescheduleWarning(context: Context, enabled: Boolean) {
        val workManager = WorkManager.getInstance(context)
        workManager.cancelUniqueWork(WORK_WARNING)
        if (enabled) {
            val request = OneTimeWorkRequestBuilder<PenaltyCheckWorker>()
                .setInitialDelay(millisUntil(WARNING_TIME), TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(PenaltyCheckWorker.KEY_MODE to PenaltyCheckWorker.MODE_WARNING))
                .build()
            workManager.enqueueUniqueWork(WORK_WARNING, ExistingWorkPolicy.REPLACE, request)
        }
    }

    private fun millisUntil(time: LocalTime): Long {
        val now = LocalDateTime.now()
        var target = now.toLocalDate().atTime(time)
        if (!target.isAfter(now)) target = target.plusDays(1)
        return Duration.between(now, target).toMillis().coerceAtLeast(1_000L)
    }
}
