/**
 * api/cart.js — 购物车相关 API 接口
 *
 * 本模块封装所有与购物车相关的后端接口调用，包括：
 * - 加入购物车
 * - 查看购物车列表
 * - 修改购物车中的菜品数量/备注
 * - 删除购物车中的单项
 * - 一键清空购物车
 *
 * 购物车与当前登录用户绑定，后端通过 JWT Token 识别用户。
 */

// 导入配置好的 Axios 实例
import apiClient from './index'

/**
 * 将菜品加入购物车
 *
 * 如果该菜品已在购物车中存在，后端通常会累加数量而不是创建新条目。
 *
 * @param {number|string} dishId  — 菜品 ID
 * @param {number}        quantity — 加入数量（默认 1）
 * @param {string}        remark   — 备注（如 "少放辣"、"不要香菜" 等，可选）
 * @returns {Promise}              — 返回添加结果
 */
export function addToCart(dishId, quantity, remark) {
  return apiClient.post('/api/cart/add', {
    dishId,    // 菜品唯一标识
    quantity,  // 数量
    remark     // 用户备注
  })
}

/**
 * 获取当前用户的购物车列表
 *
 * 返回购物车中的所有菜品项，包括菜品名称、单价、数量、小计等。
 *
 * @returns {Promise} — 返回购物车列表数组
 */
export function getCartList() {
  return apiClient.get('/api/cart/list')
}

/**
 * 更新购物车中的某个菜品项
 *
 * 可以修改数量、添加/修改备注。通常用于顾客在购物车页面调整订单内容。
 *
 * @param {number|string} dishId  — 要修改的菜品 ID
 * @param {number}        quantity — 新的数量
 * @param {string}        remark   — 新的备注内容
 * @returns {Promise}              — 返回更新结果
 */
export function updateCartItem(dishId, quantity, remark) {
  return apiClient.put('/api/cart', {
    dishId,
    quantity,
    remark
  })
}

/**
 * 从购物车中移除某个菜品
 *
 * @param {number|string} dishId — 要移除的菜品 ID
 * @returns {Promise}            — 返回移除结果
 */
export function removeCartItem(dishId) {
  return apiClient.delete(`/api/cart/${dishId}`)
}

/**
 * 一键清空当前用户的购物车
 *
 * 删除购物车中的所有条目，通常在用户提交订单后自动调用。
 *
 * @returns {Promise} — 返回清空结果
 */
export function clearCart() {
  return apiClient.delete('/api/cart/clear')
}
