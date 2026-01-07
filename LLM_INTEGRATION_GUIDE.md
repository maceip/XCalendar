# LLM Integration Guide for XCalendar

## Overview

XCalendar now includes on-device LLM (Large Language Model) support using **MediaPipe LLM Inference API**, which is built on top of Google's LiteRT-LM framework. This enables powerful AI features completely on-device, with no cloud dependencies.

## Architecture

```
┌─────────────────────────────────────────────┐
│    Kotlin Multiplatform Common API         │
│    (expect/actual declarations)            │
└─────────────────────────────────────────────┘
                    │
        ┌───────────┴───────────┐
        │                       │
┌───────▼────────┐    ┌─────────▼──────────┐
│  Android Impl  │    │    iOS Impl        │
│                │    │                    │
│  MediaPipe     │    │  MediaPipe via     │
│  (Kotlin API)  │    │  Obj-C cinterop    │
│                │    │                    │
│  Direct Java   │    │  Bridge layer      │
│  bindings      │    │  + CocoaPods       │
└────────────────┘    └────────────────────┘
```

## Technology Stack

- **Base Framework**: MediaPipe LLM Inference API
- **Underlying Runtime**: LiteRT-LM (built on LiteRT)
- **Android Integration**: Direct Kotlin/Java bindings
- **iOS Integration**: Objective-C bridge with cinterop
- **Platforms**: Android (API 30+), iOS (15.0+)

## Features

✅ On-device text generation (no internet required)
✅ Streaming text generation
✅ Model management (download, storage, deletion)
✅ Cross-platform API (Android & iOS)
✅ Hardware acceleration (CPU/GPU/NPU where available)
✅ Privacy-first (all inference happens locally)

## Setup Instructions

### 1. Android Setup

The Android dependency is already configured in `build.gradle.kts`:

```kotlin
androidMain.dependencies {
    implementation("com.google.mediapipe:tasks-genai:0.10.14")
}
```

#### Initialize the platform context

In your Android `Application` class:

```kotlin
class XCalendarApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Initialize LLM platform context
        LLMPlatformContext.init(this)
    }
}
```

### 2. iOS Setup

#### Step 1: Install CocoaPods dependencies

```bash
cd iosApp
pod install
```

This installs MediaPipe frameworks defined in `Podfile`:
- MediaPipeTasksGenAI
- MediaPipeTasksGenAIC

#### Step 2: Build the Objective-C bridge

The Objective-C bridge files are located in:
- `composeApp/src/nativeInterop/objc/MediaPipeLLMBridge.h`
- `composeApp/src/nativeInterop/objc/MediaPipeLLMBridge.m`

You'll need to:
1. Add these files to your Xcode project
2. Link them with the KMP framework
3. Ensure they're compiled as part of the iOS build

#### Step 3: Configure Xcode project

1. Open `iosApp.xcworkspace` (NOT .xcodeproj)
2. Add Objective-C bridge files to the project
3. Update build settings:
   - Set iOS deployment target to 15.0+
   - Add framework search paths for CocoaPods
   - Enable module stability

### 3. Model Setup

#### Download Models

Models can be obtained from:
- **Kaggle**: [Gemma Models](https://www.kaggle.com/models/google/gemma)
- **Hugging Face**: [LiteRT Community](https://huggingface.co/litert-community)

Recommended models for mobile:
- **Gemma 2B IT**: ~2.5GB, good for most tasks
- **Gemma 3N E2B IT**: ~2GB, optimized for edge devices

#### Add Models to Your App

**Android**:
- Place models in `assets/` folder, or
- Download at runtime to app storage

**iOS**:
- Add models to Xcode project bundle, or
- Download at runtime to documents directory

## Usage

### Basic Text Generation

```kotlin
import com.debanshu.xcalendar.llm.*

suspend fun generateText() {
    // 1. Configure
    val config = LLMConfig(
        modelPath = "/path/to/model.bin",
        maxTokens = 512,
        temperature = 0.8f,
        topK = 40
    )

    // 2. Create engine
    val engine = LLMEngineFactory.create(config)

    // 3. Generate
    when (val result = engine.generateText("Your prompt here")) {
        is LLMResult.Success -> println(result.text)
        is LLMResult.Error -> println("Error: ${result.message}")
    }

    // 4. Cleanup
    engine.release()
}
```

### Streaming Generation

```kotlin
suspend fun streamGeneration() {
    val engine = LLMEngineFactory.create(config)

    engine.generateTextStream("Write a story...")
        .collect { chunk ->
            print(chunk) // Display each token as it arrives
        }

    engine.release()
}
```

### Model Management

```kotlin
suspend fun manageModels() {
    val manager = LLMModelManager()

    // List available models
    val models = manager.getAvailableModels()

    // Download a model
    val gemma = models.first { it.name == "gemma-2b-it" }
    manager.downloadModel(gemma) { progress ->
        println("Progress: ${(progress * 100).toInt()}%")
    }

    // Get model path
    val path = manager.getModelPath(gemma)

    // Check storage
    val totalSize = manager.getTotalDownloadedSize()
    println("Total: ${totalSize / 1_000_000}MB")
}
```

## XCalendar-Specific Use Cases

### 1. Smart Event Creation

```kotlin
suspend fun createEventFromNaturalLanguage(input: String) {
    val prompt = """
        Parse this into calendar event details:
        "$input"

        Return JSON with: title, date, time, duration, location
    """.trimIndent()

    val result = engine.generateText(prompt)
    // Parse JSON and create event
}
```

Example inputs:
- "Meeting with John tomorrow at 2pm for 1 hour"
- "Dentist appointment next Tuesday 10am"
- "Team lunch at Pizza Place Friday noon"

### 2. Event Description Enhancement

```kotlin
suspend fun enhanceDescription(title: String, description: String): String {
    val prompt = """
        Make this event description more professional:
        Event: $title
        Description: $description
    """.trimIndent()

    return when (val result = engine.generateText(prompt)) {
        is LLMResult.Success -> result.text
        is LLMResult.Error -> description // Fallback to original
    }
}
```

### 3. Schedule Suggestions

```kotlin
suspend fun suggestOptimalTime(
    existingEvents: List<Event>,
    newEventDuration: Int
): String {
    val prompt = """
        Given these existing events: ${existingEvents.joinToString()}
        Suggest the best time for a ${newEventDuration}min meeting.
    """.trimIndent()

    return engine.generateText(prompt)
}
```

## Performance Considerations

### Model Size vs Performance

| Model | Size | Speed | Quality | Best For |
|-------|------|-------|---------|----------|
| Gemma 2B | ~2.5GB | Fast | Good | General tasks, quick responses |
| Gemma 7B | ~7GB | Slower | Better | Complex reasoning, high quality |

### Optimization Tips

1. **Lazy Loading**: Only initialize LLM when needed
2. **Model Caching**: Keep engine instance alive for multiple requests
3. **Background Processing**: Run generation on background threads
4. **Quantization**: Use INT8 quantized models (smaller, faster)
5. **Hardware Acceleration**: Enable GPU/NPU when available

### Memory Management

```kotlin
// Good: Reuse engine for multiple requests
val engine = LLMEngineFactory.create(config)
try {
    result1 = engine.generateText(prompt1)
    result2 = engine.generateText(prompt2)
} finally {
    engine.release()
}

// Avoid: Creating new engine for each request (slow)
```

## Troubleshooting

### Android Issues

**Problem**: `LLMPlatformContext not initialized`
**Solution**: Call `LLMPlatformContext.init(context)` in Application.onCreate()

**Problem**: Model file not found
**Solution**: Verify model path. Use absolute paths or assets:// URLs

**Problem**: Out of memory
**Solution**: Use smaller model (2B instead of 7B) or INT8 quantization

### iOS Issues

**Problem**: CocoaPods not found
**Solution**: Install CocoaPods: `sudo gem install cocoapods`

**Problem**: Framework not found
**Solution**: Run `pod install` in iosApp directory, open `.xcworkspace`

**Problem**: Linker errors with Objective-C bridge
**Solution**: Ensure MediaPipeLLMBridge.m is added to Xcode project target

**Problem**: Cinterop compilation fails
**Solution**: Check that header paths are correct in MediaPipeLLM.def

## Current Limitations

1. **Streaming Implementation**: iOS streaming is placeholder (uses async instead)
2. **Model Download**: URLs need to be configured for actual downloads
3. **GPU Acceleration**: iOS GPU support depends on MediaPipe version
4. **Model Format**: Currently supports .bin format, migrating to .litertlm

## Next Steps

### Production Readiness Checklist

- [ ] Implement proper streaming for iOS (use Channels)
- [ ] Configure actual model download URLs
- [ ] Add model format conversion tools
- [ ] Implement retry logic for failed downloads
- [ ] Add telemetry for performance monitoring
- [ ] Create UI for model management
- [ ] Add user preferences for model selection
- [ ] Implement prompt templates system
- [ ] Add output validation/sanitization
- [ ] Create comprehensive unit tests

### Future Enhancements

- [ ] Multi-modal support (image + text)
- [ ] Fine-tuning for calendar-specific tasks
- [ ] LoRA adapters for personalization
- [ ] Offline voice input integration
- [ ] Smart scheduling AI agent
- [ ] Natural language search
- [ ] Automated event categorization

## Resources

- [MediaPipe LLM Inference Docs](https://ai.google.dev/edge/mediapipe/solutions/genai/llm_inference)
- [LiteRT-LM GitHub](https://github.com/google-ai-edge/LiteRT-LM)
- [Gemma Models on Kaggle](https://www.kaggle.com/models/google/gemma)
- [LiteRT Community on Hugging Face](https://huggingface.co/litert-community)

## License

The LLM integration uses:
- **MediaPipe**: Apache 2.0 License
- **LiteRT/LiteRT-LM**: Apache 2.0 License
- **Gemma Models**: Gemma Terms of Use (check model-specific licenses)

## Support

For issues with:
- **XCalendar LLM Integration**: File issue in XCalendar repo
- **MediaPipe**: [MediaPipe GitHub Issues](https://github.com/google-ai-edge/mediapipe/issues)
- **LiteRT-LM**: [LiteRT-LM GitHub Issues](https://github.com/google-ai-edge/LiteRT-LM/issues)
