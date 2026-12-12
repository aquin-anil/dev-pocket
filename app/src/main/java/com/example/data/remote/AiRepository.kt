package com.example.data.remote

import android.util.Log
import com.example.core.prefs.AiProviderOption
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ChatTurn(
    val role: String, // "user" or "model"
    val text: String
)

class AiRepository(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()
) {
    private val systemPrompt = content {
        text(
            "You are DevAI, a helpful, concise programming assistant inside DevPocket. " +
                "Explain concepts in simple English. Provide clean, working code examples in markdown fenced code blocks " +
                "(with language tags like ```kotlin, ```python, ```sql, ```javascript). " +
                "Never pretend answers are guaranteed; highlight assumptions or edge cases clearly."
        )
    }

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )
    }

    private val hydrogenModel by lazy { buildModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val flash38Model by lazy { buildModel("gemini-3.8-flash", ThinkingLevel.LOW) }
    private val flashLiteModel by lazy { buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun resolvePrimaryAndFallback(selectedModel: String): Pair<GenerativeModel, GenerativeModel> {
        return when (selectedModel) {
            "gemini-3.5-flash-lite" -> flashLiteModel to flashLiteModel
            "gemini-3.8-flash" -> flash38Model to flashLiteModel
            else -> hydrogenModel to flashLiteModel
        }
    }

    suspend fun streamChatReply(
        provider: AiProviderOption,
        geminiModelName: String,
        openRouterModelName: String,
        openRouterApiKey: String?,
        history: List<ChatTurn>,
        userMessage: String,
        onChunk: (String) -> Unit
    ): Result<String> {
        if (provider == AiProviderOption.OPENROUTER_BYOK) {
            return callOpenRouter(
                apiKey = openRouterApiKey,
                modelName = openRouterModelName,
                history = history,
                userMessage = userMessage,
                onChunk = onChunk
            )
        }

        val (primary, fallback) = resolvePrimaryAndFallback(geminiModelName)
        val sdkHistory: List<Content> = history.takeLast(12).map { turn ->
            content(role = if (turn.role == "user") "user" else "model") {
                text(turn.text)
            }
        }

        return try {
            val fullText = runWithFallback(primary, fallback) { model ->
                val chat = model.startChat(history = sdkHistory)
                val accumulated = StringBuilder()
                chat.sendMessageStream(userMessage).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onChunk(accumulated.toString())
                    }
                }
                accumulated.toString()
            }
            if (fullText.isBlank()) {
                Result.failure(IllegalStateException("DevAI returned an empty response. Please try again."))
            } else {
                Result.success(fullText)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "DevAI request timed out", e)
            Result.failure(IllegalStateException("Request timed out. Check your connection and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "DevAI generation failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Unable to reach DevAI service."))
        }
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        if (primary === fallback) {
            return withTimeout(FALLBACK_TIMEOUT_MS) { block(primary) }
        }
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun callOpenRouter(
        apiKey: String?,
        modelName: String,
        history: List<ChatTurn>,
        userMessage: String,
        onChunk: (String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isNullOrBlank()) {
            return@withContext Result.failure(
                IllegalStateException("OpenRouter API key is not set. Add your key in Settings > AI Provider or switch back to Gemini (Built-in).")
            )
        }
        try {
            val messagesArray = JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "system")
                    put("content", "You are DevAI inside DevPocket. Answer concisely in simple English with markdown code blocks.")
                })
                history.takeLast(10).forEach { turn ->
                    put(JSONObject().apply {
                        put("role", if (turn.role == "user") "user" else "assistant")
                        put("content", turn.text)
                    })
                }
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", userMessage)
                })
            }

            val payload = JSONObject().apply {
                put("model", modelName.ifBlank { "meta-llama/llama-3.3-70b-instruct:free" })
                put("messages", messagesArray)
            }.toString()

            val request = Request.Builder()
                .url("https://openrouter.ai/api/v1/chat/completions")
                .addHeader("Authorization", "Bearer ${apiKey.trim()}")
                .addHeader("HTTP-Referer", "https://devpocket.app")
                .addHeader("X-Title", "DevPocket Android")
                .post(payload.toRequestBody("application/json".toMediaType()))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val errMsg = try {
                        JSONObject(rawBody).optJSONObject("error")?.optString("message")
                    } catch (_: Exception) {
                        null
                    }
                    return@withContext Result.failure(
                        IllegalStateException("OpenRouter error (${response.code}): ${errMsg ?: response.message}")
                    )
                }
                val json = JSONObject(rawBody)
                val reply = json.getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content")
                withContext(Dispatchers.Main) { onChunk(reply) }
                Result.success(reply)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "OpenRouter request failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "OpenRouter request failed."))
        }
    }

    companion object {
        private const val TAG = "AiRepository"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded",
        )
    }
}
