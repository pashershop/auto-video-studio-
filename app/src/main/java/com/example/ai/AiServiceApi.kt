package com.example.ai

import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

// --- Gemini REST API DTOs ---
@JsonClass(generateAdapter = true)
data class GeminiPart(val text: String)

@JsonClass(generateAdapter = true)
data class GeminiContent(val role: String = "user", val parts: List<GeminiPart>)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfig(
    val temperature: Double = 0.7,
    val responseMimeType: String = "application/json"
)

@JsonClass(generateAdapter = true)
data class GeminiGenerateRequest(
    val contents: List<GeminiContent>,
    val systemInstruction: GeminiContent? = null,
    val generationConfig: GeminiGenerationConfig = GeminiGenerationConfig()
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(val content: GeminiContent?)

@JsonClass(generateAdapter = true)
data class GeminiGenerateResponse(val candidates: List<GeminiCandidate>?)

interface GeminiRestApi {
    @POST("v1beta/models/{model}:generateContent")
    suspend fun generateContent(
        @Path("model") model: String,
        @Header("x-goog-api-key") apiKey: String,
        @Body body: GeminiGenerateRequest
    ): Response<GeminiGenerateResponse>
}

// --- OpenAI-Compatible REST API DTOs ---
@JsonClass(generateAdapter = true)
data class OpenAiMessage(val role: String, val content: String)

@JsonClass(generateAdapter = true)
data class OpenAiChatRequest(
    val model: String,
    val messages: List<OpenAiMessage>,
    val temperature: Double = 0.7
)

@JsonClass(generateAdapter = true)
data class OpenAiChoice(val message: OpenAiMessage?)

@JsonClass(generateAdapter = true)
data class OpenAiChatResponse(val choices: List<OpenAiChoice>?)

interface OpenAiCompatibleApi {
    @POST("v1/chat/completions")
    suspend fun chatCompletions(
        @Header("Authorization") bearerAuth: String,
        @Body body: OpenAiChatRequest
    ): Response<OpenAiChatResponse>
}
