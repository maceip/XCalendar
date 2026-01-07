//
//  MediaPipeLLMBridge.h
//  XCalendar LLM Bridge
//
//  Objective-C bridge for MediaPipe LLM Inference API
//  This allows Kotlin/Native to interact with MediaPipe's Swift/Objective-C APIs
//

#import <Foundation/Foundation.h>

NS_ASSUME_NONNULL_BEGIN

/**
 * Configuration for LLM inference
 */
@interface MPLLMConfig : NSObject

@property (nonatomic, copy) NSString *modelPath;
@property (nonatomic, assign) NSInteger maxTokens;
@property (nonatomic, assign) float temperature;
@property (nonatomic, assign) NSInteger topK;
@property (nonatomic, assign) NSInteger randomSeed;

- (instancetype)initWithModelPath:(NSString *)modelPath
                        maxTokens:(NSInteger)maxTokens
                      temperature:(float)temperature
                             topK:(NSInteger)topK
                       randomSeed:(NSInteger)randomSeed;

@end

/**
 * Callback for streaming text generation
 */
typedef void (^MPLLMStreamCallback)(NSString * _Nullable partialResult, NSError * _Nullable error);

/**
 * Callback for async text generation
 */
typedef void (^MPLLMCompletionCallback)(NSString * _Nullable result, NSError * _Nullable error);

/**
 * Bridge to MediaPipe LLM Inference API
 */
@interface MediaPipeLLMBridge : NSObject

/**
 * Initialize the LLM engine with configuration
 * @param config Configuration object
 * @param error Output error if initialization fails
 * @return YES if successful, NO otherwise
 */
- (BOOL)initializeWithConfig:(MPLLMConfig *)config error:(NSError **)error;

/**
 * Generate text synchronously
 * @param prompt Input text prompt
 * @param error Output error if generation fails
 * @return Generated text or nil if failed
 */
- (NSString * _Nullable)generateText:(NSString *)prompt error:(NSError **)error;

/**
 * Generate text asynchronously
 * @param prompt Input text prompt
 * @param completion Completion callback with result or error
 */
- (void)generateTextAsync:(NSString *)prompt completion:(MPLLMCompletionCallback)completion;

/**
 * Generate text with streaming
 * @param prompt Input text prompt
 * @param callback Stream callback called for each partial result
 */
- (void)generateTextStream:(NSString *)prompt callback:(MPLLMStreamCallback)callback;

/**
 * Check if engine is initialized
 * @return YES if initialized, NO otherwise
 */
- (BOOL)isInitialized;

/**
 * Release resources
 */
- (void)release;

@end

/**
 * Model information
 */
@interface MPLLMModelInfo : NSObject

@property (nonatomic, copy) NSString *name;
@property (nonatomic, copy) NSString *displayName;
@property (nonatomic, copy) NSString *fileName;
@property (nonatomic, assign) int64_t size;
@property (nonatomic, copy) NSString *modelDescription;
@property (nonatomic, assign) BOOL isDownloaded;

@end

/**
 * Download progress callback
 */
typedef void (^MPLLMDownloadProgressCallback)(float progress);

/**
 * Download completion callback
 */
typedef void (^MPLLMDownloadCompletionCallback)(NSString * _Nullable filePath, NSError * _Nullable error);

/**
 * Model manager bridge
 */
@interface MediaPipeLLMModelManager : NSObject

/**
 * Get list of available models
 * @return Array of model info objects
 */
- (NSArray<MPLLMModelInfo *> *)getAvailableModels;

/**
 * Download a model
 * @param modelInfo Model to download
 * @param progressCallback Progress callback
 * @param completion Completion callback
 */
- (void)downloadModel:(MPLLMModelInfo *)modelInfo
     progressCallback:(MPLLMDownloadProgressCallback _Nullable)progressCallback
           completion:(MPLLMDownloadCompletionCallback)completion;

/**
 * Get local path for a model
 * @param modelInfo Model info
 * @return Local file path or nil if not downloaded
 */
- (NSString * _Nullable)getModelPath:(MPLLMModelInfo *)modelInfo;

/**
 * Delete a model
 * @param modelInfo Model to delete
 * @param error Output error if deletion fails
 * @return YES if successful, NO otherwise
 */
- (BOOL)deleteModel:(MPLLMModelInfo *)modelInfo error:(NSError **)error;

/**
 * Get total size of downloaded models
 * @return Total size in bytes
 */
- (int64_t)getTotalDownloadedSize;

@end

NS_ASSUME_NONNULL_END
