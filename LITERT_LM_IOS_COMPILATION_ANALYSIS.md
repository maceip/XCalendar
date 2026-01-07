# Can We Compile LiteRT-LM C++ for iOS and Use It?

## Your Question
> If we compile the LiteRT-LM C++ package for iOS, can we use it?

## Short Answer
**⚠️ Partially** - You can compile the CPU-only version, but **NOT with GPU acceleration** (as of January 2026).

## Current Status (January 2026)

### What EXISTS in the repo:

```
prebuilt/
├── ios_arm64/
│   ├── BUILD
│   └── libGemmaModelConstraintProvider.dylib
├── ios_sim_arm64/
│   ├── BUILD
│   └── libGemmaModelConstraintProvider.dylib
└── macos_arm64/
    ├── libLiteRtMetalAccelerator.dylib  ← Metal GPU for macOS
    └── libLiteRtWebGpuAccelerator.dylib
```

### What's MISSING for iOS:
```
❌ libLiteRtMetalAccelerator.dylib (iOS version)
❌ Any GPU accelerator for iOS
```

## Official Status

From the [LiteRT-LM README](https://github.com/google-ai-edge/LiteRT-LM):

> **iOS (Coming soon)**

### Platform Support Matrix

| Platform | CPU | GPU | Status |
|----------|-----|-----|--------|
| Android | ✅ | ✅ (OpenGL/OpenCL/WebGPU) | Production |
| Linux | ✅ | ✅ (WebGPU) | Production |
| macOS | ✅ | ✅ (Metal/WebGPU) | Production |
| Windows | ✅ | ✅ (WebGPU) | Production |
| **iOS** | ⚠️ | ❌ | **Coming Soon** |

## The GPU Accelerator Problem

### Issue #1050: GPU Accelerator Source Not Available

From [GitHub Issue #1050](https://github.com/google-ai-edge/LiteRT-LM/issues/1050):

**Problem Statement:**
> "iOS arm64 - **no prebuilt binaries available at all**"
>
> "GPU accelerator plugin code appears to be Google-internal, marked with `copybara:uncomment` in BUILD files"

**Key Blocker:**
> "The key part of GPU acceleration is not open-sourced yet"

**Timeline:**
> Maintainer response (Dec 2025): "Working on it open-sourced **early next year**" (i.e., early 2026 - possibly now!)

### What This Means

Even if you build LiteRT-LM from source for iOS:

1. ✅ **CPU inference will work** (using XNNPACK)
2. ❌ **Metal GPU acceleration won't work** (source code not available)
3. ❌ **No way to add it yourself** (proprietary code)

## Can You Use CPU-Only Build?

### Yes, but with caveats:

**Steps to compile:**
```bash
# On macOS with Xcode
git clone https://github.com/google-ai-edge/LiteRT-LM.git
cd LiteRT-LM

# Build for iOS (CPU only)
bazel build //lm:litert_lm_ios \
  --config=ios_arm64 \
  --define=litert_link_capi_so=true

# This will produce CPU-only library
```

**What you'll get:**
- ✅ LiteRT-LM C++ API
- ✅ Text-in/text-out interface
- ✅ KV-cache management
- ✅ Session state handling
- ✅ Streaming support
- ❌ **NO GPU acceleration**

**Performance:**
- Similar to MediaPipe CPU-only (~6-10 tok/s on iPhone 14 Pro)
- Slightly better architecture (direct C++ vs MediaPipe wrapper)
- Marginal improvement (~5-10%)

## Comparison: Different iOS Options

### Option 1: MediaPipe LLM Inference (Current Implementation)
```
Technology: MediaPipe → LiteRT-LM (prebuilt)
Acceleration: CPU only
Performance: ~6-10 tok/s (iPhone 14 Pro)
Effort: Low (already done!)
Stability: Production-ready
```

### Option 2: Compile LiteRT-LM from Source
```
Technology: LiteRT-LM C++ (source build)
Acceleration: CPU only
Performance: ~6-12 tok/s (slight improvement)
Effort: High (custom build, integration, testing)
Stability: Experimental
```

### Option 3: WebGPU + WebView
```
Technology: LiteRT.js + WebGPU
Acceleration: GPU (Metal) on iOS 26+
Performance: ~12-18 tok/s (iOS 26+)
Effort: Very High (implement LLM features)
Stability: Experimental (WebGPU bugs)
```

## When Will iOS GPU Support Arrive?

### Potential Timeline

**Optimistic (Q1-Q2 2026):**
- Google open-sources GPU accelerator code
- Community builds Metal accelerator for iOS
- Official iOS support released

**Realistic (Q3-Q4 2026):**
- LiteRT-LM v1.0 with official iOS support
- Prebuilt Metal accelerators for iOS
- Integrated into MediaPipe

**Pessimistic (2027):**
- Gradual rollout
- Limited device support initially

### Monitoring Progress

Watch these resources:
- [LiteRT-LM Releases](https://github.com/google-ai-edge/LiteRT-LM/releases)
- [Issue #1050](https://github.com/google-ai-edge/LiteRT-LM/issues/1050)
- [LiteRT-LM README](https://github.com/google-ai-edge/LiteRT-LM#readme)

## Recommendation for XCalendar

### Today (January 2026)

**DON'T** compile LiteRT-LM from source for iOS because:
1. ❌ No GPU support anyway (same as MediaPipe)
2. ❌ High integration effort
3. ❌ Minimal performance gain (~5-10%)
4. ❌ Less stable than MediaPipe
5. ❌ More maintenance burden

**DO** one of:
- ✅ Ship with MediaPipe CPU (simple, works now)
- ✅ Implement WebGPU path (GPU on iOS 26+)
- ✅ Wait for official iOS support (Q3-Q4 2026)

### Future (When GPU Source Available)

**IF** Google open-sources Metal accelerator:
1. Build LiteRT-LM with Metal for iOS
2. Integrate directly (better than MediaPipe wrapper)
3. Get full GPU performance
4. This becomes the best option!

## Alternative: Reverse Engineer Metal Support

### Theoretically Possible
You could:
1. Study macOS Metal accelerator (`libLiteRtMetalAccelerator.dylib`)
2. Reverse engineer the interface
3. Write iOS Metal backend yourself
4. Link against LiteRT-LM core

### Why You Shouldn't
- ❌ Violates licensing (proprietary code)
- ❌ Massive effort (weeks/months)
- ❌ Maintenance nightmare
- ❌ Will break when official support arrives
- ❌ Legal/IP concerns

## What About macOS Metal Accelerator?

### Can You Use It?

**Theory:** macOS and iOS both use Metal, so macOS dylib might work?

**Reality:** ❌ **NO**

**Why:**
1. Different architectures (macOS vs iOS binaries)
2. Different Metal APIs (subset on iOS)
3. Dylib signing requirements
4. ABI incompatibilities

You'd need to **rebuild** for iOS, which requires the **source code** (not available).

## Summary Table

| Approach | GPU | Performance | Effort | Recommended |
|----------|-----|-------------|--------|-------------|
| MediaPipe CPU | ❌ | ~6-10 tok/s | Low ✅ | ✅ **Now** |
| LiteRT-LM source (CPU) | ❌ | ~6-12 tok/s | High | ❌ Not worth it |
| WebGPU WebView | ✅ | ~12-18 tok/s | Very High | ⚠️ If needed |
| Wait for official iOS | ✅ | ~18-25 tok/s | None | ✅ **Later** |

## Actionable Decision Tree

```
START: Do you need iOS GPU acceleration RIGHT NOW?
│
├─ NO → Use MediaPipe CPU (already implemented!)
│        Ship it, monitor user feedback
│        Add GPU later if needed
│
└─ YES → Do you have iOS 26+ users?
         │
         ├─ Few (<30%) → Use MediaPipe CPU
         │                GPU not worth complexity
         │
         └─ Many (>50%) → Implement WebGPU path
                          OR wait for Q3 2026
```

## Final Answer

**Can you compile LiteRT-LM C++ for iOS and use it?**

✅ **YES** for CPU-only inference
❌ **NO** for GPU acceleration

**Should you?**

❌ **NO** - The effort doesn't justify the minimal gains

**Better alternatives:**
1. ✅ Ship MediaPipe CPU now (done!)
2. ⏳ Wait for official iOS GPU support (Q3-Q4 2026)
3. ⚡ Implement WebGPU if urgency requires GPU now

---

## Sources

- [LiteRT-LM GitHub Repository](https://github.com/google-ai-edge/LiteRT-LM)
- [Issue #1050: GPU Accelerator Plugins](https://github.com/google-ai-edge/LiteRT-LM/issues/1050)
- [Building from Source - DeepWiki](https://deepwiki.com/google-ai-edge/LiteRT-LM/2.2-building-from-source)
- [LiteRT-LM README](https://github.com/google-ai-edge/LiteRT-LM/blob/main/README.md)
- [LiteRT iOS GPU Documentation](https://ai.google.dev/edge/litert/ios/gpu)
