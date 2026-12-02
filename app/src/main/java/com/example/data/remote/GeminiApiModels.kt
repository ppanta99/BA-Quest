package com.example.data.remote

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GeminiGenerateRequest(
    val systemInstruction: GeminiContent? = null,
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig? = null
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    val role: String? = null,
    val parts: List<GeminiPart>
)

@JsonClass(generateAdapter = true)
data class GeminiPart(
    val text: String
)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfig(
    val temperature: Double = 0.7,
    val responseMimeType: String? = null
)

@JsonClass(generateAdapter = true)
data class GeminiGenerateResponse(
    val candidates: List<GeminiCandidate>? = null
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    val content: GeminiContent? = null
)

// Structured JSON payloads returned by Gemini during single-shot Project Generation

@JsonClass(generateAdapter = true)
data class GeneratedProjectPayload(
    val title: String,
    val companyName: String,
    val domain: String,
    val summary: String,
    val businessGoal: String,
    val constraints: List<String>,
    val keyMetrics: List<String>,
    val userStories: List<GeneratedStoryPayload>,
    val stakeholderInsights: Map<String, List<String>>? = null,
    val quizQuestions: List<GeneratedQuizQuestionPayload>? = null
)

@JsonClass(generateAdapter = true)
data class GeneratedStoryPayload(
    val code: String? = null,
    val title: String,
    val description: String,
    val acceptanceCriteria: List<String>,
    val priority: String? = "MEDIUM",
    val storyPoints: Int? = 3
)

@JsonClass(generateAdapter = true)
data class GeneratedQuizQuestionPayload(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val baTopic: String
)
