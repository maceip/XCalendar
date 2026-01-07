import resolve from '@rollup/plugin-node-resolve';
import commonjs from '@rollup/plugin-commonjs';
import terser from '@rollup/plugin-terser';

export default {
  input: 'llm-engine.js',
  output: {
    file: 'llm-engine.bundle.js',
    format: 'iife',
    name: 'LLMEngine',
    sourcemap: true,
  },
  plugins: [
    resolve({
      browser: true,
      preferBuiltins: false,
    }),
    commonjs(),
    terser({
      compress: {
        drop_console: false, // Keep console for debugging
      },
    }),
  ],
};
