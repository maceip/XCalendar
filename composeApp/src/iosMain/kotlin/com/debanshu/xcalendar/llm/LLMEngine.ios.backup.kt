package com.debanshu.xcalendar.llm

import com.debanshu.xcalendar.llm.native.*
import kotlinx.cinterop.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.Foundation.*
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@OptIn(ExperimentalForeignApi::class)
actual class LLMEngine {
    private var bridge: MediaPipeLLMBridge? = null
    private var config: LLMConfig? = null

    actual fun initialize(config: LLMConfig) {
        this.config = config

        bridge = MediaPipeLLMBridge()

        val mpConfig = MPLLMConfig(
            modelPath = config.modelPath,
            maxTokens = config.maxTokens.toLong(),
            temperature = config.temperature,
            topK = config.topK.toLong(),
            randomSeed = config.randomSeed.toLong()
        )

        memScoped {
            val errorPtr = alloc<ObjCObjectVar<NSError?>>()
            val success = bridge?.initializeWithConfig(mpConfig, error = errorPtr.ptr)

            if (success == false || errorPtr.value != null) {
                val error = errorPtr.value
                throw IllegalStateException(
                    "Failed to initialize LLM Engine: ${error?.localizedDescription}"
                )
            }
        }
    }

    actual suspend fun generateText(prompt: String): LLMResult = withContext(Dispatchers.Default) {
        try {
            val currentBridge = bridge
                ?: return@withContext LLMResult.Error("LLM Engine not initialized")

            memScoped {
                val errorPtr = alloc<ObjCObjectVar<NSError?>>()
                val result = currentBridge.generateText(prompt, error = errorPtr.ptr)

                if (errorPtr.value != null) {
                    val error = errorPtr.value
                    return@withContext LLMResult.Error(
                        "Generation failed: ${error?.localizedDescription}"
                    )
                }

                result?.let {
                    LLMResult.Success(it)
                } ?: LLMResult.Error("No result returned")
            }
        } catch (e: Exception) {
            LLMResult.Error("Generation failed: ${e.message}", e)
        }
    }

    actual fun generateTextStream(prompt: String): Flow<String> = flow {
        val currentBridge = bridge
            ?: throw IllegalStateException("LLM Engine not initialized")

        suspendCancellableCoroutine { continuation ->
            currentBridge.generateTextStream(prompt) { partialResult, error ->
                if (error != null) {
                    continuation.resumeWithException(
                        Exception("Stream generation failed: ${error.localizedDescription}")
                    )
                } else if (partialResult != null) {
                    // Note: MediaPipe streaming calls this callback multiple times
                    // For proper streaming, we'd need to collect results via a channel
                    // This is a simplified implementation
                    continuation.resume(Unit)
                }
            }
        }

        // Placeholder - in production, use a Channel to collect streaming results
        emit("Streaming not fully implemented - use generateText")
    }

    actual fun isInitialized(): Boolean {
        return bridge?.isInitialized() ?: false
    }

    actual fun release() {
        bridge?.release()
        bridge = null
        config = null
    }
}

@OptIn(ExperimentalForeignApi::class)
actual object LLMEngineFactory {
    actual fun create(config: LLMConfig): LLMEngine {
        return LLMEngine().apply {
            initialize(config)
        }
    }
}
