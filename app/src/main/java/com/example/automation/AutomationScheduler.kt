package com.example.automation

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.models.ScheduleSlot
import com.example.settings.StudioSettingsState
import com.example.utils.DateTimeUtils
import java.util.Calendar
import java.util.concurrent.TimeUnit

object AutomationScheduler {

    private const val PERIODIC_RECOVERY_WORK = "islamic_studio_daily_recovery"
    const val KEY_SLOT_NAME = "slot_name"
    const val KEY_TARGET_DATE = "target_date"
    const val KEY_JOB_ID = "job_id"

    fun syncSchedule(context: Context, settings: StudioSettingsState) {
        val workManager = WorkManager.getInstance(context)
        if (!settings.automationEnabled) {
            workManager.cancelUniqueWork(PERIODIC_RECOVERY_WORK)
            workManager.cancelAllWorkByTag("daily_slot_job")
            return
        }

        // Schedule next occurrence for Slot 1 (default 9:00 AM) and Slot 2 (default 8:00 PM)
        scheduleSlotWork(
            workManager = workManager,
            slot = ScheduleSlot.SLOT_MORNING,
            hour = settings.firstTimeHour,
            minute = settings.firstTimeMinute
        )
        scheduleSlotWork(
            workManager = workManager,
            slot = ScheduleSlot.SLOT_EVENING,
            hour = settings.secondTimeHour,
            minute = settings.secondTimeMinute
        )

        // Daily PeriodicWorkRequest recovery guard to catch missed runs after Doze/reboot
        val recoveryConstraints = Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .setRequiresStorageNotLow(true)
            .build()

        val periodicRequest = PeriodicWorkRequestBuilder<DailyGenerationWorker>(24, TimeUnit.HOURS)
            .setConstraints(recoveryConstraints)
            .setInputData(
                workDataOf(
                    KEY_SLOT_NAME to ScheduleSlot.SLOT_MORNING.name,
                    KEY_TARGET_DATE to "",
                    KEY_JOB_ID to "recovery"
                )
            )
            .build()

        workManager.enqueueUniquePeriodicWork(
            PERIODIC_RECOVERY_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            periodicRequest
        )
    }

    fun scheduleSlotWork(
        workManager: WorkManager,
        slot: ScheduleSlot,
        hour: Int,
        minute: Int
    ) {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (!after(now)) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val delayMs = (target.timeInMillis - now.timeInMillis).coerceAtLeast(10_000L)
        val dateKey = DateTimeUtils.todayDateKey(target.timeInMillis)
        val uniqueName = "daily_video_${dateKey}_${slot.name}"

        val constraints = Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .setRequiresStorageNotLow(true)
            .build()

        val request = OneTimeWorkRequestBuilder<DailyGenerationWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
            .addTag("daily_slot_job")
            .setInputData(
                workDataOf(
                    KEY_SLOT_NAME to slot.name,
                    KEY_TARGET_DATE to dateKey,
                    KEY_JOB_ID to uniqueName
                )
            )
            .build()

        workManager.enqueueUniqueWork(uniqueName, ExistingWorkPolicy.KEEP, request)
    }
}
