/**
 * api/dish.js — 菜品和分类相关 API 接口
 *
 * 本模块封装所有与菜品（Dish）和菜品分类（Category）相关的后端接口调用，包括：
 * - 菜品的增删改查（CRUD）
 * - 菜品状态管理（上架/下架）
 * - 菜品分类的增删改查
 */

// 导入配置好的 Axios 实例
import apiClient from './index'

// ==================== 菜品相关接口 ====================

/**
 * 获取菜品列表
 *
 * 支持多条件筛选和分页，参数通过 URL 查询字符串传递。
 *
 * @param {Object} params — 查询参数对象，可包含：
 *                          - page: 页码（从 1 开始）
 *                          - pageSize: 每页条数
 *                          - categoryId: 按分类筛选
 *                          - name: 按名称模糊搜索
 *                          - status: 按状态筛选（1=上架, 0=下架）
 * @returns {Promise}     — 返回分页后的菜品列表数据
 */
export function getDishList(params) {
  return apiClient.get('/api/dish/list', { params })
}

/**
 * 获取单个菜品详情
 *
 * @param {number|string} id — 菜品唯一标识
 * @returns {Promise}        — 返回菜品的完整信息
 */
export function getDishDetail(id) {
  return apiClient.get(`/api/dish/${id}`)
}

/**
 * 新增菜品
 *
 * @param {Object} data — 菜品数据对象，通常包含：
 *                        - name: 菜品名称
 *                        - categoryId: 所属分类 ID
 *                        - price: 价格
 *                        - image: 图片 URL
 *                        - description: 描述
 *                        - status: 状态（1=上架, 0=下架）
 * @returns {Promise}   — 返回创建结果
 */
export function addDish(data) {
  return apiClient.post('/api/dish', data)
}

/**
 * 更新菜品信息
 *
 * @param {Object} data — 菜品更新数据对象（只需包含要变更的字段以及 id）
 * @returns {Promise}   — 返回更新结果
 */
export function updateDish(data) {
  return apiClient.put('/api/dish', data)
}

/**
 * 删除菜品
 *
 * @param {number|string} id — 要删除的菜品 ID
 * @returns {Promise}        — 返回删除结果
 */
export function deleteDish(id) {
  return apiClient.delete(`/api/dish/${id}`)
}

/**
 * 更新菜品状态（上架/下架）
 *
 * 通过单独的状态更新接口实现菜品上架或下架操作。
 *
 * @param {number|string} id     — 菜品 ID
 * @param {number}        status — 目标状态值（1=上架, 0=下架）
 * @returns {Promise}            — 返回更新结果
 */
export function updateDishStatus(id, status) {
  return apiClient.put(`/api/dish/status/${id}`, { status })
}

// ==================== 菜品分类相关接口 ====================

/**
 * 获取菜品分类列表
 *
 * 返回所有分类，通常用于菜品列表的筛选导航。
 *
 * @returns {Promise} — 返回分类列表数组
 */
export function getCategoryList() {
  return apiClient.get('/api/dish/category/list')
}

/**
 * 新增菜品分类
 *
 * @param {Object} data — 分类数据对象，通常包含：
 *                        - name: 分类名称（如 "热菜"、"凉菜"、"汤品"）
 *                        - sort: 排序序号
 * @returns {Promise}   — 返回创建结果
 */
export function addCategory(data) {
  return apiClient.post('/api/dish/category', data)
}

/**
 * 更新菜品分类信息
 *
 * @param {Object} data — 分类更新数据对象（包含 id 和需要修改的字段）
 * @returns {Promise}   — 返回更新结果
 */
export function updateCategory(data) {
  return apiClient.put('/api/dish/category', data)
}

/**
 * 删除菜品分类
 *
 * 注意：通常只有分类下没有菜品时才能删除，后端会进行校验。
 *
 * @param {number|string} id — 要删除的分类 ID
 * @returns {Promise}        — 返回删除结果
 */
export function deleteCategory(id) {
  return apiClient.delete(`/api/dish/category/${id}`)
}
