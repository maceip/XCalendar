# LLM Quick Start Checklist

## 🎯 Goal
Get on-device LLM working in XCalendar on both Android and iOS.

## ✅ What's Already Done

- [x] Kotlin Multiplatform API designed
- [x] Android implementation complete
- [x] iOS cinterop bridge created
- [x] Build configuration updated
- [x] Dependencies added
- [x] Documentation written
- [x] Example code provided

## 📋 What You Need to Do

### Android Setup (30 minutes)

#### Step 1: Initialize Platform Context
**File**: `androidApp/src/.../XCalendarApp.kt` (or similar Application class)

```kotlin
import com.debanshu.xcalendar.llm.LLMPlatformContext

class XCalendarApp : Application() {
    override fun onCreate() {
        super.onCreate()
        LLMPlatformContext.init(this)  // Add this line
    }
}
```

#### Step 2: Download Model
1. Go to [Kaggle - Gemma 2B](https://www.kaggle.com/models/google/gemma/tfLite/gemma-2b-it-cpu-int8)
2. Download `gemma-2b-it-cpu-int8.bin` (~2.5GB)
3. Place in `androidApp/src/main/assets/models/` or app storage

#### Step 3: Sync Gradle
```bash
./gradlew clean build
```

#### Step 4: Test
```kotlin
val config = LLMConfig(
    modelPath = "file:///android_asset/models/gemma-2b-it-cpu-int8.bin"
)
val engine = LLMEngineFactory.create(config)
val result = engine.generateText("Hello!")
println(result)
engine.release()
```

**Expected Result**: Generated text response

---

### iOS Setup (45 minutes)

#### Step 1: Install CocoaPods
```bash
cd iosApp
pod install
```

**Expected Output**: Pods installed, `iosApp.xcworkspace` created

#### Step 2: Open Workspace
```bash
open iosApp.xcworkspace
```

⚠️ **Important**: Open `.xcworkspace`, NOT `.xcodeproj`

#### Step 3: Add Objective-C Bridge to Xcode

1. In Xcode, right-click on `iosApp` folder
2. Select "Add Files to iosApp"
3. Navigate to `composeApp/src/nativeInterop/objc/`
4. Add both:
   - `MediaPipeLLMBridge.h`
   - `MediaPipeLLMBridge.m`
5. Ensure "Copy items if needed" is **unchecked**
6. Ensure "Add to targets: iosApp" is **checked**

#### Step 4: Enable MediaPipe Integration

In `MediaPipeLLMBridge.m`, uncomment the MediaPipe imports and implementation:

```objective-c
// Change this:
// #import <MediaPipeTasksGenAI/MediaPipeTasksGenAI.h>

// To this:
#import <MediaPipeTasksGenAI/MediaPipeTasksGenAI.h>
```

Then uncomment all the actual MediaPipe code (search for `// TODO:` comments).

#### Step 5: Download Model
1. Download `gemma-2b-it-cpu-int8.bin` from Kaggle
2. In Xcode, add to project:
   - Right-click iosApp → Add Files
   - Select the model file
   - **Check** "Copy items if needed"
   - **Check** "Add to targets: iosApp"

#### Step 6: Build
```bash
# In Xcode: Product → Build (⌘B)
```

**Expected Result**: Build succeeds

#### Step 7: Test
```kotlin
val modelPath = Bundle.main.pathForResource("gemma-2b-it-cpu-int8", "bin")
val config = LLMConfig(modelPath = modelPath!!)
val engine = LLMEngineFactory.create(config)
val result = engine.generateText("Hello!")
println(result)
engine.release()
```

**Expected Result**: Generated text response

---

## 🧪 Verification Tests

### Test 1: Basic Generation
```kotlin
suspend fun testBasicGeneration() {
    val engine = LLMEngineFactory.create(config)
    val result = engine.generateText("What is 2+2?")
    assert(result is LLMResult.Success)
    println("✅ Basic generation works")
    engine.release()
}
```

### Test 2: Model Management
```kotlin
suspend fun testModelManagement() {
    val manager = LLMModelManager()
    val models = manager.getAvailableModels()
    assert(models.isNotEmpty())
    println("✅ Model management works: ${models.size} models found")
}
```

### Test 3: Error Handling
```kotlin
suspend fun testErrorHandling() {
    val config = LLMConfig(modelPath = "/invalid/path")
    try {
        val engine = LLMEngineFactory.create(config)
        engine.release()
        println("❌ Should have failed with invalid path")
    } catch (e: Exception) {
        println("✅ Error handling works")
    }
}
```

---

## 🐛 Common Issues & Fixes

### Android

| Issue | Fix |
|-------|-----|
| `LLMPlatformContext not initialized` | Add `LLMPlatformContext.init(this)` in Application.onCreate() |
| `Model file not found` | Check file path, use `file:///android_asset/` for assets |
| `Out of memory` | Use 2B model instead of 7B, close other apps |
| Gradle sync fails | Run `./gradlew clean`, check internet connection |

### iOS

| Issue | Fix |
|-------|-----|
| `pod install` fails | Run `sudo gem install cocoapods` |
| Framework not found | Open `.xcworkspace` not `.xcodeproj` |
| Bridge header not found | Add MediaPipeLLMBridge files to Xcode project |
| MediaPipe symbols undefined | Uncomment MediaPipe imports in bridge, rebuild |
| Model not found | Check model is added to Xcode target |

---

## 📊 Success Criteria

You'll know it's working when:

✅ Android app generates text without errors
✅ iOS app generates text without errors
✅ Text generation takes reasonable time (5-10 seconds for short prompts)
✅ No crashes or memory issues
✅ Can query available models
✅ Models show correct download status

---

## 🎓 Learning Resources

**If you get stuck:**

1. **Documentation**:
   - `LLM_INTEGRATION_GUIDE.md` - Comprehensive guide
   - `LLM_README.md` - Quick reference
   - `LLMExample.kt` - Usage examples

2. **External Resources**:
   - [MediaPipe LLM Docs](https://ai.google.dev/edge/mediapipe/solutions/genai/llm_inference)
   - [Kotlin/Native Interop](https://kotlinlang.org/docs/native-objc-interop.html)

3. **Community**:
   - [MediaPipe Issues](https://github.com/google-ai-edge/mediapipe/issues)
   - [LiteRT-LM Discussions](https://github.com/google-ai-edge/LiteRT-LM/discussions)

---

## ⏱️ Time Estimates

- **Android Setup**: 30 minutes
- **iOS Setup**: 45 minutes
- **Testing**: 15 minutes
- **Total**: ~1.5 hours

---

## 🚀 Next Steps After Setup

Once basic generation works:

1. **Integrate with UI**: Add LLM features to calendar screens
2. **Smart Event Creation**: Parse natural language into events
3. **Event Enhancement**: Auto-generate descriptions
4. **Model Optimization**: Test different models for speed/quality
5. **User Preferences**: Add settings for model selection
6. **Performance Tuning**: Optimize for battery and memory

---

## 📝 Notes

- **Model Size**: Gemma 2B (~2.5GB) is recommended for mobile
- **Internet**: Only needed for downloading models, not inference
- **Privacy**: All processing happens on-device
- **Performance**: First generation is slower (model loading)
- **Memory**: Close other apps for best performance

---

**Ready to start?** Begin with Android (easier) then move to iOS.

**Questions?** Check the troubleshooting sections in the guides.

**Good luck!** 🎉
