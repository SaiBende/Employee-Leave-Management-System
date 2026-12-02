import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'
import path from 'path'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  resolve: {
    alias: {
      '@': path.resolve(__dirname, './src'),
    },
  },
  // sockjs-client expects Node's `global` in some bundles; map it for browser builds.
  define: {
    global: 'globalThis',
  },
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8080',
      // ws:true is needed so Vite proxies WebSocket upgrade requests for /ws and SockJS transports.
      '/ws': {
        target: 'http://localhost:8080',
        ws: true,
      },
    },
  },
})
