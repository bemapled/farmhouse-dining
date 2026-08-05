/**
 * api/index.js — 农家乐订餐管理系统 Axios 实例配置
 *
 * 本文件负责：
 * 1. 创建并配置一个全局可复用的 Axios 实例
 * 2. 配置请求拦截器：自动在请求头中添加 JWT Token
 * 3. 配置响应拦截器：统一处理 401 未授权等错误
 * 4. 导出配置好的 Axios 实例，供其他 API 模块使用
 */

// 导入 axios 库
import axios from 'axios'

/**
 * apiClient — 全局 Axios 实例
 *
 * baseURL 设为空字符串，因为 Vite 开发服务器配置了代理（proxy），
 * 前端发往 /api/* 的请求会被 Vite 自动转发到后端服务器。
 * 生产环境下通常由 Nginx 反向代理处理，同样不需要写完整域名。
 */
const apiClient = axios.create({
  baseURL: '',   // 使用相对路径，由 Vite 代理转发
  timeout: 15000 // 请求超时时间：15 秒
})

/**
 * ==================== 请求拦截器 ====================
 *
 * 每次发送请求前自动执行：
 * 从 localStorage 中读取 JWT Token，添加到请求头的 Authorization 字段中。
 * 后端通过该 Token 识别用户身份，实现无状态认证。
 */
apiClient.interceptors.request.use(
  (config) => {
    // 从 localStorage 获取登录时保存的 JWT Token
    const token = localStorage.getItem('token')

    // 如果 Token 存在，设置 Authorization 请求头
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }

    // 返回修改后的配置，继续发送请求
    return config
  },
  (error) => {
    // 请求配置出错，将错误传递给调用方处理
    return Promise.reject(error)
  }
)

/**
 * ==================== 响应拦截器 ====================
 *
 * 每次收到响应后自动执行：
 * 1. 如果状态码为 401（未授权），说明 Token 已过期或无效
 *    → 清除本地认证数据，跳转到登录页面
 * 2. 其他错误直接传递给调用方处理
 */
apiClient.interceptors.response.use(
  (response) => {
    // 响应成功（状态码 2xx），直接返回响应数据
    // 调用方从 response.data 中获取后端返回的业务数据
    return response
  },
  (error) => {
    // 响应失败，检查 HTTP 状态码
    if (error.response) {
      const { status } = error.response

      // 401 未授权：Token 过期或无效
      if (status === 401) {
        // 清除本地存储的 Token 和用户信息
        localStorage.removeItem('token')
        localStorage.removeItem('userInfo')

        // 跳转到登录页面
        // 使用 window.location 而非 router.push，确保在拦截器中也能正常工作
        // （此时可能不在 Vue 组件上下文中，无法使用 useRouter）
        window.location.href = '/login'
      }
    }

    // 将错误继续传递给调用方，让各 API 函数自行处理
    return Promise.reject(error)
  }
)

// 导出配置好的 Axios 实例
export default apiClient
