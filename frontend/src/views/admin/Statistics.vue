<!--
  Statistics.vue — 农家乐订餐管理系统 数据统计页面（管理员）

  本组件提供：
  1. 顶部 4 张概览卡片（今日营收、今日订单数、今日客流量、客单价），带增长率指示器
  2. 第二行 2 张待处理卡片（待确认订单数、制作中订单数）
  3. 营收趋势图：日期范围 + 类型选择（日/周/月）+ CSS 柱状图
  4. 菜品排行：Top 10 菜品横向 CSS 条形图（排名、名称、销量、营收）
  5. 各模块独立加载状态
  6. 响应式布局：桌面 4 列 → 平板 2 列 → 手机 1 列
-->
<template>
  <!-- ========== 页面容器 ========== -->
  <div class="container">
    <!-- ========== 页面标题栏 ========== -->
    <div class="page-header">
      <h2>数据统计</h2>
      <span class="today-label">今天：{{ todayStr }}</span>
    </div>

    <!-- ========== 第一行：4 张概览卡片 ========== -->
    <div class="stats-grid">
      <!-- 今日营收 -->
      <div class="card stat-card">
        <div v-if="overviewLoading" class="card-loading">加载中...</div>
        <template v-else>
          <div class="stat-label">今日营收</div>
          <div class="stat-value primary">&yen;{{ overview.todayRevenue || 0 }}</div>
          <div class="stat-growth" :class="overview.revenueGrowth >= 0 ? 'up' : 'down'">
            <span v-if="overview.revenueGrowth !== undefined">
              {{ overview.revenueGrowth >= 0 ? '&#8593;' : '&#8595;' }}
              {{ Math.abs(overview.revenueGrowth) }}%
            </span>
            <span v-else class="no-growth">--</span>
            <span class="growth-label">较昨日</span>
          </div>
        </template>
      </div>

      <!-- 今日订单数 -->
      <div class="card stat-card">
        <div v-if="overviewLoading" class="card-loading">加载中...</div>
        <template v-else>
          <div class="stat-label">今日订单数</div>
          <div class="stat-value">{{ overview.todayOrderCount || 0 }}</div>
          <div class="stat-growth" :class="overview.orderGrowth >= 0 ? 'up' : 'down'">
            <span v-if="overview.orderGrowth !== undefined">
              {{ overview.orderGrowth >= 0 ? '&#8593;' : '&#8595;' }}
              {{ Math.abs(overview.orderGrowth) }}%
            </span>
            <span v-else class="no-growth">--</span>
            <span class="growth-label">较昨日</span>
          </div>
        </template>
      </div>

      <!-- 今日客流量 -->
      <div class="card stat-card">
        <div v-if="overviewLoading" class="card-loading">加载中...</div>
        <template v-else>
          <div class="stat-label">今日客流量</div>
          <div class="stat-value">{{ overview.todayGuestCount || 0 }}</div>
          <div class="stat-growth" :class="overview.guestGrowth >= 0 ? 'up' : 'down'">
            <span v-if="overview.guestGrowth !== undefined">
              {{ overview.guestGrowth >= 0 ? '&#8593;' : '&#8595;' }}
              {{ Math.abs(overview.guestGrowth) }}%
            </span>
            <span v-else class="no-growth">--</span>
            <span class="growth-label">较昨日</span>
          </div>
        </template>
      </div>

      <!-- 客单价 -->
      <div class="card stat-card">
        <div v-if="overviewLoading" class="card-loading">加载中...</div>
        <template v-else>
          <div class="stat-label">客单价</div>
          <div class="stat-value primary">&yen;{{ overview.avgOrderAmount || 0 }}</div>
          <div class="stat-growth" :class="overview.avgGrowth >= 0 ? 'up' : 'down'">
            <span v-if="overview.avgGrowth !== undefined">
              {{ overview.avgGrowth >= 0 ? '&#8593;' : '&#8595;' }}
              {{ Math.abs(overview.avgGrowth) }}%
            </span>
            <span v-else class="no-growth">--</span>
            <span class="growth-label">较昨日</span>
          </div>
        </template>
      </div>
    </div>

    <!-- ========== 第二行：2 张待处理订单卡片 ========== -->
    <div class="stats-grid stats-grid-2">
      <!-- 待确认订单 -->
      <div class="card stat-card pending-card">
        <div v-if="pendingLoading" class="card-loading">加载中...</div>
        <template v-else>
          <div class="stat-label">待确认订单</div>
          <div class="stat-value warning">{{ pendingOrders }}</div>
          <div class="stat-desc">需要尽快确认的订单</div>
        </template>
      </div>

      <!-- 制作中订单 -->
      <div class="card stat-card cooking-card">
        <div v-if="pendingLoading" class="card-loading">加载中...</div>
        <template v-else>
          <div class="stat-label">制作中订单</div>
          <div class="stat-value warning">{{ cookingOrders }}</div>
          <div class="stat-desc">当前厨房正在制作的订单</div>
        </template>
      </div>
    </div>

    <!-- ========== 营收趋势图区域 ========== -->
    <div class="card chart-card">
      <div class="chart-header">
        <h3>营收趋势</h3>
        <div class="chart-controls">
          <!-- 日期范围选择 -->
          <input
            v-model="chartStartDate"
            type="date"
            class="chart-date-input"
            @change="fetchRevenueData"
          />
          <span class="date-sep">至</span>
          <input
            v-model="chartEndDate"
            type="date"
            class="chart-date-input"
            @change="fetchRevenueData"
          />
          <!-- 类型选择 -->
          <select v-model="chartType" class="chart-select" @change="fetchRevenueData">
            <option value="day">日</option>
            <option value="week">周</option>
            <option value="month">月</option>
          </select>
        </div>
      </div>

      <!-- 图表内容 -->
      <div class="chart-body">
        <div v-if="chartLoading" class="chart-loading">加载中...</div>
        <div v-else-if="revenueChartData.length === 0" class="chart-empty">
          暂无营收数据
        </div>
        <!-- CSS 柱状图 -->
        <div v-else class="bar-chart">
          <div
            v-for="(item, index) in revenueChartData"
            :key="index"
            class="bar-column"
          >
            <!-- 金额标签 -->
            <div class="bar-amount">&yen;{{ item.amount }}</div>
            <!-- 柱子 -->
            <div
              class="bar-fill"
              :style="{ height: getBarHeight(item.amount) + 'px' }"
              :title="item.label + '：¥' + item.amount"
            ></div>
            <!-- 底部标签 -->
            <div class="bar-label">{{ item.label }}</div>
          </div>
        </div>
      </div>
    </div>

    <!-- ========== 菜品排行区域 ========== -->
    <div class="card chart-card">
      <div class="chart-header">
        <h3>菜品销量排行 Top 10</h3>
      </div>

      <div class="chart-body">
        <div v-if="rankingLoading" class="chart-loading">加载中...</div>
        <div v-else-if="dishRanking.length === 0" class="chart-empty">
          暂无销售数据
        </div>
        <!-- 横向 CSS 条形图 -->
        <div v-else class="h-bar-chart">
          <div
            v-for="(item, index) in dishRanking"
            :key="index"
            class="h-bar-row"
          >
            <!-- 排名 + 菜品名 -->
            <div class="h-bar-label">
              <span class="rank-num" :class="{ 'rank-top': index < 3 }">{{ index + 1 }}</span>
              <span class="dish-name">{{ item.dishName }}</span>
            </div>
            <!-- 条形图主体 -->
            <div class="h-bar-track">
              <div
                class="h-bar-fill"
                :style="{ width: getRankBarWidth(item.salesCount) + '%' }"
              ></div>
            </div>
            <!-- 销量 + 营收 -->
            <div class="h-bar-stats">
              <span class="sales-count">{{ item.salesCount }}单</span>
              <span class="sales-revenue">&yen;{{ item.revenue || 0 }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
// 导入 Axios 实例
import api from '@/api/index.js'

export default {
  name: 'AdminStatistics',

  // ==================== 组件数据 ====================
  data() {
    // 计算今天和一个月前的日期（用于图表默认范围）
    const now = new Date()
    const today = this.formatDateStr(now)
    const oneMonthAgo = new Date(now)
    oneMonthAgo.setMonth(oneMonthAgo.getMonth() - 1)

    return {
      /** 今天日期字符串 */
      todayStr: today,

      // ---- 概览数据 ----
      /** 概览数据是否加载中 */
      overviewLoading: false,

      /** 概览数据 */
      overview: {
        todayRevenue: 0,
        todayOrderCount: 0,
        todayGuestCount: 0,
        avgOrderAmount: 0,
        revenueGrowth: undefined,
        orderGrowth: undefined,
        guestGrowth: undefined,
        avgGrowth: undefined
      },

      // ---- 待处理订单 ----
      /** 待处理卡片是否加载中 */
      pendingLoading: false,

      /** 待确认订单数 */
      pendingOrders: 0,

      /** 制作中订单数 */
      cookingOrders: 0,

      // ---- 营收趋势图 ----
      /** 图表是否加载中 */
      chartLoading: false,

      /** 图表日期范围起始 */
      chartStartDate: this.formatDateStr(oneMonthAgo),

      /** 图表日期范围截止 */
      chartEndDate: today,

      /** 图表类型：day / week / month */
      chartType: 'day',

      /** 营收图表数据 [{ label, amount }] */
      revenueChartData: [],

      // ---- 菜品排行 ----
      /** 排行是否加载中 */
      rankingLoading: false,

      /** 菜品排行数据 [{ dishName, salesCount, revenue }] */
      dishRanking: []
    }
  },

  // ==================== 生命周期 ====================
  mounted() {
    // 页面挂载后并行加载所有模块数据
    // （看板接口已包含待处理订单数，无需单独请求）
    this.fetchOverview()
    this.fetchRevenueData()
    this.fetchDishRanking()
  },

  // ==================== 方法 ====================
  methods: {
    /**
     * 格式化 Date 对象为 "YYYY-MM-DD" 字符串
     * @param {Date} date — Date 对象
     * @returns {string}
     */
    formatDateStr(date) {
      const y = date.getFullYear()
      const m = String(date.getMonth() + 1).padStart(2, '0')
      const d = String(date.getDate()).padStart(2, '0')
      return `${y}-${m}-${d}`
    },

    // ==================== 概览数据 ====================

    /**
     * 获取经营看板数据（今日营收、订单数、客流量、客单价及待处理订单数）
     * 后端接口：GET /api/statistics/dashboard
     */
    async fetchOverview() {
      this.overviewLoading = true
      this.pendingLoading = true
      try {
        const res = await api.get('/api/statistics/dashboard')
        const data = res.data

        if (data.code === 200 || data.code === 0) {
          const payload = data.data || {}
          // 增长率后端返回的是字符串（如 "12.5%"），转为数值供模板比较和取绝对值
          const parseGrowth = (v) => {
            if (v === undefined || v === null || v === '') return undefined
            const n = parseFloat(String(v).replace('%', ''))
            return isNaN(n) ? undefined : n
          }
          const revenue = payload.todayRevenue || 0
          const orderCount = payload.todayOrderCount || 0
          this.overview = {
            todayRevenue: revenue,
            todayOrderCount: orderCount,
            todayGuestCount: payload.todayGuestCount || 0,
            // 后端未直接返回客单价时按 营收/订单数 计算
            avgOrderAmount: payload.avgOrderAmount !== undefined
              ? payload.avgOrderAmount
              : (orderCount > 0 ? (revenue / orderCount).toFixed(2) : 0),
            revenueGrowth: parseGrowth(payload.revenueGrowthRate !== undefined ? payload.revenueGrowthRate : payload.revenueGrowth),
            orderGrowth: parseGrowth(payload.orderGrowthRate !== undefined ? payload.orderGrowthRate : payload.orderGrowth),
            guestGrowth: parseGrowth(payload.guestGrowth),
            avgGrowth: undefined
          }
          // 看板接口同时返回待确认/制作中订单数，无需单独请求
          this.pendingOrders = payload.pendingOrders || 0
          this.cookingOrders = payload.cookingOrders || 0
        }
      } catch (err) {
        console.error('获取概览数据失败:', err)
      } finally {
        this.overviewLoading = false
        this.pendingLoading = false
      }
    },

    // ==================== 营收趋势图 ====================

    /**
     * 获取营收趋势数据并渲染 CSS 柱状图
     * 后端接口：GET /api/statistics/revenue?type=DAY|WEEK|MONTH&startDate&endDate
     * 返回 { type, totalRevenue, totalOrders, details: [{ date, revenue, orderCount }] }
     */
    async fetchRevenueData() {
      this.chartLoading = true
      try {
        const params = {
          startDate: this.chartStartDate,
          endDate: this.chartEndDate,
          type: (this.chartType || 'day').toUpperCase()
        }
        const res = await api.get('/api/statistics/revenue', { params })
        const data = res.data

        if (data.code === 200 || data.code === 0) {
          const payload = data.data || {}
          const details = Array.isArray(payload) ? payload : (payload.details || [])
          // 适配图表格式：[{ label, amount }]（后端返回 { date, amount }）
          this.revenueChartData = details.map(d => ({
            label: String(d.date || '').substring(5),
            amount: d.amount !== undefined ? d.amount : (d.revenue || 0)
          }))
        } else {
          this.revenueChartData = []
        }
      } catch (err) {
        console.error('获取营收趋势失败:', err)
        this.revenueChartData = []
      } finally {
        this.chartLoading = false
      }
    },

    /**
     * 计算柱状图中柱子的高度（像素）
     * 基于数据中的最大值进行比例换算
     * @param {number} amount — 金额
     * @returns {number} — 高度（px），最小 4px
     */
    getBarHeight(amount) {
      if (!this.revenueChartData.length) return 0
      const maxAmount = Math.max(...this.revenueChartData.map(d => d.amount || 0))
      if (maxAmount === 0) return 0
      const maxHeight = 200
      return Math.max(4, (amount / maxAmount) * maxHeight)
    },

    // ==================== 菜品排行 ====================

    /**
     * 获取菜品销量排行 Top 10
     * 后端接口：GET /api/statistics/dish/ranking?startDate&endDate&limit=10
     * 返回 [{ rank, dishId, name, salesCount, revenue }]
     */
    async fetchDishRanking() {
      this.rankingLoading = true
      try {
        const res = await api.get('/api/statistics/dish/ranking', {
          params: {
            startDate: this.chartStartDate,
            endDate: this.chartEndDate,
            limit: 10
          }
        })
        const data = res.data

        if (data.code === 200 || data.code === 0) {
          const payload = data.data || []
          const list = Array.isArray(payload) ? payload : []
          // 适配模板字段：dishName / salesCount / revenue
          this.dishRanking = list.map(item => ({
            dishName: item.name || item.dishName,
            salesCount: item.salesCount || 0,
            revenue: item.revenue || 0
          }))
        } else {
          this.dishRanking = []
        }
      } catch (err) {
        console.error('获取菜品排行失败:', err)
        this.dishRanking = []
      } finally {
        this.rankingLoading = false
      }
    },

    /**
     * 计算横向条形图的宽度百分比
     * 基于排名第一的销量进行比例换算
     * @param {number} count — 当前菜品的销量
     * @returns {number} — 宽度百分比
     */
    getRankBarWidth(count) {
      if (!this.dishRanking.length) return 0
      const maxCount = this.dishRanking[0].salesCount || 1
      if (maxCount === 0) return 0
      return Math.max(2, (count / maxCount) * 100)
    }
  }
}
</script>

<style scoped>
/* ========== 今天日期标签 ========== */
.today-label {
  font-size: 13px;
  color: var(--text-light);
  background-color: #f0f0f0;
  padding: 4px 12px;
  border-radius: 20px;
}

/* ========== 统计卡片网格 ========== */
.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 16px;
}

.stats-grid-2 {
  grid-template-columns: repeat(2, 1fr);
}

/* ========== 统计卡片 ========== */
.stat-card {
  text-align: center;
  padding: 24px 16px;
  min-height: 130px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.stat-label {
  font-size: 13px;
  color: var(--text-light);
  margin-bottom: 8px;
}

.stat-value {
  font-size: 32px;
  font-weight: 700;
  color: var(--text);
  margin-bottom: 8px;
  line-height: 1.2;
}

.stat-value.primary {
  color: var(--primary);
}

.stat-value.warning {
  color: var(--warning);
}

.stat-growth {
  font-size: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
}

.stat-growth.up {
  color: #4CAF50;
}

.stat-growth.down {
  color: var(--danger);
}

.no-growth {
  color: var(--text-light);
}

.growth-label {
  color: var(--text-light);
  font-size: 11px;
}

.stat-desc {
  font-size: 12px;
  color: var(--text-light);
  margin-top: 4px;
}

/* ========== 待处理卡片边框颜色 ========== */
.pending-card {
  border-left: 4px solid var(--warning);
}

.cooking-card {
  border-left: 4px solid #ff9800;
}

/* ========== 卡片内嵌加载文字 ========== */
.card-loading {
  font-size: 13px;
  color: var(--text-light);
}

/* ========== 图表区域卡片 ========== */
.chart-card {
  margin-bottom: 16px;
}

.chart-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.chart-header h3 {
  font-size: 16px;
  font-weight: 600;
}

.chart-controls {
  display: flex;
  align-items: center;
  gap: 8px;
}

.chart-date-input {
  padding: 6px 10px;
  border: 1px solid var(--border);
  border-radius: 6px;
  font-size: 12px;
  outline: none;
}

.chart-date-input:focus {
  border-color: var(--primary);
}

.date-sep {
  font-size: 12px;
  color: var(--text-light);
}

.chart-select {
  padding: 6px 10px;
  border: 1px solid var(--border);
  border-radius: 6px;
  font-size: 12px;
  outline: none;
  background: var(--white);
  cursor: pointer;
}

/* ========== 图表内容区 ========== */
.chart-body {
  min-height: 200px;
}

.chart-loading,
.chart-empty {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 200px;
  font-size: 13px;
  color: var(--text-light);
}

/* ========== CSS 柱状图（垂直） ========== */
.bar-chart {
  display: flex;
  align-items: flex-end;
  justify-content: space-around;
  height: 280px;
  padding: 10px 0;
  gap: 12px;
}

.bar-column {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: flex-end;
  height: 100%;
  min-width: 30px;
}

.bar-amount {
  font-size: 10px;
  color: var(--text-light);
  margin-bottom: 4px;
  white-space: nowrap;
  transform: rotate(-30deg);
  transform-origin: center bottom;
}

.bar-fill {
  width: 100%;
  max-width: 48px;
  background: linear-gradient(180deg, #66bb6a 0%, #4CAF50 100%);
  border-radius: 4px 4px 0 0;
  min-height: 4px;
  transition: height 0.4s ease;
}

.bar-label {
  font-size: 10px;
  color: var(--text-light);
  margin-top: 6px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 100%;
}

/* ========== CSS 条形图（水平） ========== */
.h-bar-chart {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.h-bar-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

/* 左侧：排名 + 菜名 */
.h-bar-label {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 160px;
  min-width: 120px;
  flex-shrink: 0;
}

.rank-num {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  border-radius: 4px;
  background-color: #e0e0e0;
  font-size: 12px;
  font-weight: 600;
  color: var(--text-light);
}

.rank-num.rank-top {
  background-color: var(--primary);
  color: #fff;
}

.dish-name {
  font-size: 13px;
  color: var(--text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 中间：条形图轨道 */
.h-bar-track {
  flex: 1;
  height: 20px;
  background-color: #f0f0f0;
  border-radius: 10px;
  overflow: hidden;
}

.h-bar-fill {
  height: 100%;
  background: linear-gradient(90deg, #a5d6a7 0%, #4CAF50 100%);
  border-radius: 10px;
  min-width: 2%;
  transition: width 0.5s ease;
}

/* 右侧：销量 + 营收 */
.h-bar-stats {
  display: flex;
  gap: 12px;
  min-width: 120px;
  justify-content: flex-end;
  flex-shrink: 0;
}

.sales-count {
  font-size: 13px;
  font-weight: 600;
  color: var(--text);
}

.sales-revenue {
  font-size: 13px;
  color: var(--danger);
  font-weight: 500;
}

/* ========== 响应式 ========== */
/* 平板：4 列 → 2 列 */
@media (max-width: 1024px) {
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .h-bar-label {
    width: 120px;
    min-width: 100px;
  }

  .h-bar-stats {
    min-width: 100px;
    gap: 8px;
  }
}

/* 手机：全部单列 */
@media (max-width: 640px) {
  .stats-grid,
  .stats-grid-2 {
    grid-template-columns: 1fr;
  }

  .stat-value {
    font-size: 26px;
  }

  .chart-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 10px;
  }

  .chart-controls {
    flex-wrap: wrap;
  }

  .bar-chart {
    gap: 6px;
  }

  .bar-amount {
    font-size: 9px;
    transform: rotate(-45deg);
  }

  .h-bar-row {
    flex-direction: column;
    align-items: flex-start;
    gap: 4px;
    padding: 8px 0;
    border-bottom: 1px solid #f5f5f5;
  }

  .h-bar-track {
    width: 100%;
  }
}
</style>
