package com.example.automation

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.ai.AiContentGenerator
import com.example.content.ContentSelectionEngine
import com.example.content.ContentSelectionResult
import com.example.database.AutomationJobLogEntity
import com.example.database.GeneratedVideoEntity
import com.example.database.StudioDatabase
import com.example.models.ScheduleSlot
import com.example.notifications.StudioNotificationHelper
import com.example.settings.StudioPreferences
import com.example.utils.DateTimeUtils
import com.example.utils.StorageHelper
import com.example.utils.StudioError
import com.example.video.VideoRenderEngine
import com.example.video.VideoRenderOutcome

class DailyGenerationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = StudioDatabase.getInstance(applicationContext)
        val preferences = StudioPreferences(applicationContext)
        val settings = preferences.getCurrent()

        // 1. Check automation settings
        if (!settings.automationEnabled) {
            return Result.success()
        }

        val todayKey = DateTimeUtils.todayDateKey()
        val rawSlot = inputData.getString(AutomationScheduler.KEY_SLOT_NAME)
            ?.let { runCatching { ScheduleSlot.valueOf(it) }.getOrNull() }
            ?: ScheduleSlot.SLOT_MORNING

        val jobId = inputData.getString(AutomationScheduler.KEY_JOB_ID)
            ?.takeIf { it.isNotBlank() && it != "recovery" }
            ?: "daily_video_${todayKey}_${rawSlot.name}"

        val jobLogDao = db.automationJobLogDao()
        val videoDao = db.generatedVideoDao()
        val contentDao = db.islamicContentDao()
        val templateDao = db.videoTemplateDao()

        // Prevent duplicate work or exceeding daily target of 2 videos
        val todayCount = videoDao.getCompletedCountForDate(todayKey)
        if (todayCount >= 2) {
            rescheduleNextDay(settings, rawSlot)
            return Result.success()
        }

        val effectiveSlot = when {
            !videoDao.isSlotCompletedForDate(todayKey, ScheduleSlot.SLOT_MORNING.name) -> ScheduleSlot.SLOT_MORNING
            !videoDao.isSlotCompletedForDate(todayKey, ScheduleSlot.SLOT_EVENING.name) -> ScheduleSlot.SLOT_EVENING
            else -> {
                rescheduleNextDay(settings, rawSlot)
                return Result.success()
            }
        }

        jobLogDao.upsert(
            AutomationJobLogEntity(
                jobId = jobId,
                dateKey = todayKey,
                slotKey = effectiveSlot.name,
                status = "RUNNING",
                message = "ভিডিও প্রস্তুতি শুরু হয়েছে"
            )
        )

        // 2. Check storage
        if (!StorageHelper.hasEnoughStorage(applicationContext)) {
            val err = StudioError.InsufficientStorage
            logFailure(jobLogDao, jobId, todayKey, effectiveSlot.name, err.userMessageBn)
            if (settings.notificationsEnabled) {
                StudioNotificationHelper.notifyGenerationFailed(applicationContext, err.userMessageBn)
            }
            return Result.failure()
        }

        // 3-5. Select or generate content + check duplicates + validate religious source info
        val selector = ContentSelectionEngine(contentDao, videoDao, AiContentGenerator(applicationContext))
        val selected = when (val result = selector.selectNextContentForSlot(settings, todayKey, effectiveSlot)) {
            is ContentSelectionResult.Selected -> {
                if (result.fallbackNoticeBn != null && settings.notificationsEnabled) {
                    StudioNotificationHelper.notifyAiUnavailable(applicationContext, result.fallbackNoticeBn)
                }
                result.content
            }
            is ContentSelectionResult.Unavailable -> {
                logFailure(jobLogDao, jobId, todayKey, effectiveSlot.name, result.error.userMessageBn)
                if (settings.notificationsEnabled) {
                    when (result.error) {
                        is StudioError.NoInternet,
                        is StudioError.InvalidApiKey,
                        is StudioError.AiRateLimitReached ->
                            StudioNotificationHelper.notifyAiUnavailable(applicationContext, result.error.userMessageBn)
                        is StudioError.EmptyLibrary ->
                            StudioNotificationHelper.notifyInsufficientContent(applicationContext, result.error.userMessageBn)
                        else ->
                            StudioNotificationHelper.notifyInsufficientContent(applicationContext, result.error.userMessageBn)
                    }
                }
                rescheduleNextDay(settings, effectiveSlot)
                return Result.failure()
            }
        }

        // 6. Load saved default template
        val template = templateDao.getDefaultTemplate()
        if (template == null) {
            val msg = "কোনো ডিফল্ট ভিডিও টেমপ্লেট পাওয়া যায়নি।"
            logFailure(jobLogDao, jobId, todayKey, effectiveSlot.name, msg)
            if (settings.notificationsEnabled) {
                StudioNotificationHelper.notifyGenerationFailed(applicationContext, msg)
            }
            return Result.failure()
        }

        // 7-9. Render MP4 video and save
        val renderEngine = VideoRenderEngine(applicationContext)
        val outcome = renderEngine.renderVideo(
            template = template,
            content = selected,
            quality = settings.videoQuality,
            durationSecondsOverride = settings.videoDurationSeconds,
            musicUriOverride = settings.backgroundMusicUri
        )

        return when (outcome) {
            is VideoRenderOutcome.Success -> {
                val now = System.currentTimeMillis()
                videoDao.insert(
                    GeneratedVideoEntity(
                        title = selected.title,
                        filePath = outcome.outputFile.absolutePath,
                        thumbnailPath = outcome.thumbnailFile.absolutePath,
                        dateKey = todayKey,
                        slotKey = effectiveSlot.name,
                        category = selected.category,
                        contentId = selected.id,
                        contentHash = selected.contentHash,
                        contentSourceType = selected.sourceType,
                        contentOriginLabel = if (selected.isAiGenerated) "AI খসড়া" else "লোকাল লাইব্রেরি",
                        templateId = template.id,
                        durationSeconds = outcome.durationSeconds,
                        width = outcome.width,
                        height = outcome.height,
                        fileSizeBytes = outcome.fileSizeBytes,
                        status = "COMPLETED",
                        createdAt = now
                    )
                )
                contentDao.markUsed(selected.id, now)
                preferences.setLastGenerationTime(now)

                jobLogDao.upsert(
                    AutomationJobLogEntity(
                        jobId = jobId,
                        dateKey = todayKey,
                        slotKey = effectiveSlot.name,
                        status = "COMPLETED",
                        message = "সফলভাবে সম্পন্ন: ${selected.title}",
                        contentHash = selected.contentHash,
                        completedAt = now
                    )
                )

                val updatedCount = videoDao.getCompletedCountForDate(todayKey)
                if (settings.notificationsEnabled) {
                    if (updatedCount >= 2) {
                        StudioNotificationHelper.notifySecondVideoCompleted(applicationContext, selected.title)
                    } else {
                        StudioNotificationHelper.notifyFirstVideoCompleted(applicationContext, selected.title)
                    }
                }

                rescheduleNextDay(settings, effectiveSlot)
                Result.success()
            }

            is VideoRenderOutcome.Failure -> {
                logFailure(jobLogDao, jobId, todayKey, effectiveSlot.name, outcome.error.userMessageBn)
                if (runAttemptCount < 2) {
                    Result.retry()
                } else {
                    if (settings.notificationsEnabled) {
                        StudioNotificationHelper.notifyGenerationFailed(applicationContext, outcome.error.userMessageBn)
                    }
                    rescheduleNextDay(settings, effectiveSlot)
                    Result.failure()
                }
            }
        }
    }

    private suspend fun logFailure(
        dao: com.example.database.AutomationJobLogDao,
        jobId: String,
        dateKey: String,
        slotKey: String,
        message: String
    ) {
        dao.upsert(
            AutomationJobLogEntity(
                jobId = jobId,
                dateKey = dateKey,
                slotKey = slotKey,
                status = "FAILED",
                message = message,
                completedAt = System.currentTimeMillis()
            )
        )
    }

    private fun rescheduleNextDay(
        settings: com.example.settings.StudioSettingsState,
        slot: ScheduleSlot
    ) {
        val wm = androidx.work.WorkManager.getInstance(applicationContext)
        when (slot) {
            ScheduleSlot.SLOT_MORNING ->
                AutomationScheduler.scheduleSlotWork(wm, ScheduleSlot.SLOT_MORNING, settings.firstTimeHour, settings.firstTimeMinute)
            ScheduleSlot.SLOT_EVENING ->
                AutomationScheduler.scheduleSlotWork(wm, ScheduleSlot.SLOT_EVENING, settings.secondTimeHour, settings.secondTimeMinute)
            ScheduleSlot.MANUAL -> Unit
        }
    }
}
