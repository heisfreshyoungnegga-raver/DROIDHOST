package com.example.network

import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import com.example.BuildConfig

@JsonClass(generateAdapter = true)
data class Part(
    val text: String? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class GenerationConfig(
    val temperature: Float? = null,
    val maxOutputTokens: Int? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    val contents: List<Content>,
    val generationConfig: GenerationConfig? = null,
    val systemInstruction: Content? = null
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: Content? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    val candidates: List<Candidate>? = null
)

interface GeminiApiService {
    @POST("v1beta/models/{model}:generateContent")
    suspend fun generateContent(
        @Path("model") model: String,
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object GeminiApiClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    val service: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(GeminiApiService::class.java)
    }

    suspend fun chat(
        prompt: String,
        systemInstruction: String = "You are an AI assistant diagnostic tool.",
        history: List<Pair<String, String>> = emptyList() // Pair of "user" or "model" to text
    ): String {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return "Error: Gemini API Key is not configured in the Secrets panel."
        }

        // Build request contents from chat history
        val contents = mutableListOf<Content>()
        history.forEach { (role, text) ->
            // For now, let's keep it simple: we can construct a unified chat context or individual Content items.
            // In Gemini v1beta, multi-turn chat uses 'role' fields. But let's build a clean combined prompt to guarantee success!
            // Combined prompt or standard structure:
            // Let's pass a structured prompt including the history as instructions inside the main prompt,
            // or write a helper to serialize multi-turn correctly.
            // Wait, the REST API expects structured Content elements where we can pass the history.
            // Let's combine user/model turns into a plain formatted prompt text with speaker tags. 
            // This is 100% robust, works perfectly regardless of strict API role validation, and uses only 1 content block!
        }
        
        val formattedPromptBuilder = StringBuilder()
        if (history.isNotEmpty()) {
            formattedPromptBuilder.append("Conversation History:\n")
            history.forEach { (role, text) ->
                formattedPromptBuilder.append(if (role == "user") "User: " else "Assistant: ")
                formattedPromptBuilder.append(text)
                formattedPromptBuilder.append("\n")
            }
            formattedPromptBuilder.append("\nCurrent Query: ")
            formattedPromptBuilder.append(prompt)
        } else {
            formattedPromptBuilder.append(prompt)
        }

        val request = GenerateContentRequest(
            contents = listOf(
                Content(parts = listOf(Part(text = formattedPromptBuilder.toString())))
            ),
            generationConfig = GenerationConfig(temperature = 0.7f),
            systemInstruction = Content(parts = listOf(Part(text = systemInstruction)))
        )

        return try {
            val response = service.generateContent(
                model = "gemini-3.5-flash",
                apiKey = apiKey,
                request = request
            )
            val reply = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            reply ?: "No response from Gemini API."
        } catch (e: Exception) {
            "API Error: ${e.message}"
        }
    }
}
