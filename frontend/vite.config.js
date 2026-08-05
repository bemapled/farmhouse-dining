/*
 * ============================================================
 * vite.config.js — Vite 构建配置
 * ============================================================
 * 功能说明：
 *   1. 配置 Vue 插件
 *   2. 配置开发服务器：端口 5173，API 代理到后端 8080
 *   3. 配置路径别名：@ → src/
 * ============================================================
 */

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

export default defineConfig({
  plugins: [vue()],
  // 资源路径使用相对路径，方便部署到 GitHub Pages / Nginx 子路径
  base: './',
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    port: 5173,
    // 代理配置：将 /api 开头的请求转发到后端 SpringBoot (8080)
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      '/upload': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  }
})
