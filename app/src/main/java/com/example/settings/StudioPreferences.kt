package com.example.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.models.AiProviderType
import com.example.models.ContentSourceMode
import com.example.models.FontOption
import com.example.models.VideoQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(name = "studio_settings")

data class StudioSettingsState(
    val automationEnabled: Boolean = false,
    val firstTimeHour: Int = 9,
    val firstTimeMinute: Int = 0,
    val secondTimeHour: Int = 20,
    val secondTimeMinute: Int = 0,
    val contentSourceMode: ContentSourceMode = ContentSourceMode.BOTH,
    val allowRepetition: Boolean = false,
    val requireAiApproval: Boolean = true,
    val videoDurationSeconds: Int = 12,
    val videoQuality: VideoQuality = VideoQuality.HD_1080P,
    val bengaliFontKey: String = FontOption.NOTO_SANS_BENGALI.key,
    val arabicFontKey: String = FontOption.AMIRI.key,
    val backgroundMusicUri: String = "",
    val aiEnabled: Boolean = false,
    val aiProvider: AiProviderType = AiProviderType.GEMINI,
    val aiApiKey: String = "",
    val aiBaseUrl: String = AiProviderType.GEMINI.defaultBaseUrl,
    val aiModelName: String = AiProviderType.GEMINI.defaultModel,
    val aiTopicFocus: String = "সবর, কৃতজ্ঞতা, তাওয়াক্কুল ও দৈনন্দিন ইসলামিক আমল",
    val aiConnectionStatusText: String = "সংযুক্ত নয় (ঐচ্ছিক)",
    val aiConnectionVerified: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val darkMode: Boolean = true,
    val lastGenerationTimeMillis: Long = 0L
)

class StudioPreferences(private val context: Context) {

    private object Keys {
        val AUTOMATION_ENABLED = booleanPreferencesKey("automation_enabled")
        val FIRST_HOUR = intPreferencesKey("first_hour")
        val FIRST_MINUTE = intPreferencesKey("first_minute")
        val SECOND_HOUR = intPreferencesKey("second_hour")
        val SECOND_MINUTE = intPreferencesKey("second_minute")
        val CONTENT_SOURCE_MODE = stringPreferencesKey("content_source_mode")
        val ALLOW_REPETITION = booleanPreferencesKey("allow_repetition")
        val REQUIRE_AI_APPROVAL = booleanPreferencesKey("require_ai_approval")
        val VIDEO_DURATION = intPreferencesKey("video_duration")
        val VIDEO_QUALITY = stringPreferencesKey("video_quality")
        val BENGALI_FONT = stringPreferencesKey("bengali_font")
        val ARABIC_FONT = stringPreferencesKey("arabic_font")
        val BACKGROUND_MUSIC_URI = stringPreferencesKey("background_music_uri")
        val AI_ENABLED = booleanPreferencesKey("ai_enabled")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val AI_API_KEY = stringPreferencesKey("ai_api_key")
        val AI_BASE_URL = stringPreferencesKey("ai_base_url")
        val AI_MODEL_NAME = stringPreferencesKey("ai_model_name")
        val AI_TOPIC_FOCUS = stringPreferencesKey("ai_topic_focus")
        val AI_STATUS_TEXT = stringPreferencesKey("ai_status_text")
        val AI_CONNECTION_VERIFIED = booleanPreferencesKey("ai_connection_verified")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val LAST_GENERATION_TIME = longPreferencesKey("last_generation_time")
    }

    val settingsFlow: Flow<StudioSettingsState> = context.studioDataStore.data.map { prefs ->
        StudioSettingsState(
            automationEnabled = prefs[Keys.AUTOMATION_ENABLED] ?: false,
            firstTimeHour = prefs[Keys.FIRST_HOUR] ?: 9,
            firstTimeMinute = prefs[Keys.FIRST_MINUTE] ?: 0,
            secondTimeHour = prefs[Keys.SECOND_HOUR] ?: 20,
            secondTimeMinute = prefs[Keys.SECOND_MINUTE] ?: 0,
            contentSourceMode = prefs[Keys.CONTENT_SOURCE_MODE]
                ?.let { runCatching { ContentSourceMode.valueOf(it) }.getOrNull() }
                ?: ContentSourceMode.BOTH,
            allowRepetition = prefs[Keys.ALLOW_REPETITION] ?: false,
            requireAiApproval = prefs[Keys.REQUIRE_AI_APPROVAL] ?: true,
            videoDurationSeconds = (prefs[Keys.VIDEO_DURATION] ?: 12).coerceIn(5, 30),
            videoQuality = prefs[Keys.VIDEO_QUALITY]
                ?.let { runCatching { VideoQuality.valueOf(it) }.getOrNull() }
                ?: VideoQuality.HD_1080P,
            bengaliFontKey = prefs[Keys.BENGALI_FONT] ?: FontOption.NOTO_SANS_BENGALI.key,
            arabicFontKey = prefs[Keys.ARABIC_FONT] ?: FontOption.AMIRI.key,
            backgroundMusicUri = prefs[Keys.BACKGROUND_MUSIC_URI] ?: "",
            aiEnabled = prefs[Keys.AI_ENABLED] ?: false,
            aiProvider = prefs[Keys.AI_PROVIDER]
                ?.let { runCatching { AiProviderType.valueOf(it) }.getOrNull() }
                ?: AiProviderType.GEMINI,
            aiApiKey = prefs[Keys.AI_API_KEY] ?: "",
            aiBaseUrl = prefs[Keys.AI_BASE_URL] ?: AiProviderType.GEMINI.defaultBaseUrl,
            aiModelName = prefs[Keys.AI_MODEL_NAME] ?: AiProviderType.GEMINI.defaultModel,
            aiTopicFocus = prefs[Keys.AI_TOPIC_FOCUS]
                ?: "সবর, কৃতজ্ঞতা, তাওয়াক্কুল ও দৈনন্দিন ইসলামিক আমল",
            aiConnectionStatusText = prefs[Keys.AI_STATUS_TEXT] ?: "সংযুক্ত নয় (ঐচ্ছিক)",
            aiConnectionVerified = prefs[Keys.AI_CONNECTION_VERIFIED] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            darkMode = prefs[Keys.DARK_MODE] ?: true,
            lastGenerationTimeMillis = prefs[Keys.LAST_GENERATION_TIME] ?: 0L
        )
    }

    suspend fun getCurrent(): StudioSettingsState = settingsFlow.first()

    suspend fun setAutomationEnabled(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.AUTOMATION_ENABLED] = enabled }
    }

    suspend fun setScheduleTimes(firstHour: Int, firstMinute: Int, secondHour: Int, secondMinute: Int) {
        context.studioDataStore.edit {
            it[Keys.FIRST_HOUR] = firstHour
            it[Keys.FIRST_MINUTE] = firstMinute
            it[Keys.SECOND_HOUR] = secondHour
            it[Keys.SECOND_MINUTE] = secondMinute
        }
    }

    suspend fun setContentSourceMode(mode: ContentSourceMode) {
        context.studioDataStore.edit { it[Keys.CONTENT_SOURCE_MODE] = mode.name }
    }

    suspend fun setAllowRepetition(allow: Boolean) {
        context.studioDataStore.edit { it[Keys.ALLOW_REPETITION] = allow }
    }

    suspend fun setRequireAiApproval(require: Boolean) {
        context.studioDataStore.edit { it[Keys.REQUIRE_AI_APPROVAL] = require }
    }

    suspend fun setVideoDuration(seconds: Int) {
        context.studioDataStore.edit { it[Keys.VIDEO_DURATION] = seconds.coerceIn(5, 30) }
    }

    suspend fun setVideoQuality(quality: VideoQuality) {
        context.studioDataStore.edit { it[Keys.VIDEO_QUALITY] = quality.name }
    }

    suspend fun setFonts(bengaliFontKey: String, arabicFontKey: String) {
        context.studioDataStore.edit {
            it[Keys.BENGALI_FONT] = bengaliFontKey
            it[Keys.ARABIC_FONT] = arabicFontKey
        }
    }

    suspend fun setBackgroundMusicUri(uri: String) {
        context.studioDataStore.edit { it[Keys.BACKGROUND_MUSIC_URI] = uri }
    }

    suspend fun updateAiConfig(
        enabled: Boolean,
        provider: AiProviderType,
        apiKey: String,
        baseUrl: String,
        modelName: String,
        topicFocus: String
    ) {
        context.studioDataStore.edit {
            it[Keys.AI_ENABLED] = enabled
            it[Keys.AI_PROVIDER] = provider.name
            it[Keys.AI_API_KEY] = apiKey.trim()
            it[Keys.AI_BASE_URL] = baseUrl.trim().ifBlank { provider.defaultBaseUrl }
            it[Keys.AI_MODEL_NAME] = modelName.trim().ifBlank { provider.defaultModel }
            it[Keys.AI_TOPIC_FOCUS] = topicFocus.trim()
        }
    }

    suspend fun setAiConnectionResult(verified: Boolean, statusText: String) {
        context.studioDataStore.edit {
            it[Keys.AI_CONNECTION_VERIFIED] = verified
            it[Keys.AI_STATUS_TEXT] = statusText
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setDarkMode(dark: Boolean) {
        context.studioDataStore.edit { it[Keys.DARK_MODE] = dark }
    }

    suspend fun setLastGenerationTime(millis: Long) {
        context.studioDataStore.edit { it[Keys.LAST_GENERATION_TIME] = millis }
    }
}
