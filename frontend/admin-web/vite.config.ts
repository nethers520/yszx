import { fileURLToPath, URL } from 'node:url'
import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'

// 管理后台部署在 Nginx 的 /admin 子路径；开发环境通过 proxy 访问后端（默认 http://localhost:8080）
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd())
  const proxyTarget = env.VITE_PROXY_TARGET || 'http://localhost:8080'
  // 图片资源与生产 Nginx 保持一致：/uploads/** -> MinIO 存储桶
  const uploadProxyTarget = env.VITE_UPLOAD_PROXY_TARGET || 'http://127.0.0.1:9000'
  const minioBucket = env.VITE_MINIO_BUCKET || 'yszx-uploads'

  return {
    base: env.VITE_BASE_PATH || '/admin/',
    plugins: [vue()],
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url)),
      },
    },
    server: {
      port: 5174,
      proxy: {
        '/api': { target: proxyTarget, changeOrigin: true },
        '/uploads': {
          target: uploadProxyTarget,
          changeOrigin: true,
          rewrite: (path) => path.replace(/^\/uploads\//, `/${minioBucket}/`),
        },
      },
    },
    build: {
      outDir: 'dist',
      sourcemap: false,
      rollupOptions: {
        output: {
          manualChunks: {
            vue: ['vue', 'vue-router', 'pinia'],
            'element-plus': ['element-plus', '@element-plus/icons-vue'],
          },
        },
      },
    },
  }
})
