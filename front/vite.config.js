import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'

// Все запросы на /api проксируются на бэкенд, поэтому CORS настраивать не нужно.
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  return {
    plugins: [vue()],
    server: {
      port: 5173,
      proxy: {
        '/api': {
          target: env.VITE_API_TARGET || 'http://localhost:8080',
          changeOrigin: true,
        },
      },
    },
  }
})
