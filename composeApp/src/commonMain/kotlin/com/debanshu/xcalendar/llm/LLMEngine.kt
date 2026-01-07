package com.debanshu.xcalendar.llm

import kotlinx.coroutines.flow.Flow

/**
 * Configuration for LLM inference
 */
data class LLMConfig(
    val modelPath: String,
    val maxTokens: Int = 1024,
    val temperature: Float = 0.8f,
    val topK: Int = 40,
    val randomSeed: Int = 0,
)

/**
 * Result of LLM text generation
 */
sealed class LLMResult {
    data class Success(val text: String) : LLMResult()
    data class Error(val message: String, val throwable: Throwable? = null) : LLMResult()
}

/**
 * Main interface for on-device LLM inference
 * Powered by MediaPipe LLM Inference API (built on LiteRT-LM)
 */
expect class LLMEngine {
    /**
     * Initialize the LLM engine with configuration
     */
    fun initialize(config: LLMConfig)

    /**
     * Generate text synchronously from a prompt
     * @param prompt Input text prompt
     * @return Generated text result
     */
    suspend fun generateText(prompt: String): LLMResult

    /**
     * Generate text asynchronously with streaming
     * @param prompt Input text prompt
     * @return Flow of partial text chunks as they're generated
     */
    fun generateTextStream(prompt: String): Flow<String>

    /**
     * Check if the engine is initialized and ready
     */
    fun isInitialized(): Boolean

    /**
     * Release resources and cleanup
     */
    fun release()
}

/**
 * Factory for creating LLMEngine instances
 */
expect object LLMEngineFactory {
    /**
     * Create a new LLM engine instance
     * @param config Configuration for the engine
     * @return LLMEngine instance
     */
    fun create(config: LLMConfig): LLMEngine
}
