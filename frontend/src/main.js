/**
 * main.js — 农家乐订餐管理系统 前端入口文件
 *
 * 本文件负责：
 * 1. 创建 Vue 3 应用实例
 * 2. 注册 Vue Router 路由插件
 * 3. 引入全局样式文件
 * 4. 将应用挂载到 DOM 中的 #app 节点
 */

// 从 vue 包中导入 createApp 工厂函数，用于创建 Vue 3 应用实例
import { createApp } from 'vue'

// 导入根组件 App.vue，作为整个应用的顶层组件
import App from './App.vue'

// 导入路由配置实例，由 router/index.js 导出
import router from './router'

// 导入全局样式表，包含 CSS 变量、重置样式、工具类等
import './style.css'

// 创建 Vue 3 应用实例，传入根组件 App
const app = createApp(App)

// 注册路由插件，使所有组件可以通过 this.$router 和 this.$route 访问路由功能
app.use(router)

// 将 Vue 应用挂载到 index.html 中 id 为 "app" 的 DOM 元素上
app.mount('#app')
