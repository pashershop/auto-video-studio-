package com.example.ai

import android.content.Context
import com.example.database.IslamicContentEntity
import com.example.models.AiProviderType
import com.example.models.SourceType
import com.example.models.VerificationStatus
import com.example.settings.StudioSettingsState
import com.example.utils.DateTimeUtils
import com.example.utils.NetworkMonitor
import com.example.utils.StudioError
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

@Serializable
data class AiDraftPayload(
    val title: String = "",
    val category: String = "ইসলামিক রিমাইন্ডার",
    val bengaliText: String = "",
    val englishTranslation: String = ""
)

sealed class AiResult<out T> {
    data class Success<T>(val data: T) : AiResult<T>()
    data class Failure(val error: StudioError) : AiResult<Nothing>()
}

class AiContentGenerator(private val context: Context) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val jsonParser = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private fun normalizeBaseUrl(raw: String, fallback: String): String {
        val candidate = raw.trim().ifBlank { fallback }
        val withScheme = if (candidate.startsWith("http://") || candidate.startsWith("https://")) {
            candidate
        } else {
            "https://$candidate"
        }
        return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
    }

    suspend fun testConnection(settings: StudioSettingsState): AiResult<String> = withContext(Dispatchers.IO) {
        if (!NetworkMonitor.isOnline(context)) {
            return@withContext AiResult.Failure(StudioError.NoInternet)
        }
        val key = settings.aiApiKey.trim()
        if (key.isBlank()) {
            return@withContext AiResult.Failure(StudioError.InvalidApiKey)
        }

        val prompt = "Reply with JSON: {\"status\":\"ok\",\"message\":\"সফলভাবে সংযুক্ত\"}"
        return@withContext when (val raw = callProvider(settings, "You return minimal JSON.", prompt)) {
            is AiResult.Success -> AiResult.Success("সংযোগ সফল হয়েছে (${settings.aiModelName})")
            is AiResult.Failure -> raw
        }
    }

    suspend fun generateDailyDrafts(
        settings: StudioSettingsState,
        existingHashes: Set<String>,
        count: Int = 2
    ): AiResult<List<IslamicContentEntity>> = withContext(Dispatchers.IO) {
        if (!settings.aiEnabled) {
            return@withContext AiResult.Failure(
                StudioError.Generic("সেটিংসে AI জেনারেটর বন্ধ রয়েছে।", "AI disabled")
            )
        }
        if (!NetworkMonitor.isOnline(context)) {
            return@withContext AiResult.Failure(StudioError.NoInternet)
        }
        if (settings.aiApiKey.isBlank()) {
            return@withContext AiResult.Failure(StudioError.InvalidApiKey)
        }

        val systemInstruction = """
            You create concise, respectful Bengali Islamic reflection drafts for vertical short videos.
            CRITICAL RELIGIOUS ACCURACY RULES:
            1. NEVER invent, quote, or attribute Quranic verses, Surah names, or verse numbers.
            2. NEVER invent, quote, or attribute Hadith, Hadith collections, narrator chains, or authenticity grades.
            3. ONLY write general, uplifting Islamic spiritual reminders, moral reflections, or practical worship encouragement in clean Bengali.
            4. Return ONLY a JSON array of $count distinct objects with keys:
               "title" (short Bengali title, max 6 words),
               "category" (Bengali category e.g. "সবর ও ধৈর্য", "কৃতজ্ঞতা", "নামাজ ও আমল", "তাওয়াক্কুল"),
               "bengaliText" (meaningful Bengali reminder, 18 to 35 words, clear and inspiring),
               "englishTranslation" (concise English translation, 12 to 25 words).
        """.trimIndent()

        val userPrompt = """
            Topic focus: ${settings.aiTopicFocus}.
            Generate $count completely different Bengali Islamic general reminders suitable for today's video posts.
            Do not include any Quran verse citations, Arabic script, or Hadith citations. Return JSON array only.
        """.trimIndent()

        val rawResponse = callProvider(settings, systemInstruction, userPrompt)
        if (rawResponse is AiResult.Failure) {
            return@withContext rawResponse
        }

        val rawText = (rawResponse as AiResult.Success).data
        val drafts = parseDrafts(rawText)
        if (drafts.isEmpty()) {
            return@withContext AiResult.Failure(
                StudioError.Generic(
                    "AI থেকে সঠিক ফরম্যাটে লেখা পাওয়া যায়নি। আবার চেষ্টা করুন।",
                    "Empty or unparseable AI payload"
                )
            )
        }

        val now = System.currentTimeMillis()
        val entities = drafts.mapNotNull { draft ->
            val cleanBengali = sanitizeAndVerifyGeneralReminder(draft.bengaliText)
            if (cleanBengali.isBlank()) return@mapNotNull null
            val hash = DateTimeUtils.sha256(cleanBengali)
            if (existingHashes.contains(hash)) return@mapNotNull null

            // Enforce religious accuracy: AI output is strictly labeled as unverified general reminder
            IslamicContentEntity(
                category = draft.category.ifBlank { "ইসলামিক রিমাইন্ডার" },
                title = draft.title.ifBlank { "দৈনিক ইসলামিক বার্তা" },
                arabicText = "",
                bengaliText = cleanBengali,
                englishTranslation = draft.englishTranslation.trim(),
                sourceType = SourceType.AI_UNVERIFIED_REMINDER.name,
                surahName = "",
                verseNumber = "",
                hadithCollection = "",
                hadithReference = "",
                verificationStatus = VerificationStatus.UNVERIFIED_GENERAL_REMINDER.name,
                isUsed = false,
                createdAt = now,
                isAiGenerated = true,
                isApprovedForRender = !settings.requireAiApproval,
                contentHash = hash
            )
        }.distinctBy { it.contentHash }.take(count)

        if (entities.isEmpty()) {
            return@withContext AiResult.Failure(StudioError.DuplicateContent)
        }

        AiResult.Success(entities)
    }

    private fun sanitizeAndVerifyGeneralReminder(text: String): String {
        return text.trim().replace("```json", "").replace("```", "").trim()
    }

    private fun parseDrafts(rawText: String): List<AiDraftPayload> {
        val cleaned = rawText
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val arrayStart = cleaned.indexOf('[')
        val arrayEnd = cleaned.lastIndexOf(']')
        if (arrayStart != -1 && arrayEnd > arrayStart) {
            val slice = cleaned.substring(arrayStart, arrayEnd + 1)
            runCatching {
                return jsonParser.decodeFromString<List<AiDraftPayload>>(slice)
            }
        }

        val objStart = cleaned.indexOf('{')
        val objEnd = cleaned.lastIndexOf('}')
        if (objStart != -1 && objEnd > objStart) {
            val slice = cleaned.substring(objStart, objEnd + 1)
            runCatching {
                return listOf(jsonParser.decodeFromString<AiDraftPayload>(slice))
            }
        }
        return emptyList()
    }

    private suspend fun callProvider(
        settings: StudioSettingsState,
        systemInstruction: String,
        userPrompt: String
    ): AiResult<String> {
        return try {
            val baseUrl = normalizeBaseUrl(settings.aiBaseUrl, settings.aiProvider.defaultBaseUrl)
            val retrofit = Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()

            when (settings.aiProvider) {
                AiProviderType.GEMINI -> {
                    val api = retrofit.create(GeminiRestApi::class.java)
                    val model = settings.aiModelName.trim().ifBlank { AiProviderType.GEMINI.defaultModel }
                    val request = GeminiGenerateRequest(
                        contents = listOf(GeminiContent(role = "user", parts = listOf(GeminiPart(userPrompt)))),
                        systemInstruction = GeminiContent(role = "system", parts = listOf(GeminiPart(systemInstruction)))
                    )
                    val response = api.generateContent(model, settings.aiApiKey.trim(), request)
                    if (!response.isSuccessful) {
                        return mapHttpError(response.code(), response.errorBody()?.string())
                    }
                    val text = response.body()?.candidates?.firstOrNull()?.content?.parts
                        ?.joinToString("\n") { it.text }
                        .orEmpty()
                    if (text.isBlank()) {
                        AiResult.Failure(StudioError.Generic("AI থেকে খালি উত্তর এসেছে।", "Empty candidate"))
                    } else {
                        AiResult.Success(text)
                    }
                }

                AiProviderType.OPENAI_COMPATIBLE -> {
                    val api = retrofit.create(OpenAiCompatibleApi::class.java)
                    val model = settings.aiModelName.trim().ifBlank { AiProviderType.OPENAI_COMPATIBLE.defaultModel }
                    val request = OpenAiChatRequest(
                        model = model,
                        messages = listOf(
                            OpenAiMessage(role = "system", content = systemInstruction),
                            OpenAiMessage(role = "user", content = userPrompt)
                        )
                    )
                    val response = api.chatCompletions("Bearer ${settings.aiApiKey.trim()}", request)
                    if (!response.isSuccessful) {
                        return mapHttpError(response.code(), response.errorBody()?.string())
                    }
                    val text = response.body()?.choices?.firstOrNull()?.message?.content.orEmpty()
                    if (text.isBlank()) {
                        AiResult.Failure(StudioError.Generic("AI থেকে খালি উত্তর এসেছে।", "Empty choice"))
                    } else {
                        AiResult.Success(text)
                    }
                }
            }
        } catch (e: Exception) {
            AiResult.Failure(
                StudioError.Generic(
                    "AI সার্ভারের সাথে সংযোগ ব্যর্থ হয়েছে: ${e.localizedMessage ?: "নেটওয়ার্ক ত্রুটি"}",
                    e.stackTraceToString()
                )
            )
        }
    }

    private fun mapHttpError(code: Int, errorBody: String?): AiResult.Failure {
        return when (code) {
            401, 403 -> AiResult.Failure(StudioError.InvalidApiKey)
            429 -> AiResult.Failure(StudioError.AiRateLimitReached)
            else -> AiResult.Failure(
                StudioError.Generic(
                    "AI API ত্রুটি (কোড $code)। আপনার মডেল নাম ও বেস URL যাচাই করুন।",
                    "HTTP $code: ${errorBody.orEmpty()}"
                )
            )
        }
    }
}
