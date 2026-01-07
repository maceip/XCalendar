/**
 * WebGPU-accelerated LLM Engine for iOS
 * Uses Transformers.js for LLM inference with WebGPU backend
 */

import { pipeline, env } from '@xenova/transformers';

// Configure to use WebGPU when available
env.backends.onnx.wasm.numThreads = 1;

class LLMEngine {
  constructor() {
    this.model = null;
    this.generator = null;
    this.isInitialized = false;
    this.config = null;
  }

  /**
   * Initialize the LLM engine
   * @param {Object} config - Configuration object
   * @param {string} config.modelPath - Path to the model
   * @param {number} config.maxTokens - Maximum tokens to generate
   * @param {number} config.temperature - Sampling temperature
   * @param {number} config.topK - Top-k sampling
   */
  async initialize(config) {
    try {
      this.config = config;

      // Use text-generation pipeline with WebGPU
      this.generator = await pipeline(
        'text-generation',
        config.modelPath,
        {
          // Prefer WebGPU, fallback to WASM
          device: this.detectBestDevice(),
          dtype: 'q8', // Use quantized model for mobile
        }
      );

      this.isInitialized = true;
      return { success: true };
    } catch (error) {
      console.error('Failed to initialize LLM:', error);
      return {
        success: false,
        error: error.message
      };
    }
  }

  /**
   * Detect best available device
   * @returns {string} Device identifier
   */
  detectBestDevice() {
    // Check for WebGPU support
    if (navigator.gpu) {
      console.log('WebGPU detected - using GPU acceleration');
      return 'webgpu';
    }

    console.log('WebGPU not available - falling back to WASM CPU');
    return 'wasm';
  }

  /**
   * Generate text from a prompt
   * @param {string} prompt - Input prompt
   * @returns {Promise<Object>} Generated text result
   */
  async generateText(prompt) {
    if (!this.isInitialized) {
      return {
        success: false,
        error: 'Engine not initialized'
      };
    }

    try {
      const startTime = performance.now();

      const result = await this.generator(prompt, {
        max_new_tokens: this.config.maxTokens || 512,
        temperature: this.config.temperature || 0.8,
        top_k: this.config.topK || 40,
        do_sample: true,
      });

      const endTime = performance.now();
      const generationTime = (endTime - startTime) / 1000;

      return {
        success: true,
        text: result[0].generated_text,
        metadata: {
          generationTime,
          device: this.detectBestDevice(),
        }
      };
    } catch (error) {
      console.error('Generation failed:', error);
      return {
        success: false,
        error: error.message
      };
    }
  }

  /**
   * Generate text with streaming
   * @param {string} prompt - Input prompt
   * @param {Function} onChunk - Callback for each generated chunk
   * @returns {Promise<Object>} Final result
   */
  async generateTextStream(prompt, onChunk) {
    if (!this.isInitialized) {
      return {
        success: false,
        error: 'Engine not initialized'
      };
    }

    try {
      // Note: Streaming requires custom implementation
      // Transformers.js doesn't have built-in streaming yet
      // This is a simulated streaming approach

      const result = await this.generator(prompt, {
        max_new_tokens: this.config.maxTokens || 512,
        temperature: this.config.temperature || 0.8,
        top_k: this.config.topK || 40,
        do_sample: true,
        // callback_manager would go here if supported
      });

      const fullText = result[0].generated_text;

      // Simulate streaming by chunking the output
      const words = fullText.split(' ');
      let accumulated = '';

      for (let i = 0; i < words.length; i++) {
        accumulated += (i > 0 ? ' ' : '') + words[i];
        if (onChunk) {
          onChunk(accumulated);
        }
        // Small delay to simulate streaming
        await new Promise(resolve => setTimeout(resolve, 50));
      }

      return {
        success: true,
        text: fullText
      };
    } catch (error) {
      console.error('Streaming generation failed:', error);
      return {
        success: false,
        error: error.message
      };
    }
  }

  /**
   * Check if engine is ready
   * @returns {boolean} Initialization status
   */
  isReady() {
    return this.isInitialized;
  }

  /**
   * Release resources
   */
  async release() {
    this.model = null;
    this.generator = null;
    this.isInitialized = false;
    this.config = null;
  }

  /**
   * Get system information
   * @returns {Object} System info including WebGPU support
   */
  async getSystemInfo() {
    const hasWebGPU = !!navigator.gpu;
    let gpuInfo = null;

    if (hasWebGPU) {
      try {
        const adapter = await navigator.gpu.requestAdapter();
        if (adapter) {
          gpuInfo = {
            vendor: adapter.info?.vendor || 'Unknown',
            architecture: adapter.info?.architecture || 'Unknown',
            device: adapter.info?.device || 'Unknown',
          };
        }
      } catch (error) {
        console.error('Failed to get GPU info:', error);
      }
    }

    return {
      webGPUSupported: hasWebGPU,
      gpu: gpuInfo,
      userAgent: navigator.userAgent,
      memory: performance.memory ? {
        used: Math.round(performance.memory.usedJSHeapSize / 1048576),
        total: Math.round(performance.memory.totalJSHeapSize / 1048576),
      } : null,
    };
  }
}

// Global instance
let engineInstance = null;

/**
 * Bridge API for native code
 */
window.LLMBridge = {
  async initialize(config) {
    if (!engineInstance) {
      engineInstance = new LLMEngine();
    }
    return await engineInstance.initialize(config);
  },

  async generateText(prompt) {
    if (!engineInstance) {
      return { success: false, error: 'Not initialized' };
    }
    return await engineInstance.generateText(prompt);
  },

  async generateTextStream(prompt, callbackName) {
    if (!engineInstance) {
      return { success: false, error: 'Not initialized' };
    }

    return await engineInstance.generateTextStream(prompt, (chunk) => {
      // Call back to native code
      if (window[callbackName]) {
        window[callbackName](chunk);
      }
    });
  },

  isInitialized() {
    return engineInstance ? engineInstance.isReady() : false;
  },

  async release() {
    if (engineInstance) {
      await engineInstance.release();
      engineInstance = null;
    }
  },

  async getSystemInfo() {
    if (!engineInstance) {
      engineInstance = new LLMEngine();
    }
    return await engineInstance.getSystemInfo();
  }
};

// Signal that the script is loaded
window.dispatchEvent(new Event('llm-bridge-ready'));

console.log('LLM Bridge initialized');
