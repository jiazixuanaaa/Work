import { fileURLToPath, URL } from 'node:url'

import vue from '@vitejs/plugin-vue'
import { defineConfig, loadEnv } from 'vite'

const DEFAULT_API_PROXY_TARGET = 'http://localhost:1234'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const apiProxyTarget = env.VITE_API_PROXY_TARGET?.trim() || DEFAULT_API_PROXY_TARGET

  return {
    plugins: [vue()],
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url))
      }
    },
    server: {
      port: 5173,
      proxy: {
        '/api': {
          target: apiProxyTarget,
          changeOrigin: true
        }
      }
    },
    build: {
      rollupOptions: {
        output: {
          manualChunks(id) {
            const normalizedId = id.replaceAll('\\', '/')

            if (!normalizedId.includes('/node_modules/')) {
              return
            }

            if (
              normalizedId.includes('/node_modules/vue') ||
              normalizedId.includes('/node_modules/@vue') ||
              normalizedId.includes('/node_modules/vue-router') ||
              normalizedId.includes('/node_modules/pinia')
            ) {
              return 'vue-vendor'
            }

            if (
              normalizedId.includes('/node_modules/element-plus') ||
              normalizedId.includes('/node_modules/@element-plus')
            ) {
              return 'element-plus'
            }

            if (normalizedId.includes('/node_modules/echarts')) {
              return 'echarts'
            }

            return 'vendor'
          }
        }
      }
    }
  }
})
