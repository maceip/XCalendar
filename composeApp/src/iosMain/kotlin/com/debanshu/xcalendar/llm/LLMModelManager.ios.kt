package com.debanshu.xcalendar.llm

import com.debanshu.xcalendar.llm.native.*
import kotlinx.cinterop.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.Foundation.*
import kotlin.coroutines.resume

@OptIn(ExperimentalForeignApi::class)
actual class LLMModelManager {
    private val manager = MediaPipeLLMModelManager()

    actual suspend fun getAvailableModels(): List<LLMModelInfo> = withContext(Dispatchers.Default) {
        val models = manager.getAvailableModels() as List<*>

        models.mapNotNull { model ->
            (model as? MPLLMModelInfo)?.let {
                LLMModelInfo(
                    name = it.name ?: "",
                    displayName = it.displayName ?: "",
                    fileName = it.fileName ?: "",
                    size = it.size,
                    description = it.modelDescription ?: "",
                    isDownloaded = it.isDownloaded
                )
            }
        }
    }

    actual suspend fun downloadModel(
        modelInfo: LLMModelInfo,
        onProgress: (Float) -> Unit,
    ): Result<String> = withContext(Dispatchers.Default) {
        try {
            suspendCancellableCoroutine { continuation ->
                val mpModelInfo = MPLLMModelInfo().apply {
                    name = modelInfo.name
                    displayName = modelInfo.displayName
                    fileName = modelInfo.fileName
                    size = modelInfo.size
                    modelDescription = modelInfo.description
                    isDownloaded = modelInfo.isDownloaded
                }

                manager.downloadModel(
                    mpModelInfo,
                    progressCallback = { progress ->
                        onProgress(progress)
                    },
                    completion = { filePath, error ->
                        if (error != null) {
                            continuation.resume(
                                Result.failure(
                                    Exception("Download failed: ${error.localizedDescription}")
                                )
                            )
                        } else if (filePath != null) {
                            continuation.resume(Result.success(filePath))
                        } else {
                            continuation.resume(
                                Result.failure(Exception("Download failed: No path returned"))
                            )
                        }
                    }
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    actual fun getModelPath(modelInfo: LLMModelInfo): String? {
        val mpModelInfo = MPLLMModelInfo().apply {
            name = modelInfo.name
            displayName = modelInfo.displayName
            fileName = modelInfo.fileName
            size = modelInfo.size
            modelDescription = modelInfo.description
            isDownloaded = modelInfo.isDownloaded
        }

        return manager.getModelPath(mpModelInfo)
    }

    actual suspend fun deleteModel(modelInfo: LLMModelInfo): Result<Unit> = withContext(Dispatchers.Default) {
        try {
            memScoped {
                val mpModelInfo = MPLLMModelInfo().apply {
                    name = modelInfo.name
                    displayName = modelInfo.displayName
                    fileName = modelInfo.fileName
                    size = modelInfo.size
                    modelDescription = modelInfo.description
                    isDownloaded = modelInfo.isDownloaded
                }

                val errorPtr = alloc<ObjCObjectVar<NSError?>>()
                val success = manager.deleteModel(mpModelInfo, error = errorPtr.ptr)

                if (success && errorPtr.value == null) {
                    Result.success(Unit)
                } else {
                    Result.failure(
                        Exception("Delete failed: ${errorPtr.value?.localizedDescription}")
                    )
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    actual fun getTotalDownloadedSize(): Long {
        return manager.getTotalDownloadedSize()
    }
}
