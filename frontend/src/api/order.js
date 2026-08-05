/**
 * api/order.js — 订单与厨房队列相关 API 接口
 *
 * 本模块封装所有与订单（Order）和厨房队列（Kitchen Queue）相关的后端接口调用，包括：
 * - 提交订单
 * - 查询订单列表和详情
 * - 订单状态流转：取消、确认、开始烹饪、完成
 * - 厨房实时队列
 *
 * 订单状态流转示意：
 *   待确认 → 已确认 → 烹饪中 → 已完成
 *             ↘ 已取消
 */

// 导入配置好的 Axios 实例
import apiClient from './index'

// ==================== 订单相关接口 ====================

/**
 * 提交订单
 *
 * 顾客从购物车页面提交订单。后端会：
 * 1. 验证购物车内容
 * 2. 创建订单记录
 * 3. 清空购物车
 * 4. 返回订单详情
 *
 * @param {Object} data — 订单数据对象，通常包含：
 *                        - items: 订单菜品列表 [{dishId, quantity, remark}]
 *                        - remark: 订单总备注（如 "打包带走"）
 *                        - tableNumber: 桌号（可选）
 * @returns {Promise}   — 返回新创建的订单信息
 */
export function submitOrder(data) {
  return apiClient.post('/api/order', data)
}

/**
 * 获取订单列表
 *
 * 不同角色看到的内容不同：
 * - 顾客：只看自己的订单
 * - 员工/管理员：看到所有订单
 *
 * @param {Object} params — 查询参数对象，可包含：
 *                          - page: 页码
 *                          - pageSize: 每页条数
 *                          - status: 按状态筛选
 *                          - startDate: 起始日期
 *                          - endDate: 截止日期
 * @returns {Promise}     — 返回分页后的订单列表
 */
export function getOrderList(params) {
  return apiClient.get('/api/order/list', { params })
}

/**
 * 获取单个订单的详细信息
 *
 * 包含订单基本信息、菜品明细、金额汇总等完整数据。
 *
 * @param {number|string} id — 订单 ID
 * @returns {Promise}        — 返回订单完整详情
 */
export function getOrderDetail(id) {
  return apiClient.get(`/api/order/${id}`)
}

/**
 * 取消订单
 *
 * 仅允许在订单状态为"待确认"时取消。
 * 顾客可以取消自己的订单，员工和管理员可以取消任何待确认订单。
 *
 * @param {number|string} id     — 订单 ID
 * @param {string}        reason — 取消原因（如 "等太久了"、"点错了"）
 * @returns {Promise}            — 返回取消结果
 */
export function cancelOrder(id, reason) {
  return apiClient.put(`/api/order/cancel/${id}`, { reason })
}

/**
 * 确认订单
 *
 * 员工或管理员将"待确认"状态的订单确认为"已确认"。
 * 确认后方可进入烹饪环节。
 *
 * @param {number|string} id — 订单 ID
 * @returns {Promise}        — 返回确认结果
 */
export function confirmOrder(id) {
  return apiClient.put(`/api/order/confirm/${id}`)
}

/**
 * 开始烹饪订单
 *
 * 厨师（员工或管理员角色）将"已确认"的订单改为"烹饪中"状态。
 * 此后订单会出现在厨房队列中。
 *
 * @param {number|string} id — 订单 ID
 * @returns {Promise}        — 返回开始烹饪结果
 */
export function startCooking(id) {
  return apiClient.put(`/api/order/cooking/${id}`)
}

/**
 * 完成订单
 *
 * 将"烹饪中"的订单标记为"已完成"。
 * 完成后订单从厨房队列中移除。
 *
 * @param {number|string} id — 订单 ID
 * @returns {Promise}        — 返回完成结果
 */
export function completeOrder(id) {
  return apiClient.put(`/api/order/complete/${id}`)
}

// ==================== 厨房队列相关接口 ====================

/**
 * 获取厨房实时队列
 *
 * 返回所有当前"烹饪中"状态的订单，按提交时间排序。
 * 供厨房工作人员查看待处理的订单流水。
 * 前端可定时轮询此接口以实时更新厨房看板。
 *
 * @returns {Promise} — 返回厨房队列中的订单列表
 */
export function getKitchenQueue() {
  return apiClient.get('/api/kitchen/queue')
}
