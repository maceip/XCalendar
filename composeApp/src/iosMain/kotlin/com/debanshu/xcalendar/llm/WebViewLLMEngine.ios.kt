package com.debanshu.xcalendar.llm

import kotlinx.cinterop.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import platform.Foundation.*
import platform.WebKit.*
import platform.darwin.NSObject

/**
 * WebView-based LLM Engine for iOS using WebGPU
 * This provides GPU acceleration on iOS 26+ via Safari's WebGPU implementation
 */
@OptIn(ExperimentalForeignApi::class)
class WebViewLLMEngine : NSObject(), WKScriptMessageHandlerProtocol {
    private var webView: WKWebView? = null
    private var isReady = false
    private val pendingCallbacks = mutableMapOf<String, CompletableDeferred<String>>()

    override fun userContentController(
        userContentController: WKUserContentController,
        didReceiveScriptMessage: WKScriptMessage
    ) {
        val body = didReceiveScriptMessage.body
        val name = didReceiveScriptMessage.name

        when (name) {
            "llmReady" -> {
                isReady = true
                println("LLM WebView ready")
            }
            "llmResult" -> {
                // Handle generation results
                if (body is NSDictionary) {
                    val callbackId = body.objectForKey("callbackId") as? String
                    val result = body.objectForKey("result") as? String

                    callbackId?.let { id ->
                        pendingCallbacks[id]?.complete(result ?: "")
                        pendingCallbacks.remove(id)
                    }
                }
            }
        }
    }

    fun initialize(config: LLMConfig): Boolean {
        return try {
            // Configure WKWebView
            val configuration = WKWebViewConfiguration()
            val contentController = WKUserContentController()

            // Add message handlers
            contentController.addScriptMessageHandler(this, "llmReady")
            contentController.addScriptMessageHandler(this, "llmResult")

            // Enable WebGPU (requires iOS 16+)
            configuration.preferences.apply {
                @Suppress("DEPRECATION")
                javaScriptEnabled = true
            }

            configuration.userContentController = contentController

            // Create WebView
            webView = WKWebView(frame = platform.CoreGraphics.CGRectZero, configuration = configuration)

            // Load HTML with LLM engine
            val htmlPath = NSBundle.mainBundle.pathForResource("llm-web/index", "html")
            if (htmlPath != null) {
                val htmlURL = NSURL.fileURLWithPath(htmlPath)
                val request = NSURLRequest.requestWithURL(htmlURL)
                webView?.loadRequest(request)

                // Wait a bit for initialization
                NSThread.sleepForTimeInterval(2.0)

                // Initialize the LLM engine via JavaScript
                val configJSON = """
                    {
                        "modelPath": "${config.modelPath}",
                        "maxTokens": ${config.maxTokens},
                        "temperature": ${config.temperature},
                        "topK": ${config.topK}
                    }
                """.trimIndent()

                evaluateJavaScript("window.LLMBridge.initialize($configJSON)")

                true
            } else {
                println("Error: Could not find llm-web/index.html")
                false
            }
        } catch (e: Exception) {
            println("Failed to initialize WebView LLM: ${e.message}")
            false
        }
    }

    suspend fun generateText(prompt: String): LLMResult {
        if (!isReady) {
            return LLMResult.Error("WebView not ready")
        }

        return try {
            val callbackId = NSUUID.UUID().UUIDString
            val deferred = CompletableDeferred<String>()
            pendingCallbacks[callbackId] = deferred

            val escapedPrompt = prompt.replace("'", "\\'")
            val script = """
                (async () => {
                    const result = await window.LLMBridge.generateText('$escapedPrompt');
                    window.webkit.messageHandlers.llmResult.postMessage({
                        callbackId: '$callbackId',
                        result: JSON.stringify(result)
                    });
                })();
            """.trimIndent()

            evaluateJavaScript(script)

            val resultJSON = deferred.await()
            // Parse result
            // Note: Simplified - in production, parse JSON properly
            LLMResult.Success(resultJSON)
        } catch (e: Exception) {
            LLMResult.Error("Generation failed: ${e.message}", e)
        }
    }

    fun generateTextStream(prompt: String): Flow<String> = flow {
        // Streaming implementation
        val escapedPrompt = prompt.replace("'", "\\'")

        val script = """
            window.streamCallback = (chunk) => {
                window.webkit.messageHandlers.llmStream.postMessage(chunk);
            };
            window.LLMBridge.generateTextStream('$escapedPrompt', 'streamCallback');
        """.trimIndent()

        evaluateJavaScript(script)

        // Emit placeholder
        emit("Streaming via WebView")
    }

    fun isInitialized(): Boolean = isReady

    fun release() {
        webView?.stopLoading()
        webView = null
        isReady = false
        pendingCallbacks.clear()
    }

    private fun evaluateJavaScript(script: String) {
        webView?.evaluateJavaScript(script) { result, error ->
            if (error != null) {
                println("JavaScript error: ${error.localizedDescription}")
            }
        }
    }

    /**
     * Get system info including WebGPU support
     */
    suspend fun getSystemInfo(): Map<String, Any> {
        val script = "window.LLMBridge.getSystemInfo()"
        // Return info about WebGPU support
        return mapOf(
            "webGPUSupported" to "unknown",
            "platform" to "iOS WebView"
        )
    }
}
