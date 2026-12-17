package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.IslamicStudioApp
import com.example.ai.AiResult
import com.example.database.AutomationJobLogEntity
import com.example.database.GeneratedVideoEntity
import com.example.database.IslamicContentEntity
import com.example.database.VideoTemplateEntity
import com.example.models.AiProviderType
import com.example.models.ContentSourceMode
import com.example.models.VideoQuality
import com.example.repositories.RenderProgressState
import com.example.settings.StudioSettingsState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as IslamicStudioApp).repository

    val settings: StateFlow<StudioSettingsState> = repository.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        StudioSettingsState()
    )

    val contents: StateFlow<List<IslamicContentEntity>> = repository.allContentsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val approvedContentCount: StateFlow<Int> = repository.approvedContentCountFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        0
    )

    val unusedContentCount: StateFlow<Int> = repository.unusedContentCountFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        0
    )

    val pendingAiDraftCount: StateFlow<Int> = repository.pendingAiDraftCountFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        0
    )

    val templates: StateFlow<List<VideoTemplateEntity>> = repository.allTemplatesFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val defaultTemplate: StateFlow<VideoTemplateEntity?> = repository.defaultTemplateFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        null
    )

    val videos: StateFlow<List<GeneratedVideoEntity>> = repository.allVideosFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val todayVideoCount: StateFlow<Int> = repository.observeTodayVideoCount().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        0
    )

    val recentJobLogs: StateFlow<List<AutomationJobLogEntity>> = repository.recentJobLogsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val renderProgress: StateFlow<RenderProgressState> = repository.renderProgress

    private val _isTestingAi = MutableStateFlow(false)
    val isTestingAi: StateFlow<Boolean> = _isTestingAi.asStateFlow()

    private val _isGeneratingDrafts = MutableStateFlow(false)
    val isGeneratingDrafts: StateFlow<Boolean> = _isGeneratingDrafts.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    fun emitMessage(msg: String) {
        _snackbarMessages.tryEmit(msg)
    }

    fun toggleAutomation(enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleAutomation(enabled)
            emitMessage(if (enabled) "দৈনিক অটোমেশন চালু হয়েছে" else "অটোমেশন সাময়িকভাবে বিরতি দেওয়া হয়েছে")
        }
    }

    fun updateScheduleTimes(firstH: Int, firstM: Int, secondH: Int, secondM: Int) {
        viewModelScope.launch {
            repository.updateScheduleTimes(firstH, firstM, secondH, secondM)
            emitMessage("সময়সূচি আপডেট করা হয়েছে")
        }
    }

    fun updateContentSourceMode(mode: ContentSourceMode) {
        viewModelScope.launch { repository.updateContentSourceMode(mode) }
    }

    fun updateAllowRepetition(allow: Boolean) {
        viewModelScope.launch { repository.updateAllowRepetition(allow) }
    }

    fun updateRequireAiApproval(require: Boolean) {
        viewModelScope.launch { repository.updateRequireAiApproval(require) }
    }

    fun updateVideoDuration(seconds: Int) {
        viewModelScope.launch { repository.updateVideoDuration(seconds) }
    }

    fun updateVideoQuality(quality: VideoQuality) {
        viewModelScope.launch { repository.updateVideoQuality(quality) }
    }

    fun updateFonts(bengaliKey: String, arabicKey: String) {
        viewModelScope.launch { repository.updateFonts(bengaliKey, arabicKey) }
    }

    fun updateBackgroundMusicUri(uri: String) {
        viewModelScope.launch { repository.updateBackgroundMusicUri(uri) }
    }

    fun updateNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.updateNotificationsEnabled(enabled) }
    }

    fun updateDarkMode(dark: Boolean) {
        viewModelScope.launch { repository.updateDarkMode(dark) }
    }

    fun saveAiConfig(
        enabled: Boolean,
        provider: AiProviderType,
        apiKey: String,
        baseUrl: String,
        modelName: String,
        topicFocus: String
    ) {
        viewModelScope.launch {
            repository.saveAiConfig(enabled, provider, apiKey, baseUrl, modelName, topicFocus)
            emitMessage("AI সেটিংস সংরক্ষণ করা হয়েছে")
        }
    }

    fun testAiConnection() {
        viewModelScope.launch {
            _isTestingAi.value = true
            when (val res = repository.testAiConnection()) {
                is AiResult.Success -> emitMessage(res.data)
                is AiResult.Failure -> emitMessage(res.error.userMessageBn)
            }
            _isTestingAi.value = false
        }
    }

    fun generateAiDrafts() {
        viewModelScope.launch {
            _isGeneratingDrafts.value = true
            when (val res = repository.generateAiDraftsNow()) {
                is AiResult.Success -> emitMessage("${res.data}টি নতুন AI ইসলামিক রিমাইন্ডার খসড়া তৈরি হয়েছে")
                is AiResult.Failure -> emitMessage(res.error.userMessageBn)
            }
            _isGeneratingDrafts.value = false
        }
    }

    fun saveContent(entity: IslamicContentEntity) {
        viewModelScope.launch {
            repository.saveContent(entity)
                .onSuccess { emitMessage("কনটেন্ট সংরক্ষণ করা হয়েছে") }
                .onFailure { emitMessage("কনটেন্ট সেভ ব্যর্থ: ${it.localizedMessage}") }
        }
    }

    fun approveAiDraft(id: Long) {
        viewModelScope.launch {
            repository.approveAiDraft(id)
            emitMessage("AI খসড়া ভিডিওর জন্য অনুমোদিত হয়েছে")
        }
    }

    fun deleteContent(entity: IslamicContentEntity) {
        viewModelScope.launch {
            repository.deleteContent(entity)
            emitMessage("কনটেন্ট মুছে ফেলা হয়েছে")
        }
    }

    fun resetUsedFlags() {
        viewModelScope.launch {
            repository.resetUsedLibraryFlags()
            emitMessage("লাইব্রেরির ব্যবহৃত স্ট্যাটাস রিসেট হয়েছে")
        }
    }

    fun saveTemplate(template: VideoTemplateEntity, setAsDefault: Boolean) {
        viewModelScope.launch {
            repository.saveTemplate(template, setAsDefault)
            emitMessage(if (setAsDefault) "ডিফল্ট টেমপ্লেট সংরক্ষণ করা হয়েছে" else "নতুন টেমপ্লেট সংরক্ষণ করা হয়েছে")
        }
    }

    fun setDefaultTemplate(id: Long) {
        viewModelScope.launch {
            repository.setDefaultTemplate(id)
            emitMessage("ডিফল্ট টেমপ্লেট পরিবর্তন করা হয়েছে")
        }
    }

    fun generateVideoNow(content: IslamicContentEntity? = null) {
        viewModelScope.launch {
            repository.generateVideoNow(specificContent = content)
                .onSuccess { video ->
                    emitMessage("ভিডিও সম্পন্ন: ${video.title}")
                }
                .onFailure { err ->
                    emitMessage(err.message ?: "ভিডিও রেন্ডার ব্যর্থ হয়েছে")
                }
        }
    }

    fun dismissRenderStatus() {
        repository.resetRenderProgress()
    }

    fun regenerateVideo(video: GeneratedVideoEntity) {
        viewModelScope.launch {
            repository.regenerateVideo(video)
                .onSuccess { emitMessage("পুনরায় ভিডিও তৈরি হয়েছে: ${it.title}") }
                .onFailure { emitMessage(it.message ?: "পুনরায় তৈরি ব্যর্থ হয়েছে") }
        }
    }

    fun exportToGallery(video: GeneratedVideoEntity) {
        viewModelScope.launch {
            repository.exportVideoToGallery(video)
                .onSuccess { emitMessage("ভিডিও গ্যালারিতে (Movies/IslamicAutoVideoStudio) সংরক্ষণ হয়েছে") }
                .onFailure { emitMessage("গ্যালারি এক্সপোর্ট ব্যর্থ: ${it.localizedMessage}") }
        }
    }

    fun deleteVideo(video: GeneratedVideoEntity) {
        viewModelScope.launch {
            repository.deleteVideo(video)
            emitMessage("ভিডিও মুছে ফেলা হয়েছে")
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            repository.exportBackup(uri)
                .onSuccess { count -> emitMessage("${count}টি কনটেন্টসহ ব্যাকআপ সংরক্ষণ হয়েছে") }
                .onFailure { emitMessage("ব্যাকআপ ব্যর্থ: ${it.localizedMessage}") }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            repository.importBackup(uri)
                .onSuccess { (c, t) -> emitMessage("${c}টি লেখা এবং ${t}টি টেমপ্লেট ইমপোর্ট হয়েছে") }
                .onFailure { emitMessage("ইমপোর্ট ব্যর্থ: ${it.localizedMessage}") }
        }
    }
}
