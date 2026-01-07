package com.debanshu.xcalendar.llm

import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.onEach

/**
 * Example usage of the LLM Engine
 *
 * This file demonstrates how to use the on-device LLM capabilities
 * powered by MediaPipe LLM Inference API across Android and iOS
 */

/**
 * Example: Basic text generation
 */
suspend fun basicTextGenerationExample(modelPath: String) {
    // 1. Create configuration
    val config = LLMConfig(
        modelPath = modelPath,
        maxTokens = 512,
        temperature = 0.8f,
        topK = 40,
    )

    // 2. Create LLM engine
    val engine = LLMEngineFactory.create(config)

    // 3. Generate text
    when (val result = engine.generateText("Write a haiku about coding")) {
        is LLMResult.Success -> {
            println("Generated: ${result.text}")
        }
        is LLMResult.Error -> {
            println("Error: ${result.message}")
            result.throwable?.printStackTrace()
        }
    }

    // 4. Cleanup
    engine.release()
}

/**
 * Example: Streaming text generation
 */
suspend fun streamingTextGenerationExample(modelPath: String) {
    val config = LLMConfig(modelPath = modelPath)
    val engine = LLMEngineFactory.create(config)

    // Stream text as it's generated
    engine.generateTextStream("Explain quantum computing in simple terms")
        .onEach { chunk ->
            print(chunk) // Print each chunk as it arrives
        }
        .collect()

    engine.release()
}

/**
 * Example: Model management
 */
suspend fun modelManagementExample() {
    val modelManager = LLMModelManager()

    // 1. Get available models
    val models = modelManager.getAvailableModels()
    println("Available models: ${models.size}")

    models.forEach { model ->
        println("- ${model.displayName} (${model.size / 1_000_000}MB)")
        println("  Downloaded: ${model.isDownloaded}")
    }

    // 2. Download a model
    val gemma2b = models.first { it.name == "gemma-2b-it" }

    if (!gemma2b.isDownloaded) {
        val downloadResult = modelManager.downloadModel(gemma2b) { progress ->
            println("Download progress: ${(progress * 100).toInt()}%")
        }

        downloadResult.onSuccess { path ->
            println("Model downloaded to: $path")
        }.onFailure { error ->
            println("Download failed: ${error.message}")
        }
    }

    // 3. Get model path
    val modelPath = modelManager.getModelPath(gemma2b)
    println("Model path: $modelPath")

    // 4. Check storage usage
    val totalSize = modelManager.getTotalDownloadedSize()
    println("Total downloaded models size: ${totalSize / 1_000_000}MB")

    // 5. Delete a model if needed
    // modelManager.deleteModel(gemma2b)
}

/**
 * Example: Smart calendar event creation using LLM
 */
suspend fun smartEventCreationExample(modelPath: String, userInput: String): String? {
    val config = LLMConfig(
        modelPath = modelPath,
        temperature = 0.3f, // Lower temperature for more focused results
    )

    val engine = LLMEngineFactory.create(config)

    val prompt = """
        Parse the following user input and extract calendar event information.
        Return ONLY a JSON object with these fields: title, date, time, duration, location.
        If a field cannot be determined, use null.

        User input: "$userInput"

        JSON:
    """.trimIndent()

    val result = when (val llmResult = engine.generateText(prompt)) {
        is LLMResult.Success -> llmResult.text
        is LLMResult.Error -> {
            println("Error: ${llmResult.message}")
            null
        }
    }

    engine.release()
    return result
}

/**
 * Example: Event description enhancement
 */
suspend fun enhanceEventDescriptionExample(
    modelPath: String,
    eventTitle: String,
    basicDescription: String,
): String? {
    val config = LLMConfig(modelPath = modelPath)
    val engine = LLMEngineFactory.create(config)

    val prompt = """
        Enhance this calendar event description to be more professional and informative:

        Event: $eventTitle
        Current description: $basicDescription

        Enhanced description (2-3 sentences):
    """.trimIndent()

    val result = when (val llmResult = engine.generateText(prompt)) {
        is LLMResult.Success -> llmResult.text.trim()
        is LLMResult.Error -> null
    }

    engine.release()
    return result
}
