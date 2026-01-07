package com.debanshu.xcalendar.llm

import android.content.Context
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext

actual class LLMEngine {
    private var llmInference: LlmInference? = null
    private var config: LLMConfig? = null

    actual fun initialize(config: LLMConfig) {
        this.config = config

        // Get application context
        // Note: Context needs to be provided via dependency injection or platform-specific setup
        val context = LLMPlatformContext.getContext()

        val options = LlmInference.LlmInferenceOptions.builder()
            .setModelPath(config.modelPath)
            .setMaxTokens(config.maxTokens)
            .setTemperature(config.temperature)
            .setTopK(config.topK)
            .setRandomSeed(config.randomSeed)
            .build()

        llmInference = LlmInference.createFromOptions(context, options)
    }

    actual suspend fun generateText(prompt: String): LLMResult = withContext(Dispatchers.IO) {
        try {
            val inference = llmInference
                ?: return@withContext LLMResult.Error("LLM Engine not initialized")

            val response = inference.generateResponse(prompt)
            LLMResult.Success(response)
        } catch (e: Exception) {
            LLMResult.Error("Generation failed: ${e.message}", e)
        }
    }

    actual fun generateTextStream(prompt: String): Flow<String> = flow {
        try {
            val inference = llmInference
                ?: throw IllegalStateException("LLM Engine not initialized")

            inference.generateResponseAsync(prompt) { partialResult, error ->
                if (error != null) {
                    throw Exception("Stream generation failed: ${error.message}", error)
                }
                partialResult?.let {
                    // Note: This callback happens on a background thread
                    // Flow collection will emit these values
                }
            }

            // Alternative: Use callback-based streaming with channel
            // This is a simplified version - production code needs proper callback handling
            emit("Streaming not fully implemented yet - use generateText")
        } catch (e: Exception) {
            throw e
        }
    }

    actual fun isInitialized(): Boolean {
        return llmInference != null
    }

    actual fun release() {
        llmInference?.close()
        llmInference = null
        config = null
    }
}

actual object LLMEngineFactory {
    actual fun create(config: LLMConfig): LLMEngine {
        return LLMEngine().apply {
            initialize(config)
        }
    }
}

/**
 * Platform-specific context holder for Android
 * This should be initialized in the Application class
 */
object LLMPlatformContext {
    private var applicationContext: Context? = null

    fun init(context: Context) {
        applicationContext = context.applicationContext
    }

    internal fun getContext(): Context {
        return applicationContext
            ?: throw IllegalStateException(
                "LLMPlatformContext not initialized. " +
                "Call LLMPlatformContext.init(context) in your Application class"
            )
    }
}
