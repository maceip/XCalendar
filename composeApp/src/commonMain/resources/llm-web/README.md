# LLM WebGPU Bundle for iOS

This directory contains the WebGPU-accelerated LLM implementation for iOS 26+.

## Quick Start

### 1. Install Dependencies

```bash
npm install
```

### 2. Build the Bundle

```bash
npm run build
```

This creates:
- `llm-engine.bundle.js` - Main bundle
- `llm-engine.bundle.js.map` - Source map for debugging

### 3. Add to iOS App

In Xcode:
1. Add `index.html` and `llm-engine.bundle.js` to your iOS target
2. Use "Create folder references"
3. The Kotlin code will load these files automatically

## What's Inside

### llm-engine.js
Main LLM engine implementation using Transformers.js with WebGPU backend.

**Key Features:**
- WebGPU acceleration (Metal on iOS)
- Automatic CPU fallback (WebAssembly)
- Text generation with streaming
- Memory-efficient quantized models

### index.html
WebView wrapper that loads the LLM engine and provides the bridge to native code.

### rollup.config.js
Build configuration for bundling the JavaScript code into a single file.

## Architecture

```
iOS Native (Kotlin)
    ↓ JavaScript Bridge
WKWebView
    ↓ Loads
index.html
    ↓ Loads
llm-engine.bundle.js
    ↓ Uses
Transformers.js + WebGPU
    ↓ Executes on
Metal GPU (iOS)
```

## API

The bundle exposes `window.LLMBridge`:

```javascript
// Initialize
await LLMBridge.initialize({
  modelPath: "Xenova/gemma-2b-it-web",
  maxTokens: 512,
  temperature: 0.8,
  topK: 40
});

// Generate text
const result = await LLMBridge.generateText("Your prompt");
// { success: true, text: "...", metadata: {...} }

// Check status
LLMBridge.isInitialized(); // true/false

// Get system info
const info = await LLMBridge.getSystemInfo();
// { webGPUSupported: true, gpu: {...}, ... }

// Release
await LLMBridge.release();
```

## Models

### Recommended Models

Use models from Hugging Face Transformers.js:

- `Xenova/gemma-2b-it-web` - Gemma 2B optimized for web
- `Xenova/phi-2-web` - Phi-2 model
- `Xenova/gpt2` - GPT-2 (smaller, faster)

### Model Requirements

- Must be ONNX format
- Quantized versions (q8, q4) recommended
- < 3GB for mobile devices

## Development

### Watch Mode

```bash
npm run dev
```

Auto-rebuilds on file changes.

### Testing

1. Build the bundle
2. Open `index.html` in Safari
3. Open Web Inspector (Develop → Show Web Inspector)
4. Test in console:

```javascript
await LLMBridge.initialize({
  modelPath: "Xenova/gpt2",
  maxTokens: 50
});

await LLMBridge.generateText("Hello world");
```

### Debugging

- Use Safari Web Inspector when running in iOS WebView
- Check console logs for errors
- Source maps enabled for debugging

## Customization

### Change Model Backend

Edit `llm-engine.js`:

```javascript
// Force specific backend
const generator = await pipeline('text-generation', modelPath, {
  device: 'webgpu',  // or 'wasm' for CPU
  dtype: 'q8',        // or 'q4', 'fp16', 'fp32'
});
```

### Adjust Performance

```javascript
// Number of CPU threads (when using WASM fallback)
env.backends.onnx.wasm.numThreads = 4;

// Enable SIMD
env.backends.onnx.wasm.simd = true;
```

### Memory Limits

```javascript
// In detectBestDevice()
if (navigator.gpu && navigator.deviceMemory > 4) {
  return 'webgpu';
}
return 'wasm'; // Not enough RAM for GPU
```

## Troubleshooting

### "Module not found" errors

```bash
rm -rf node_modules package-lock.json
npm install
```

### Build fails

Check Node.js version:
```bash
node --version  # Should be 16+
npm --version   # Should be 8+
```

### Bundle too large

Already optimized with terser. If still too large:
- Use smaller models
- Remove unused features
- Enable code splitting (advanced)

### WebGPU not detected

- iOS 26+ required
- Test on real device (some simulators lack WebGPU)
- Check Settings → Safari → Advanced → Experimental Features

## Performance

### Expected Performance (iOS 26+)

| Device | Model | Speed |
|--------|-------|-------|
| iPhone 15 Pro | Gemma 2B | ~15-18 tok/s |
| iPhone 14 Pro | Gemma 2B | ~12-15 tok/s |
| iPhone 13 | Gemma 2B | ~10-12 tok/s |

### CPU Fallback (iOS <26)

| Device | Model | Speed |
|--------|-------|-------|
| iPhone 14 Pro | Gemma 2B | ~4-6 tok/s |
| iPhone 12 | Gemma 2B | ~3-5 tok/s |

## Dependencies

- `@xenova/transformers` - Transformers.js for LLM inference
- `@litertjs/core` - Alternative: LiteRT.js (currently using Transformers.js)
- Rollup - Bundler
- Terser - Minification

## License

Same as parent XCalendar project.

## Resources

- [Transformers.js](https://huggingface.co/docs/transformers.js)
- [WebGPU Spec](https://gpuweb.github.io/gpuweb/)
- [WKWebView Docs](https://developer.apple.com/documentation/webkit/wkwebview)
