package com.example.repositories

import android.content.Context
import android.net.Uri
import com.example.ai.AiContentGenerator
import com.example.ai.AiResult
import com.example.automation.AutomationScheduler
import com.example.content.ContentSelectionEngine
import com.example.content.ContentSelectionResult
import com.example.content.SeedContentProvider
import com.example.database.AutomationJobLogEntity
import com.example.database.GeneratedVideoEntity
import com.example.database.IslamicContentEntity
import com.example.database.StudioDatabase
import com.example.database.VideoTemplateEntity
import com.example.models.AiProviderType
import com.example.models.ContentSourceMode
import com.example.models.RenderStage
import com.example.models.ScheduleSlot
import com.example.models.VideoQuality
import com.example.notifications.StudioNotificationHelper
import com.example.settings.StudioPreferences
import com.example.settings.StudioSettingsState
import com.example.storage.BackupRestoreManager
import com.example.storage.MediaExportManager
import com.example.utils.DateTimeUtils
import com.example.utils.StorageHelper
import com.example.utils.StudioError
import com.example.video.VideoRenderEngine
import com.example.video.VideoRenderOutcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import java.io.File

data class RenderProgressState(
    val stage: RenderStage = RenderStage.IDLE,
    val progress: Float = 0f,
    val statusMessageBn: String = ""
)

class StudioRepository(private val context: Context) {

    private val db = StudioDatabase.getInstance(context)
    private val contentDao = db.islamicContentDao()
    private val templateDao = db.videoTemplateDao()
    private val videoDao = db.generatedVideoDao()
    private val jobLogDao = db.automationJobLogDao()

    val preferences = StudioPreferences(context)
    private val aiGenerator = AiContentGenerator(context)
    private val contentSelector = ContentSelectionEngine(contentDao, videoDao, aiGenerator)
    private val renderEngine = VideoRenderEngine(context)
    private val backupManager = BackupRestoreManager(context, contentDao, templateDao, preferences)

    private val _renderProgress = MutableStateFlow(RenderProgressState())
    val renderProgress: StateFlow<RenderProgressState> = _renderProgress.asStateFlow()

    val settingsFlow: Flow<StudioSettingsState> = preferences.settingsFlow
    val allContentsFlow: Flow<List<IslamicContentEntity>> = contentDao.observeAll()
    val approvedContentCountFlow: Flow<Int> = contentDao.observeApprovedCount()
    val unusedContentCountFlow: Flow<Int> = contentDao.observeUnusedCount()
    val pendingAiDraftCountFlow: Flow<Int> = contentDao.observePendingApprovalCount()
    val allTemplatesFlow: Flow<List<VideoTemplateEntity>> = templateDao.observeAll()
    val defaultTemplateFlow: Flow<VideoTemplateEntity?> = templateDao.observeDefault()
    val allVideosFlow: Flow<List<GeneratedVideoEntity>> = videoDao.observeAll()
    val recentJobLogsFlow: Flow<List<AutomationJobLogEntity>> = jobLogDao.observeRecentLogs()

    fun observeTodayVideoCount(): Flow<Int> = videoDao.observeCountForDate(DateTimeUtils.todayDateKey())

    suspend fun ensureSeededIfEmpty() {
        if (templateDao.getAllOnce().isEmpty()) {
            templateDao.insertAll(SeedContentProvider.defaultTemplates())
        }
        if (contentDao.getAllApproved().isEmpty() && contentDao.getPendingAiDrafts().isEmpty()) {
            contentDao.insertAll(SeedContentProvider.defaultContents())
        }
    }

    suspend fun toggleAutomation(enabled: Boolean) {
        preferences.setAutomationEnabled(enabled)
        val updated = preferences.getCurrent()
        AutomationScheduler.syncSchedule(context, updated)
    }

    suspend fun updateScheduleTimes(firstHour: Int, firstMin: Int, secondHour: Int, secondMin: Int) {
        preferences.setScheduleTimes(firstHour, firstMin, secondHour, secondMin)
        val updated = preferences.getCurrent()
        if (updated.automationEnabled) {
            AutomationScheduler.syncSchedule(context, updated)
        }
    }

    suspend fun updateContentSourceMode(mode: ContentSourceMode) = preferences.setContentSourceMode(mode)
    suspend fun updateAllowRepetition(allow: Boolean) = preferences.setAllowRepetition(allow)
    suspend fun updateRequireAiApproval(require: Boolean) = preferences.setRequireAiApproval(require)
    suspend fun updateVideoDuration(seconds: Int) = preferences.setVideoDuration(seconds)
    suspend fun updateVideoQuality(quality: VideoQuality) = preferences.setVideoQuality(quality)
    suspend fun updateFonts(bengaliKey: String, arabicKey: String) = preferences.setFonts(bengaliKey, arabicKey)
    suspend fun updateBackgroundMusicUri(uri: String) = preferences.setBackgroundMusicUri(uri)
    suspend fun updateNotificationsEnabled(enabled: Boolean) = preferences.setNotificationsEnabled(enabled)
    suspend fun updateDarkMode(dark: Boolean) = preferences.setDarkMode(dark)

    suspend fun saveAiConfig(
        enabled: Boolean,
        provider: AiProviderType,
        apiKey: String,
        baseUrl: String,
        modelName: String,
        topicFocus: String
    ) {
        preferences.updateAiConfig(enabled, provider, apiKey, baseUrl, modelName, topicFocus)
    }

    suspend fun testAiConnection(): AiResult<String> {
        val current = preferences.getCurrent()
        val result = aiGenerator.testConnection(current)
        when (result) {
            is AiResult.Success -> preferences.setAiConnectionResult(true, result.data)
            is AiResult.Failure -> preferences.setAiConnectionResult(false, result.error.userMessageBn)
        }
        return result
    }

    suspend fun generateAiDraftsNow(): AiResult<Int> {
        val settings = preferences.getCurrent()
        val existingHashes = contentDao.observeAll().first().map { it.contentHash }.toSet()
        return when (val res = aiGenerator.generateDailyDrafts(settings, existingHashes, count = 2)) {
            is AiResult.Success -> {
                res.data.forEach { contentDao.insert(it) }
                preferences.setAiConnectionResult(true, "সফলভাবে ${res.data.size}টি খসড়া তৈরি হয়েছে")
                AiResult.Success(res.data.size)
            }
            is AiResult.Failure -> {
                preferences.setAiConnectionResult(false, res.error.userMessageBn)
                res
            }
        }
    }

    suspend fun saveContent(entity: IslamicContentEntity): Result<Long> = runCatching {
        val validated = contentSelector.validateReligiousAccuracy(
            entity.copy(contentHash = DateTimeUtils.sha256(entity.bengaliText))
        )
        contentDao.insert(validated)
    }

    suspend fun approveAiDraft(id: Long) = contentDao.approveContent(id)

    suspend fun deleteContent(entity: IslamicContentEntity) = contentDao.delete(entity)

    suspend fun resetUsedLibraryFlags() = contentDao.resetAllUsedFlags()

    suspend fun saveTemplate(template: VideoTemplateEntity, setAsDefault: Boolean): Long {
        if (setAsDefault) {
            templateDao.clearDefaultFlags()
        }
        val toSave = template.copy(isDefault = setAsDefault, updatedAt = System.currentTimeMillis())
        return templateDao.insert(toSave)
    }

    suspend fun setDefaultTemplate(id: Long) {
        templateDao.clearDefaultFlags()
        templateDao.setDefaultById(id)
    }

    suspend fun generateVideoNow(
        specificContent: IslamicContentEntity? = null,
        specificTemplate: VideoTemplateEntity? = null,
        slot: ScheduleSlot = ScheduleSlot.MANUAL
    ): Result<GeneratedVideoEntity> {
        if (_renderProgress.value.stage in listOf(
                RenderStage.PREPARING_CONTENT,
                RenderStage.LOADING_TEMPLATE,
                RenderStage.RENDERING_VIDEO,
                RenderStage.SAVING_OUTPUT
            )
        ) {
            return Result.failure(IllegalStateException("একটি ভিডিও ইতিমধ্যে রেন্ডার হচ্ছে।"))
        }

        val settings = preferences.getCurrent()
        val todayKey = DateTimeUtils.todayDateKey()

        _renderProgress.value = RenderProgressState(RenderStage.PREPARING_CONTENT, 0.08f, RenderStage.PREPARING_CONTENT.labelBn)

        if (!StorageHelper.hasEnoughStorage(context)) {
            val err = StudioError.InsufficientStorage
            _renderProgress.value = RenderProgressState(RenderStage.FAILED, 0f, err.userMessageBn)
            return Result.failure(IllegalStateException(err.userMessageBn))
        }

        val contentToRender = if (specificContent != null) {
            contentSelector.validateReligiousAccuracy(specificContent)
        } else {
            when (val sel = contentSelector.selectNextContentForSlot(settings, todayKey, slot)) {
                is ContentSelectionResult.Selected -> sel.content
                is ContentSelectionResult.Unavailable -> {
                    _renderProgress.value = RenderProgressState(RenderStage.FAILED, 0f, sel.error.userMessageBn)
                    return Result.failure(IllegalStateException(sel.error.userMessageBn))
                }
            }
        }

        _renderProgress.value = RenderProgressState(RenderStage.LOADING_TEMPLATE, 0.15f, RenderStage.LOADING_TEMPLATE.labelBn)
        val template = specificTemplate ?: templateDao.getDefaultTemplate()
            ?: SeedContentProvider.defaultTemplates().first().also { templateDao.insert(it) }

        _renderProgress.value = RenderProgressState(RenderStage.RENDERING_VIDEO, 0.2f, "MP4 ভিডিও রেন্ডার হচ্ছে...")

        val outcome = renderEngine.renderVideo(
            template = template,
            content = contentToRender,
            quality = settings.videoQuality,
            durationSecondsOverride = settings.videoDurationSeconds,
            musicUriOverride = settings.backgroundMusicUri.ifBlank { template.musicUri }
        ) { progress ->
            _renderProgress.value = RenderProgressState(
                stage = RenderStage.RENDERING_VIDEO,
                progress = 0.2f + (progress * 0.72f),
                statusMessageBn = "ভিডিও এনকোডিং ${(progress * 100).toInt()}%"
            )
        }

        return when (outcome) {
            is VideoRenderOutcome.Success -> {
                _renderProgress.value = RenderProgressState(RenderStage.SAVING_OUTPUT, 0.95f, RenderStage.SAVING_OUTPUT.labelBn)
                val now = System.currentTimeMillis()
                val slotToRecord = if (slot == ScheduleSlot.MANUAL) {
                    if (!videoDao.isSlotCompletedForDate(todayKey, ScheduleSlot.SLOT_MORNING.name)) {
                        ScheduleSlot.SLOT_MORNING.name
                    } else if (!videoDao.isSlotCompletedForDate(todayKey, ScheduleSlot.SLOT_EVENING.name)) {
                        ScheduleSlot.SLOT_EVENING.name
                    } else {
                        ScheduleSlot.MANUAL.name
                    }
                } else {
                    slot.name
                }

                val entity = GeneratedVideoEntity(
                    title = contentToRender.title,
                    filePath = outcome.outputFile.absolutePath,
                    thumbnailPath = outcome.thumbnailFile.absolutePath,
                    dateKey = todayKey,
                    slotKey = slotToRecord,
                    category = contentToRender.category,
                    contentId = contentToRender.id,
                    contentHash = contentToRender.contentHash,
                    contentSourceType = contentToRender.sourceType,
                    contentOriginLabel = if (contentToRender.isAiGenerated) "AI খসড়া" else "লোকাল লাইব্রেরি",
                    templateId = template.id,
                    durationSeconds = outcome.durationSeconds,
                    width = outcome.width,
                    height = outcome.height,
                    fileSizeBytes = outcome.fileSizeBytes,
                    status = "COMPLETED",
                    createdAt = now
                )
                val insertedId = videoDao.insert(entity)
                if (contentToRender.id > 0) {
                    contentDao.markUsed(contentToRender.id, now)
                }
                preferences.setLastGenerationTime(now)

                val savedEntity = entity.copy(id = insertedId)
                val todayCount = videoDao.getCompletedCountForDate(todayKey)
                if (settings.notificationsEnabled) {
                    if (todayCount == 1) {
                        StudioNotificationHelper.notifyFirstVideoCompleted(context, savedEntity.title)
                    } else if (todayCount == 2) {
                        StudioNotificationHelper.notifySecondVideoCompleted(context, savedEntity.title)
                    }
                }

                _renderProgress.value = RenderProgressState(RenderStage.COMPLETED, 1f, "ভিডিও তৈরি সম্পন্ন!")
                Result.success(savedEntity)
            }

            is VideoRenderOutcome.Failure -> {
                _renderProgress.value = RenderProgressState(RenderStage.FAILED, 0f, outcome.error.userMessageBn)
                Result.failure(IllegalStateException(outcome.error.userMessageBn))
            }
        }
    }

    fun resetRenderProgress() {
        _renderProgress.value = RenderProgressState()
    }

    suspend fun regenerateVideo(video: GeneratedVideoEntity): Result<GeneratedVideoEntity> {
        val content = contentDao.getById(video.contentId)
            ?: return Result.failure(IllegalStateException("মূল কনটেন্টটি লাইব্রেরি থেকে মুছে ফেলা হয়েছে।"))
        val template = templateDao.getById(video.templateId) ?: templateDao.getDefaultTemplate()
        return generateVideoNow(specificContent = content, specificTemplate = template, slot = ScheduleSlot.MANUAL)
    }

    suspend fun exportVideoToGallery(video: GeneratedVideoEntity): Result<Uri> {
        val res = MediaExportManager.exportToGallery(context, File(video.filePath), video.title)
        res.onSuccess { uri ->
            videoDao.update(video.copy(mediaStoreUri = uri.toString()))
        }
        return res
    }

    suspend fun deleteVideo(video: GeneratedVideoEntity) {
        runCatching { File(video.filePath).delete() }
        if (video.thumbnailPath.isNotBlank()) {
            runCatching { File(video.thumbnailPath).delete() }
        }
        videoDao.delete(video)
    }

    suspend fun exportBackup(uri: Uri): Result<Int> = backupManager.exportBackupToUri(uri)
    suspend fun importBackup(uri: Uri): Result<Pair<Int, Int>> = backupManager.importBackupFromUri(uri)
}
