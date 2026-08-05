/**
 * api/user.js — 用户相关 API 接口
 *
 * 本模块封装所有与用户认证和信息相关的后端接口调用，包括：
 * - 登录（JWT 认证）
 * - 注册
 * - 获取个人信息
 * - 更新个人信息
 */

// 导入配置好的 Axios 实例
import apiClient from './index'

/**
 * 用户登录
 *
 * 使用手机号和密码进行 JWT 认证登录。
 * 后端验证成功后返回 JWT Token，前端需将 Token 存入 localStorage。
 *
 * @param {string} phone    — 用户手机号
 * @param {string} password — 用户密码
 * @returns {Promise}       — 返回包含 token 和用户信息的响应
 */
export function login(phone, password) {
  return apiClient.post('/api/user/login', {
    phone,    // 手机号（ES6 属性简写，等价于 phone: phone）
    password  // 密码
  })
}

/**
 * 用户注册
 *
 * 提交用户注册信息，创建新账号。
 *
 * @param {Object} data — 注册信息对象，通常包含：
 *                        - name: 用户名/昵称
 *                        - phone: 手机号
 *                        - password: 密码
 *                        - 其他可选字段
 * @returns {Promise}   — 返回注册结果
 */
export function register(data) {
  return apiClient.post('/api/user/register', data)
}

/**
 * 获取当前登录用户的详细信息
 *
 * 后端根据请求头中的 JWT Token 识别用户身份，返回用户资料。
 *
 * @returns {Promise} — 返回用户信息对象（name, phone, role 等）
 */
export function getUserInfo() {
  return apiClient.get('/api/user/info')
}

/**
 * 更新当前登录用户的个人信息
 *
 * 允许用户修改自己的昵称、密码等资料。
 *
 * @param {Object} data — 需要更新的字段对象（只传需要改的字段）
 * @returns {Promise}   — 返回更新结果
 */
export function updateUserInfo(data) {
  return apiClient.put('/api/user/info', data)
}
