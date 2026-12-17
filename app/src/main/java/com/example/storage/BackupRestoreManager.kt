package com.example.storage

import android.content.Context
import android.net.Uri
import com.example.database.IslamicContentDao
import com.example.database.IslamicContentEntity
import com.example.database.VideoTemplateDao
import com.example.database.VideoTemplateEntity
import com.example.models.AiProviderType
import com.example.models.BackupContentDto
import com.example.models.BackupSettingsDto
import com.example.models.BackupTemplateDto
import com.example.models.ContentSourceMode
import com.example.models.StudioBackupBundle
import com.example.models.VideoQuality
import com.example.settings.StudioPreferences
import com.example.utils.DateTimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class BackupRestoreManager(
    private val context: Context,
    private val contentDao: IslamicContentDao,
    private val templateDao: VideoTemplateDao,
    private val preferences: StudioPreferences
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    suspend fun exportBackupToUri(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val contents = contentDao.observeAll().first()
            val templates = templateDao.getAllOnce()
            val settings = preferences.getCurrent()

            val bundle = StudioBackupBundle(
                contents = contents.map {
                    BackupContentDto(
                        category = it.category,
                        title = it.title,
                        arabicText = it.arabicText,
                        bengaliText = it.bengaliText,
                        englishTranslation = it.englishTranslation,
                        sourceType = it.sourceType,
                        surahName = it.surahName,
                        verseNumber = it.verseNumber,
                        hadithCollection = it.hadithCollection,
                        hadithReference = it.hadithReference,
                        verificationStatus = it.verificationStatus,
                        isUsed = it.isUsed,
                        isApprovedForRender = it.isApprovedForRender
                    )
                },
                templates = templates.map {
                    BackupTemplateDto(
                        name = it.name,
                        isDefault = it.isDefault,
                        backgroundMode = it.backgroundMode,
                        presetBackgroundKey = it.presetBackgroundKey,
                        backgroundColorHex = it.backgroundColorHex,
                        sampleArabicText = it.sampleArabicText,
                        sampleBengaliText = it.sampleBengaliText,
                        sampleEnglishText = it.sampleEnglishText,
                        sampleTitle = it.sampleTitle,
                        sampleReference = it.sampleReference,
                        bengaliFontKey = it.bengaliFontKey,
                        arabicFontKey = it.arabicFontKey,
                        bengaliFontSizeSp = it.bengaliFontSizeSp,
                        arabicFontSizeSp = it.arabicFontSizeSp,
                        textAlignment = it.textAlignment,
                        textPosition = it.textPosition,
                        textColorHex = it.textColorHex,
                        accentColorHex = it.accentColorHex,
                        overlayDimAlpha = it.overlayDimAlpha,
                        fadeInMs = it.fadeInMs,
                        fadeOutMs = it.fadeOutMs,
                        durationSeconds = it.durationSeconds
                    )
                },
                settings = BackupSettingsDto(
                    automationEnabled = settings.automationEnabled,
                    firstTimeHour = settings.firstTimeHour,
                    firstTimeMinute = settings.firstTimeMinute,
                    secondTimeHour = settings.secondTimeHour,
                    secondTimeMinute = settings.secondTimeMinute,
                    contentSourceMode = settings.contentSourceMode.name,
                    allowRepetition = settings.allowRepetition,
                    requireAiApproval = settings.requireAiApproval,
                    videoDurationSeconds = settings.videoDurationSeconds,
                    videoQuality = settings.videoQuality.name,
                    bengaliFontKey = settings.bengaliFontKey,
                    arabicFontKey = settings.arabicFontKey,
                    aiProvider = settings.aiProvider.name,
                    aiBaseUrl = settings.aiBaseUrl,
                    aiModelName = settings.aiModelName,
                    aiTopicFocus = settings.aiTopicFocus,
                    notificationsEnabled = settings.notificationsEnabled,
                    darkMode = settings.darkMode
                )
            )

            val encoded = json.encodeToString(bundle)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(encoded.toByteArray(Charsets.UTF_8))
            } ?: error("ব্যাকআপ ফাইল লেখা যায়নি।")

            contents.size
        }
    }

    suspend fun importBackupFromUri(uri: Uri): Result<Pair<Int, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                input.readBytes().toString(Charsets.UTF_8)
            } ?: error("ফাইল পড়া যায়নি।")

            val bundle = json.decodeFromString<StudioBackupBundle>(raw)
            var importedContents = 0
            for (dto in bundle.contents) {
                if (dto.bengaliText.isBlank()) continue
                val hash = DateTimeUtils.sha256(dto.bengaliText)
                if (!contentDao.existsByHash(hash)) {
                    contentDao.insert(
                        IslamicContentEntity(
                            category = dto.category.ifBlank { "ইসলামিক বার্তা" },
                            title = dto.title.ifBlank { "ইসলামিক রিমাইন্ডার" },
                            arabicText = dto.arabicText,
                            bengaliText = dto.bengaliText,
                            englishTranslation = dto.englishTranslation,
                            sourceType = dto.sourceType,
                            surahName = dto.surahName,
                            verseNumber = dto.verseNumber,
                            hadithCollection = dto.hadithCollection,
                            hadithReference = dto.hadithReference,
                            verificationStatus = dto.verificationStatus,
                            isUsed = dto.isUsed,
                            isApprovedForRender = dto.isApprovedForRender,
                            contentHash = hash
                        )
                    )
                    importedContents++
                }
            }

            var importedTemplates = 0
            for (tpl in bundle.templates) {
                templateDao.insert(
                    VideoTemplateEntity(
                        name = tpl.name,
                        isDefault = false,
                        backgroundMode = tpl.backgroundMode,
                        presetBackgroundKey = tpl.presetBackgroundKey,
                        backgroundColorHex = tpl.backgroundColorHex,
                        sampleArabicText = tpl.sampleArabicText,
                        sampleBengaliText = tpl.sampleBengaliText,
                        sampleEnglishText = tpl.sampleEnglishText,
                        sampleTitle = tpl.sampleTitle,
                        sampleReference = tpl.sampleReference,
                        bengaliFontKey = tpl.bengaliFontKey,
                        arabicFontKey = tpl.arabicFontKey,
                        bengaliFontSizeSp = tpl.bengaliFontSizeSp,
                        arabicFontSizeSp = tpl.arabicFontSizeSp,
                        textAlignment = tpl.textAlignment,
                        textPosition = tpl.textPosition,
                        textColorHex = tpl.textColorHex,
                        accentColorHex = tpl.accentColorHex,
                        overlayDimAlpha = tpl.overlayDimAlpha,
                        fadeInMs = tpl.fadeInMs,
                        fadeOutMs = tpl.fadeOutMs,
                        durationSeconds = tpl.durationSeconds
                    )
                )
                importedTemplates++
            }

            bundle.settings?.let { s ->
                preferences.setScheduleTimes(s.firstTimeHour, s.firstTimeMinute, s.secondTimeHour, s.secondTimeMinute)
                runCatching { ContentSourceMode.valueOf(s.contentSourceMode) }.getOrNull()?.let {
                    preferences.setContentSourceMode(it)
                }
                preferences.setAllowRepetition(s.allowRepetition)
                preferences.setRequireAiApproval(s.requireAiApproval)
                preferences.setVideoDuration(s.videoDurationSeconds)
                runCatching { VideoQuality.valueOf(s.videoQuality) }.getOrNull()?.let {
                    preferences.setVideoQuality(it)
                }
                preferences.setFonts(s.bengaliFontKey, s.arabicFontKey)
                preferences.setNotificationsEnabled(s.notificationsEnabled)
                preferences.setDarkMode(s.darkMode)
                val current = preferences.getCurrent()
                val provider = runCatching { AiProviderType.valueOf(s.aiProvider) }.getOrDefault(current.aiProvider)
                preferences.updateAiConfig(
                    enabled = current.aiEnabled,
                    provider = provider,
                    apiKey = current.aiApiKey, // never overwrite user API key from unencrypted JSON
                    baseUrl = s.aiBaseUrl,
                    modelName = s.aiModelName,
                    topicFocus = s.aiTopicFocus
                )
            }

            importedContents to importedTemplates
        }
    }
}
