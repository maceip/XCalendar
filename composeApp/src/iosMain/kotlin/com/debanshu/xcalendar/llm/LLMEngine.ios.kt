package com.debanshu.xcalendar.llm

import com.debanshu.xcalendar.llm.native.*
import kotlinx.cinterop.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.Foundation.*
import platform.UIKit.UIDevice
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * iOS version detection
 */
@OptIn(ExperimentalForeignApi::class)
object iOSVersion {
    fun getMajorVersion(): Int {
        val version = UIDevice.currentDevice.systemVersion
        return version.split(".").firstOrNull()?.toIntOrNull() ?: 0
    }

    fun supportsWebGPU(): Boolean {
        // WebGPU is available in iOS 26+
        return getMajorVersion() >= 26
    }
}

/**
 * Hybrid LLM Engine for iOS
 * - iOS 26+: Uses WebView with WebGPU for GPU acceleration
 * - iOS <26: Uses native MediaPipe with CPU
 */
@OptIn(ExperimentalForeignApi::class)
actual class LLMEngine {
    private var nativeBridge: MediaPipeLLMBridge? = null
    private var webViewEngine: WebViewLLMEngine? = null
    private var config: LLMConfig? = null
    private val useWebGPU: Boolean = iOSVersion.supportsWebGPU()

    actual fun initialize(config: LLMConfig) {
        this.config = config

        if (useWebGPU) {
            // iOS 26+: Use WebView with WebGPU (GPU accelerated)
            println("iOS ${iOSVersion.getMajorVersion()}: Using WebGPU path")
            webViewEngine = WebViewLLMEngine()
            val success = webViewEngine?.initialize(config) ?: false

            if (!success) {
                println("WebGPU initialization failed, falling back to native")
                initializeNative(config)
            }
        } else {
            // iOS <26: Use native MediaPipe (CPU only)
            println("iOS ${iOSVersion.getMajorVersion()}: Using native CPU path")
            initializeNative(config)
        }
    }

    private fun initializeNative(config: LLMConfig) {
        nativeBridge = MediaPipeLLMBridge()

        val mpConfig = MPLLMConfig(
            modelPath = config.modelPath,
            maxTokens = config.maxTokens.toLong(),
            temperature = config.temperature,
            topK = config.topK.toLong(),
            randomSeed = config.randomSeed.toLong()
        )

        memScoped {
            val errorPtr = alloc<ObjCObjectVar<NSError?>>()
            val success = nativeBridge?.initializeWithConfig(mpConfig, error = errorPtr.ptr)

            if (success == false || errorPtr.value != null) {
                val error = errorPtr.value
                throw IllegalStateException(
                    "Failed to initialize LLM Engine: ${error?.localizedDescription}"
                )
            }
        }
    }

    actual suspend fun generateText(prompt: String): LLMResult = withContext(Dispatchers.Default) {
        // Route to appropriate implementation
        if (webViewEngine != null) {
            webViewEngine!!.generateText(prompt)
        } else {
            generateTextNative(prompt)
        }
    }

    private suspend fun generateTextNative(prompt: String): LLMResult {
        try {
            val currentBridge = nativeBridge
                ?: return LLMResult.Error("LLM Engine not initialized")

            return memScoped {
                val errorPtr = alloc<ObjCObjectVar<NSError?>>()
                val result = currentBridge.generateText(prompt, error = errorPtr.ptr)

                if (errorPtr.value != null) {
                    val error = errorPtr.value
                    return@memScoped LLMResult.Error(
                        "Generation failed: ${error?.localizedDescription}"
                    )
                }

                result?.let {
                    LLMResult.Success(it)
                } ?: LLMResult.Error("No result returned")
            }
        } catch (e: Exception) {
            return LLMResult.Error("Generation failed: ${e.message}", e)
        }
    }

    actual fun generateTextStream(prompt: String): Flow<String> {
        return if (webViewEngine != null) {
            webViewEngine!!.generateTextStream(prompt)
        } else {
            generateTextStreamNative(prompt)
        }
    }

    private fun generateTextStreamNative(prompt: String): Flow<String> = flow {
        val currentBridge = nativeBridge
            ?: throw IllegalStateException("LLM Engine not initialized")

        suspendCancellableCoroutine { continuation ->
            currentBridge.generateTextStream(prompt) { partialResult, error ->
                if (error != null) {
                    continuation.resumeWithException(
                        Exception("Stream generation failed: ${error.localizedDescription}")
                    )
                } else if (partialResult != null) {
                    continuation.resume(Unit)
                }
            }
        }

        emit("Streaming not fully implemented - use generateText")
    }

    actual fun isInitialized(): Boolean {
        return if (webViewEngine != null) {
            webViewEngine!!.isInitialized()
        } else {
            nativeBridge?.isInitialized() ?: false
        }
    }

    actual fun release() {
        webViewEngine?.release()
        webViewEngine = null

        nativeBridge?.release()
        nativeBridge = null

        config = null
    }

    /**
     * Get information about which implementation is being used
     */
    fun getImplementationInfo(): Map<String, String> {
        return mapOf(
            "platform" to "iOS",
            "version" to iOSVersion.getMajorVersion().toString(),
            "implementation" to if (webViewEngine != null) "WebGPU" else "Native CPU",
            "acceleration" to if (webViewEngine != null) "GPU (WebGPU)" else "CPU"
        )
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
