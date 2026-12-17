package com.example.models

import kotlinx.serialization.Serializable

@Serializable
data class BackupContentDto(
    val category: String,
    val title: String,
    val arabicText: String,
    val bengaliText: String,
    val englishTranslation: String,
    val sourceType: String,
    val surahName: String,
    val verseNumber: String,
    val hadithCollection: String,
    val hadithReference: String,
    val verificationStatus: String,
    val isUsed: Boolean,
    val isApprovedForRender: Boolean
)

@Serializable
data class BackupTemplateDto(
    val name: String,
    val isDefault: Boolean,
    val backgroundMode: String,
    val presetBackgroundKey: String,
    val backgroundColorHex: String,
    val sampleArabicText: String,
    val sampleBengaliText: String,
    val sampleEnglishText: String,
    val sampleTitle: String,
    val sampleReference: String,
    val bengaliFontKey: String,
    val arabicFontKey: String,
    val bengaliFontSizeSp: Float,
    val arabicFontSizeSp: Float,
    val textAlignment: String,
    val textPosition: String,
    val textColorHex: String,
    val accentColorHex: String,
    val overlayDimAlpha: Float,
    val fadeInMs: Int,
    val fadeOutMs: Int,
    val durationSeconds: Int
)

@Serializable
data class BackupSettingsDto(
    val automationEnabled: Boolean,
    val firstTimeHour: Int,
    val firstTimeMinute: Int,
    val secondTimeHour: Int,
    val secondTimeMinute: Int,
    val contentSourceMode: String,
    val allowRepetition: Boolean,
    val requireAiApproval: Boolean,
    val videoDurationSeconds: Int,
    val videoQuality: String,
    val bengaliFontKey: String,
    val arabicFontKey: String,
    val aiProvider: String,
    val aiBaseUrl: String,
    val aiModelName: String,
    val aiTopicFocus: String,
    val notificationsEnabled: Boolean,
    val darkMode: Boolean
)

@Serializable
data class StudioBackupBundle(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val contents: List<BackupContentDto> = emptyList(),
    val templates: List<BackupTemplateDto> = emptyList(),
    val settings: BackupSettingsDto? = null
)
