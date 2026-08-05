/**
 * api/statistics.js — 数据统计相关 API 接口
 *
 * 本模块封装所有与数据统计、经营分析相关的后端接口调用，包括：
 * - 仪表盘概览数据（今日营收、订单数等核心指标）
 * - 营收趋势分析（按天/周/月维度）
 * - 菜品销量排行（热门菜品统计）
 *
 * 仅管理员（ADMIN）角色可访问这些接口，后端会进行权限校验。
 */

// 导入配置好的 Axios 实例
import apiClient from './index'

/**
 * 获取仪表盘概览数据
 *
 * 返回管理后台首页的核心经营指标摘要，包括：
 * - 今日订单总数
 * - 今日营收金额
 * - 待处理订单数
 * - 厨房进行中的订单数
 * - 可能包含的其他汇总指标
 *
 * @returns {Promise} — 返回仪表盘数据对象
 */
export function getDashboard() {
  return apiClient.get('/api/statistics/dashboard')
}

/**
 * 获取营收统计趋势数据
 *
 * 按指定时间维度和日期范围查询营收变化趋势，用于生成报表图表。
 *
 * @param {string} type      — 统计维度类型：
 *                             'day'   = 按天统计
 *                             'week'  = 按周统计
 *                             'month' = 按月统计
 * @param {string} startDate — 统计起始日期（YYYY-MM-DD 格式）
 * @param {string} endDate   — 统计截止日期（YYYY-MM-DD 格式）
 * @returns {Promise}        — 返回营收趋势数据数组
 */
export function getRevenue(type, startDate, endDate) {
  return apiClient.get('/api/statistics/revenue', {
    params: {
      type,       // 统计维度
      startDate,  // 起始日期
      endDate     // 截止日期
    }
  })
}

/**
 * 获取菜品销量排行榜
 *
 * 统计指定时间段内各菜品的销售数量和销售额排名，帮助经营决策。
 * 可用于分析哪些菜品最受欢迎、哪些需要优化或下架。
 *
 * @param {string} startDate — 统计起始日期（YYYY-MM-DD 格式）
 * @param {string} endDate   — 统计截止日期（YYYY-MM-DD 格式）
 * @param {number} limit     — 返回前 N 名的数据，如 10 表示 Top 10
 * @returns {Promise}        — 返回菜品排行数据数组
 */
export function getDishRanking(startDate, endDate, limit) {
  return apiClient.get('/api/statistics/dish/ranking', {
    params: {
      startDate,  // 起始日期
      endDate,    // 截止日期
      limit       // 返回条数上限
    }
  })
}
