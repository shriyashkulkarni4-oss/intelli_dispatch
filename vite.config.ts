import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// https://vitejs.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    port: 3000,
    open: false,
    proxy: {
      '/api': {
        target: 'https://intelli-dispatch.onrender.com',
        changeOrigin: true,
        secure: true
      },
      '/webhooks': {
        target: 'https://intelli-dispatch.onrender.com',
        changeOrigin: true,
        secure: true
      }
    }
  },
  build: {
    outDir: 'springboot-dispatcher/src/main/resources/static',
    emptyOutDir: true
  }
});
