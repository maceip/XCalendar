package com.debanshu.xcalendar.llm

/**
 * Information about an available LLM model
 */
data class LLMModelInfo(
    val name: String,
    val displayName: String,
    val fileName: String,
    val size: Long,
    val description: String,
    val isDownloaded: Boolean = false,
)

/**
 * Manages LLM model downloads and storage
 */
expect class LLMModelManager {
    /**
     * Get list of available models
     */
    suspend fun getAvailableModels(): List<LLMModelInfo>

    /**
     * Download a model
     * @param modelInfo Model to download
     * @param onProgress Progress callback (0.0 to 1.0)
     */
    suspend fun downloadModel(
        modelInfo: LLMModelInfo,
        onProgress: (Float) -> Unit = {},
    ): Result<String>

    /**
     * Get local path for a downloaded model
     * @param modelInfo Model info
     * @return Local file path or null if not downloaded
     */
    fun getModelPath(modelInfo: LLMModelInfo): String?

    /**
     * Delete a downloaded model
     */
    suspend fun deleteModel(modelInfo: LLMModelInfo): Result<Unit>

    /**
     * Get total size of downloaded models
     */
    fun getTotalDownloadedSize(): Long
}
