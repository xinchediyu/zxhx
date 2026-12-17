import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

// 智学航线前端构建（02 §5.1：单工程双端，student/admin 双前缀路由）
export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      // 模块导入统一用 @/ 指向 src/（主人 2026-12-17 定）
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    port: 5173,
    proxy: {
      // 开发态联调直连主服务；生产由 Nginx 统一反代（02 D13，deploy 阶段落地）
      // SSE 端点（批4）同样走此代理，届时补 proxy_timeout/flush 配置
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
})
