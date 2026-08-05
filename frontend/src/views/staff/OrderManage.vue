<!--
  OrderManage.vue — 农家乐订餐管理系统 订单处理页面（员工/管理员通用）

  本组件将原"订单管理"与"厨房队列"两个页面整合为一个页面，通过视图切换复用：
  1. 订单列表视图：
     - 状态筛选标签页（全部、待确认、已确认、制作中、已完成、已取消）
     - 日期范围筛选 + 订单号搜索
     - 订单列表表格 + 行展开详情（展开时调用详情接口加载菜品明细）
     - 基于状态的快捷操作按钮（确认接单、开始制作、完成出餐）
     - 分页组件
  2. 厨房视图（原厨房队列页面整合而来）：
     - 双列卡片展示已确认 + 制作中的订单（每 30 秒自动刷新 + 手动刷新）
     - 等待时长颜色警示（>15 分钟橙色、>30 分钟红色）、新订单动画徽章
     - 卡片内快捷操作（开始制作 / 完成出餐）
  3. 两种视图共用同一套状态流转操作，操作成功后两个视图的数据同时刷新
-->
<template>
  <!-- ========== 页面容器 ========== -->
  <div class="container">
    <!-- ========== 页面标题栏：标题 + 视图切换 ========== -->
    <div class="page-header">
      <h2>订单处理</h2>
      <div class="header-right">
        <span v-if="viewMode === 'kitchen' && autoRefreshTimer" class="auto-refresh-hint">
          每 30 秒自动刷新
        </span>
        <button
          v-if="viewMode === 'kitchen'"
          class="btn btn-primary btn-sm"
          @click="fetchKitchenQueue"
          :disabled="kitchenLoading"
        >
          {{ kitchenLoading ? '刷新中...' : '手动刷新' }}
        </button>
        <div class="view-toggle">
          <button
            class="toggle-btn"
            :class="{ active: viewMode === 'list' }"
            @click="switchView('list')"
          >订单列表</button>
          <button
            class="toggle-btn"
            :class="{ active: viewMode === 'kitchen' }"
            @click="switchView('kitchen')"
          >厨房视图</button>
        </div>
      </div>
    </div>

    <!-- ==================================================
         视图一：订单列表
         ================================================== -->
    <template v-if="viewMode === 'list'">
      <!-- ========== 筛选条件区域 ========== -->
      <div class="card filter-card">
        <div class="filter-row">
          <!-- 日期范围筛选 -->
          <div class="filter-item">
            <label>下单日期</label>
            <input
              v-model="filters.startDate"
              type="date"
              class="date-input"
              @change="handleSearch"
            />
            <span class="date-separator">至</span>
            <input
              v-model="filters.endDate"
              type="date"
              class="date-input"
              @change="handleSearch"
            />
          </div>

          <!-- 订单号搜索 -->
          <div class="filter-item">
            <label>订单号</label>
            <input
              v-model="filters.orderNo"
              type="text"
              placeholder="输入订单号搜索"
              class="search-input"
              @keyup.enter="handleSearch"
            />
          </div>

          <!-- 搜索按钮 -->
          <div class="filter-item filter-actions">
            <button class="btn btn-primary" @click="handleSearch">搜索</button>
            <button class="btn btn-reset" @click="handleReset">重置</button>
          </div>
        </div>
      </div>

      <!-- ========== 状态筛选标签页 ========== -->
      <div class="status-tabs">
        <span
          v-for="tab in statusTabs"
          :key="tab.value"
          class="tab-item"
          :class="{ active: filters.status === tab.value }"
          @click="handleStatusChange(tab.value)"
        >
          {{ tab.label }}
        </span>
      </div>

      <!-- ========== 加载中状态 ========== -->
      <div v-if="loading" class="loading">数据加载中，请稍候...</div>

      <!-- ========== 空状态提示 ========== -->
      <div v-else-if="orders.length === 0" class="empty-state">
        <p>暂无订单数据</p>
        <p v-if="filters.status" class="empty-sub">当前筛选条件下没有匹配的订单</p>
      </div>

      <!-- ========== 订单列表表格 ========== -->
      <template v-else>
        <div class="card table-card">
          <table class="table">
            <thead>
              <tr>
                <th style="width: 160px">订单号</th>
                <th>客户</th>
                <th>用餐时间</th>
                <th>人数</th>
                <th>桌型</th>
                <th>金额</th>
                <th>状态</th>
                <th style="width: 160px">操作</th>
              </tr>
            </thead>
            <tbody>
              <!-- 每条订单展示两行：主行 + 可展开详情行 -->
              <template v-for="order in orders" :key="order.id">
                <!-- 订单主行 -->
                <tr
                  class="order-row"
                  :class="{ expanded: expandedId === order.id }"
                  @click="toggleExpand(order)"
                >
                  <td class="order-no-cell">{{ order.orderNo }}</td>
                  <td>{{ order.customerName || order.contactName || '-' }}</td>
                  <td>{{ formatDate(order.dineDate) }} {{ dineTimeText(order.dineTime) }}</td>
                  <td>{{ order.guestCount }}人</td>
                  <td>{{ tableTypeText(order.tableType) }}</td>
                  <td class="amount-cell">&yen;{{ order.totalAmount }}</td>
                  <td>
                    <span class="badge" :class="getStatusClass(order.status)">
                      {{ getStatusText(order.status) }}
                    </span>
                  </td>
                  <td class="action-cell" @click.stop>
                    <!-- 待确认 → 确认接单 -->
                    <button
                      v-if="order.status === 'PENDING_CONFIRM'"
                      class="btn btn-sm btn-confirm"
                      @click="handleConfirm(order)"
                    >
                      确认接单
                    </button>
                    <!-- 已确认 → 开始制作 -->
                    <button
                      v-if="order.status === 'CONFIRMED'"
                      class="btn btn-sm btn-cooking"
                      @click="handleStartCooking(order)"
                    >
                      开始制作
                    </button>
                    <!-- 制作中 → 完成出餐 -->
                    <button
                      v-if="order.status === 'COOKING'"
                      class="btn btn-sm btn-complete"
                      @click="handleComplete(order)"
                    >
                      完成出餐
                    </button>
                    <!-- 详情展开/收起 -->
                    <span class="expand-hint">
                      {{ expandedId === order.id ? '收起' : '详情' }}
                    </span>
                  </td>
                </tr>

                <!-- 订单详情展开行 -->
                <tr v-if="expandedId === order.id" class="detail-row">
                  <td colspan="8">
                    <div class="order-detail">
                      <!-- 明细加载中 -->
                      <div v-if="detailLoading" class="loading">明细加载中...</div>

                      <template v-else-if="orderDetail">
                        <!-- 菜品列表 -->
                        <div class="detail-section">
                          <h4>菜品明细</h4>
                          <table class="detail-table">
                            <thead>
                              <tr>
                                <th>菜品名称</th>
                                <th>单价</th>
                                <th>数量</th>
                                <th>小计</th>
                                <th>备注</th>
                              </tr>
                            </thead>
                            <tbody>
                              <tr v-for="item in orderDetail.orderItems" :key="item.id">
                                <td>{{ item.name }}</td>
                                <td>&yen;{{ item.price }}</td>
                                <td>{{ item.quantity }}</td>
                                <td>&yen;{{ item.subtotal }}</td>
                                <td>{{ item.remark || '-' }}</td>
                              </tr>
                            </tbody>
                          </table>
                        </div>

                        <!-- 联系信息 -->
                        <div class="detail-section">
                          <h4>联系信息</h4>
                          <p>联系人：{{ orderDetail.contactName || '-' }}</p>
                          <p>联系电话：{{ orderDetail.contactPhone || '-' }}</p>
                          <p v-if="orderDetail.remark">备注：{{ orderDetail.remark }}</p>
                        </div>

                        <!-- 时间记录 -->
                        <div class="detail-section">
                          <h4>时间记录</h4>
                          <p>下单时间：{{ formatDateTime(orderDetail.createTime) }}</p>
                          <p v-if="orderDetail.confirmTime">确认时间：{{ formatDateTime(orderDetail.confirmTime) }}</p>
                          <p v-if="orderDetail.completeTime">完成时间：{{ formatDateTime(orderDetail.completeTime) }}</p>
                          <p v-if="orderDetail.cancelTime">取消时间：{{ formatDateTime(orderDetail.cancelTime) }}</p>
                        </div>
                      </template>
                    </div>
                  </td>
                </tr>
              </template>
            </tbody>
          </table>
        </div>

        <!-- ========== 分页组件 ========== -->
        <div class="pagination" v-if="total > 0">
          <button
            class="btn btn-sm"
            :disabled="page === 1"
            @click="changePage(page - 1)"
          >
            上一页
          </button>
          <span class="page-info">第 {{ page }} / {{ totalPages }} 页（共 {{ total }} 条）</span>
          <button
            class="btn btn-sm"
            :disabled="page >= totalPages"
            @click="changePage(page + 1)"
          >
            下一页
          </button>
        </div>
      </template>
    </template>

    <!-- ==================================================
         视图二：厨房视图（原厨房队列整合）
         ================================================== -->
    <template v-else>
      <!-- 加载中 -->
      <div v-if="kitchenLoading && kitchenOrders.length === 0" class="loading">
        加载厨房队列中...
      </div>

      <!-- 空队列 -->
      <div v-else-if="kitchenOrders.length === 0" class="empty-state queue-empty">
        <span class="empty-icon">&#10003;</span>
        <p>当前没有待制作订单</p>
        <p class="empty-sub">所有订单已处理完毕，厨房暂时空闲</p>
      </div>

      <!-- 订单卡片网格 -->
      <div v-else class="queue-grid">
        <div
          v-for="order in kitchenOrders"
          :key="order.id"
          class="order-card"
          :class="getCardClass(order)"
        >
          <!-- 新订单动画徽章 -->
          <span v-if="isNewOrder(order)" class="new-badge">新订单</span>

          <!-- 卡片头部：订单号 + 状态 -->
          <div class="card-header">
            <span class="order-no-large">#{{ order.orderNo }}</span>
            <span class="badge" :class="getStatusClass(order.status)">
              {{ getStatusText(order.status) }}
            </span>
          </div>

          <!-- 订单信息行 -->
          <div class="card-info">
            <span class="info-item">
              <em class="info-icon">&#127869;</em>
              {{ formatDate(order.dineDate) }} {{ dineTimeText(order.dineTime) }}
            </span>
            <span class="info-item wait-minutes" :class="getWaitClass(order)">
              等待 {{ waitMinutes(order) }} 分钟
            </span>
            <span class="info-item">{{ tableTypeText(order.tableType) }}</span>
            <span class="info-item">{{ order.guestCount }}人</span>
          </div>

          <!-- 菜品明细列表 -->
          <div class="card-dishes">
            <div
              v-for="item in order.orderItems"
              :key="item.id"
              class="dish-row"
            >
              <span class="dish-name">{{ item.name }}</span>
              <span class="dish-qty">x{{ item.quantity }}</span>
              <span v-if="item.remark" class="dish-remark">{{ item.remark }}</span>
            </div>
          </div>

          <!-- 卡片底部操作按钮 -->
          <div class="card-actions">
            <button
              v-if="order.status === 'CONFIRMED'"
              class="btn btn-sm btn-cooking btn-block"
              @click="handleStartCooking(order)"
            >
              开始制作
            </button>
            <button
              v-if="order.status === 'COOKING'"
              class="btn btn-sm btn-complete btn-block"
              @click="handleComplete(order)"
            >
              完成出餐
            </button>
          </div>
        </div>
      </div>
    </template>
  </div>
</template>

<script>
// 导入 Axios 实例
import api from '@/api/index.js'

export default {
  name: 'OrderManage',

  // ==================== 组件数据 ====================
  data() {
    return {
      /** 当前视图模式：'list' 订单列表 | 'kitchen' 厨房视图 */
      viewMode: 'list',

      // ---- 订单列表视图 ----

      /** 是否正在加载数据 */
      loading: false,

      /** 订单列表数据 */
      orders: [],

      /** 当前展开详情的订单 ID，null 表示无展开 */
      expandedId: null,

      /** 展开订单的详情数据（含菜品明细） */
      orderDetail: null,

      /** 详情是否加载中 */
      detailLoading: false,

      /** 筛选条件 */
      filters: {
        status: '',       // 状态筛选：空字符串表示"全部"
        startDate: '',    // 下单日期起始
        endDate: '',      // 下单日期截止
        orderNo: ''       // 订单号搜索关键词
      },

      /** 当前页码 */
      page: 1,

      /** 每页条数 */
      pageSize: 10,

      /** 总记录数 */
      total: 0,

      /** 状态筛选标签页定义 */
      statusTabs: [
        { label: '全部', value: '' },
        { label: '待确认', value: 'PENDING_CONFIRM' },
        { label: '已确认', value: 'CONFIRMED' },
        { label: '制作中', value: 'COOKING' },
        { label: '已完成', value: 'COMPLETED' },
        { label: '已取消', value: 'CANCELLED' }
      ],

      // ---- 厨房视图 ----

      /** 厨房待制作订单列表 */
      kitchenOrders: [],

      /** 厨房视图加载状态 */
      kitchenLoading: false,

      /** 自动刷新定时器 ID */
      autoRefreshTimer: null,

      /** 自动刷新间隔（毫秒） */
      refreshInterval: 30000
    }
  },

  // ==================== 计算属性 ====================
  computed: {
    /**
     * 计算总页数
     * @returns {number}
     */
    totalPages() {
      return Math.ceil(this.total / this.pageSize) || 1
    }
  },

  // ==================== 生命周期 ====================
  mounted() {
    // 页面挂载后加载订单列表
    this.fetchOrders()
  },

  beforeUnmount() {
    // 组件销毁前清除自动刷新定时器，防止内存泄漏
    this.stopAutoRefresh()
  },

  // ==================== 方法 ====================
  methods: {
    // ==================== 视图切换 ====================

    /**
     * 切换订单列表 / 厨房视图
     * 进入厨房视图时加载队列并启动自动刷新，离开时停止
     *
     * @param {string} mode — 'list' | 'kitchen'
     */
    switchView(mode) {
      this.viewMode = mode
      if (mode === 'kitchen') {
        this.fetchKitchenQueue()
        this.startAutoRefresh()
      } else {
        this.stopAutoRefresh()
        this.fetchOrders()
      }
    },

    /**
     * 启动自动刷新定时器
     */
    startAutoRefresh() {
      this.stopAutoRefresh()
      this.autoRefreshTimer = setInterval(() => {
        this.fetchKitchenQueue()
      }, this.refreshInterval)
    },

    /**
     * 停止自动刷新定时器
     */
    stopAutoRefresh() {
      if (this.autoRefreshTimer) {
        clearInterval(this.autoRefreshTimer)
        this.autoRefreshTimer = null
      }
    },

    // ==================== 订单列表数据 ====================

    /**
     * 获取订单列表
     * 携带当前筛选条件、分页参数请求后端接口
     */
    async fetchOrders() {
      this.loading = true
      try {
        const params = {
          page: this.page,
          pageSize: this.pageSize
        }

        // 拼接筛选条件
        if (this.filters.status) {
          params.status = this.filters.status
        }
        if (this.filters.startDate) {
          params.startDate = this.filters.startDate
        }
        if (this.filters.endDate) {
          params.endDate = this.filters.endDate
        }
        if (this.filters.orderNo) {
          params.orderNo = this.filters.orderNo
        }

        const res = await api.get('/api/order/list', { params })
        const data = res.data

        if (data.code === 200 || data.code === 0) {
          // 兼容分页数据和普通数组两种返回格式
          const payload = data.data
          if (payload && payload.records) {
            this.orders = payload.records
            this.total = payload.total || 0
          } else if (Array.isArray(payload)) {
            this.orders = payload
            this.total = payload.length
          } else {
            this.orders = []
            this.total = 0
          }
        } else {
          this.orders = []
          this.total = 0
        }
      } catch (err) {
        console.error('获取订单列表失败:', err)
        this.orders = []
        this.total = 0
      } finally {
        this.loading = false
      }
    },

    /**
     * 获取厨房队列（CONFIRMED + COOKING 订单，按创建时间升序）
     */
    async fetchKitchenQueue() {
      this.kitchenLoading = true
      try {
        const res = await api.get('/api/kitchen/queue')
        const data = res.data
        if (data.code === 200 || data.code === 0) {
          const payload = data.data
          this.kitchenOrders = Array.isArray(payload)
            ? payload
            : (payload && payload.records) ? payload.records : []
        } else {
          this.kitchenOrders = []
        }
      } catch (err) {
        console.error('获取厨房队列失败:', err)
        this.kitchenOrders = []
      } finally {
        this.kitchenLoading = false
      }
    },

    // ==================== 筛选与分页 ====================

    /**
     * 切换状态筛选标签
     * @param {string} status — 状态值，空字符串表示全部
     */
    handleStatusChange(status) {
      this.filters.status = status
      this.page = 1
      this.expandedId = null
      this.fetchOrders()
    },

    /**
     * 搜索按钮点击处理
     */
    handleSearch() {
      this.page = 1
      this.expandedId = null
      this.fetchOrders()
    },

    /**
     * 重置筛选条件
     */
    handleReset() {
      this.filters.status = ''
      this.filters.startDate = ''
      this.filters.endDate = ''
      this.filters.orderNo = ''
      this.page = 1
      this.expandedId = null
      this.fetchOrders()
    },

    /**
     * 切换页码
     * @param {number} newPage — 目标页码
     */
    changePage(newPage) {
      if (newPage < 1 || newPage > this.totalPages) return
      this.page = newPage
      this.expandedId = null
      this.fetchOrders()
    },

    /**
     * 展开/收起订单详情
     * 展开时调用订单详情接口，加载菜品明细
     *
     * @param {Object} order — 订单对象
     */
    async toggleExpand(order) {
      if (this.expandedId === order.id) {
        // 收起
        this.expandedId = null
        this.orderDetail = null
        return
      }

      this.expandedId = order.id
      this.orderDetail = null
      this.detailLoading = true

      try {
        const res = await api.get(`/api/order/${order.id}`)
        const data = res.data
        if ((data.code === 200 || data.code === 0) && data.data) {
          this.orderDetail = data.data
        } else {
          // 详情接口失败时退化为列表行数据（无明细）
          this.orderDetail = { ...order, orderItems: [] }
        }
      } catch (err) {
        console.error('获取订单详情失败:', err)
        this.orderDetail = { ...order, orderItems: [] }
      } finally {
        this.detailLoading = false
      }
    },

    // ==================== 订单操作（两视图共用） ====================

    /**
     * 操作成功后刷新当前视图数据
     */
    refreshCurrentView() {
      if (this.viewMode === 'kitchen') {
        this.fetchKitchenQueue()
      } else {
        this.fetchOrders()
      }
    },

    /**
     * 确认接单 — 将"待确认"订单变为"已确认"
     * @param {Object} order — 订单对象
     */
    async handleConfirm(order) {
      if (!confirm(`确认接单？订单号：${order.orderNo}`)) return
      try {
        const res = await api.put(`/api/order/confirm/${order.id}`)
        const data = res.data
        if (data.code === 200 || data.code === 0) {
          this.refreshCurrentView()
        } else {
          alert(data.message || data.msg || '操作失败')
        }
      } catch (err) {
        console.error('确认接单失败:', err)
        alert('操作失败，请稍后重试')
      }
    },

    /**
     * 开始制作 — 将"已确认"订单变为"制作中"
     * @param {Object} order — 订单对象
     */
    async handleStartCooking(order) {
      if (!confirm(`确认开始制作？订单号：${order.orderNo}`)) return
      try {
        const res = await api.put(`/api/order/cooking/${order.id}`)
        const data = res.data
        if (data.code === 200 || data.code === 0) {
          this.refreshCurrentView()
        } else {
          alert(data.message || data.msg || '操作失败')
        }
      } catch (err) {
        console.error('开始制作失败:', err)
        alert('操作失败，请稍后重试')
      }
    },

    /**
     * 完成出餐 — 将"制作中"订单变为"已完成"
     * @param {Object} order — 订单对象
     */
    async handleComplete(order) {
      if (!confirm(`确认完成出餐？订单号：${order.orderNo}`)) return
      try {
        const res = await api.put(`/api/order/complete/${order.id}`)
        const data = res.data
        if (data.code === 200 || data.code === 0) {
          this.refreshCurrentView()
        } else {
          alert(data.message || data.msg || '操作失败')
        }
      } catch (err) {
        console.error('完成出餐失败:', err)
        alert('操作失败，请稍后重试')
      }
    },

    // ==================== 格式化与视觉辅助方法 ====================

    /**
     * 获取状态对应的 CSS 类名
     * @param {string} status — 订单状态
     * @returns {string} — CSS 类名
     */
    getStatusClass(status) {
      const map = {
        PENDING_CONFIRM: 'badge-warning',
        CONFIRMED: 'badge-info',
        COOKING: 'badge-warning',
        COMPLETED: 'badge-success',
        CANCELLED: 'badge-danger'
      }
      return map[status] || 'badge-info'
    },

    /**
     * 获取状态的中文显示文本
     * @param {string} status — 订单状态
     * @returns {string} — 中文状态名
     */
    getStatusText(status) {
      const map = {
        PENDING_CONFIRM: '待确认',
        CONFIRMED: '已确认',
        COOKING: '制作中',
        COMPLETED: '已完成',
        CANCELLED: '已取消'
      }
      return map[status] || status
    },

    /**
     * 桌型代码转中文
     * @param {string} tableType — PRIVATE_ROOM / HALL / OUTDOOR
     * @returns {string}
     */
    tableTypeText(tableType) {
      const map = {
        PRIVATE_ROOM: '包间',
        HALL: '大厅',
        OUTDOOR: '户外'
      }
      return map[tableType] || tableType || '-'
    },

    /**
     * 用餐时段代码转中文
     * @param {string} dineTime — LUNCH / DINNER
     * @returns {string}
     */
    dineTimeText(dineTime) {
      const map = {
        LUNCH: '午市',
        DINNER: '晚市'
      }
      return map[dineTime] || dineTime || ''
    },

    /**
     * 计算订单已等待分钟数（按下单时间至今）
     * @param {Object} order — 订单对象
     * @returns {number}
     */
    waitMinutes(order) {
      if (!order.createTime) return 0
      const created = new Date(order.createTime).getTime()
      const mins = Math.floor((Date.now() - created) / 60000)
      return mins > 0 ? mins : 0
    },

    /**
     * 判断订单是否为新订单（创建时间在 2 分钟内）
     * @param {Object} order — 订单对象
     * @returns {boolean}
     */
    isNewOrder(order) {
      if (!order.createTime) return false
      const created = new Date(order.createTime).getTime()
      return (Date.now() - created) < 2 * 60 * 1000
    },

    /**
     * 获取订单卡片的额外 CSS 类名（按等待时间颜色编码）
     * @param {Object} order — 订单对象
     * @returns {string}
     */
    getCardClass(order) {
      const mins = this.waitMinutes(order)
      if (mins > 30) return 'card-wait-long'
      if (mins > 15) return 'card-wait-medium'
      return ''
    },

    /**
     * 获取等待时间文字的颜色 CSS 类
     * @param {Object} order — 订单对象
     * @returns {string}
     */
    getWaitClass(order) {
      const mins = this.waitMinutes(order)
      if (mins > 30) return 'wait-red'
      if (mins > 15) return 'wait-orange'
      return ''
    },

    /**
     * 格式化日期（仅保留日期部分）
     * @param {string} dateStr — ISO 日期字符串
     * @returns {string} — "YYYY-MM-DD" 格式
     */
    formatDate(dateStr) {
      if (!dateStr) return '-'
      return String(dateStr).substring(0, 10)
    },

    /**
     * 格式化日期时间
     * @param {string} dateStr — ISO 日期时间字符串
     * @returns {string} — "YYYY-MM-DD HH:mm" 格式
     */
    formatDateTime(dateStr) {
      if (!dateStr) return '-'
      return String(dateStr).substring(0, 16).replace('T', ' ')
    }
  }
}
</script>

<style scoped>
/* ========== 页面标题栏 ========== */
.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

/* 视图切换按钮组 */
.view-toggle {
  display: flex;
  background: var(--white);
  border: 1px solid var(--border);
  border-radius: 8px;
  overflow: hidden;
}

.toggle-btn {
  padding: 8px 18px;
  font-size: 13px;
  border: none;
  background: var(--white);
  color: var(--text-light);
  cursor: pointer;
  transition: all 0.2s;
}

.toggle-btn.active {
  background: var(--primary);
  color: var(--white);
  font-weight: 600;
}

.auto-refresh-hint {
  font-size: 12px;
  color: var(--text-light);
  background-color: #f0f0f0;
  padding: 2px 8px;
  border-radius: 4px;
}

/* ========== 筛选卡片 ========== */
.filter-card {
  margin-bottom: 16px;
}

.filter-row {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  align-items: flex-end;
}

.filter-item {
  display: flex;
  align-items: center;
  gap: 6px;
}

.filter-item label {
  font-size: 13px;
  color: var(--text-light);
  white-space: nowrap;
}

.date-input {
  padding: 8px 10px;
  border: 1px solid var(--border);
  border-radius: 6px;
  font-size: 13px;
  outline: none;
}

.date-input:focus {
  border-color: var(--primary);
}

.date-separator {
  color: var(--text-light);
  font-size: 13px;
}

.search-input {
  padding: 8px 12px;
  border: 1px solid var(--border);
  border-radius: 6px;
  font-size: 13px;
  width: 200px;
  outline: none;
}

.search-input:focus {
  border-color: var(--primary);
}

.filter-actions {
  gap: 8px;
}

.btn-reset {
  background-color: #f5f5f5;
  color: var(--text);
  padding: 8px 16px;
  border-radius: 6px;
  border: 1px solid var(--border);
  cursor: pointer;
  font-size: 13px;
  transition: background-color 0.2s;
}

.btn-reset:hover {
  background-color: #eaeaea;
}

/* ========== 状态标签页 ========== */
.status-tabs {
  display: flex;
  gap: 4px;
  margin-bottom: 16px;
  background: var(--white);
  border-radius: 8px;
  padding: 4px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}

.tab-item {
  flex: 1;
  text-align: center;
  padding: 10px 8px;
  font-size: 14px;
  cursor: pointer;
  border-radius: 6px;
  color: var(--text-light);
  transition: all 0.2s;
  user-select: none;
}

.tab-item:hover {
  color: var(--primary);
  background-color: #f1f8e9;
}

.tab-item.active {
  color: var(--white);
  background-color: var(--primary);
  font-weight: 600;
}

/* ========== 表格卡片 ========== */
.table-card {
  padding: 0;
  overflow: hidden;
}

/* ========== 订单行 ========== */
.order-row {
  cursor: pointer;
  transition: background-color 0.15s;
}

.order-row:hover {
  background-color: #f9fbe7;
}

.order-row.expanded {
  background-color: #f1f8e9;
}

.order-no-cell {
  font-family: monospace;
  font-size: 13px;
  color: var(--primary);
}

.amount-cell {
  font-weight: 600;
  color: var(--danger);
}

.action-cell {
  white-space: nowrap;
}

.expand-hint {
  font-size: 12px;
  color: var(--primary);
  margin-left: 8px;
  cursor: pointer;
}

/* ========== 操作按钮 ========== */
.btn-confirm {
  background-color: #4CAF50;
  color: #fff;
}

.btn-cooking {
  background-color: #ff9800;
  color: #fff;
}

.btn-complete {
  background-color: #2196f3;
  color: #fff;
}

/* ========== 订单详情展开行 ========== */
.detail-row td {
  padding: 0;
  border-bottom: 2px solid var(--primary);
}

.order-detail {
  padding: 20px 24px;
  background-color: #fafafa;
}

.detail-section {
  margin-bottom: 16px;
}

.detail-section:last-child {
  margin-bottom: 0;
}

.detail-section h4 {
  font-size: 14px;
  color: var(--primary);
  margin-bottom: 10px;
  padding-bottom: 6px;
  border-bottom: 1px dashed var(--border);
}

.detail-section p {
  font-size: 13px;
  color: var(--text-light);
  line-height: 1.8;
}

.detail-table {
  width: 100%;
  border-collapse: collapse;
}

.detail-table th {
  background-color: #f0f0f0;
  padding: 8px 10px;
  font-size: 12px;
  font-weight: 600;
  text-align: left;
}

.detail-table td {
  padding: 8px 10px;
  font-size: 13px;
  border-bottom: 1px solid var(--border);
}

/* ========== 分页 ========== */
.pagination {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 16px;
  padding: 20px 0;
}

.page-info {
  font-size: 13px;
  color: var(--text-light);
}

/* ========== 空状态辅助文字 ========== */
.empty-sub {
  font-size: 13px;
  margin-top: 6px;
}

/* ========== 厨房视图：空队列图标 ========== */
.queue-empty .empty-icon {
  display: inline-block;
  width: 60px;
  height: 60px;
  line-height: 60px;
  border-radius: 50%;
  background-color: #e8f5e9;
  color: var(--primary);
  font-size: 28px;
  margin-bottom: 12px;
}

/* ========== 厨房视图：订单卡片网格 ========== */
.queue-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.order-card {
  position: relative;
  background-color: var(--white);
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  padding: 20px;
  border-left: 4px solid var(--border);
  transition: box-shadow 0.2s;
}

.order-card:hover {
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
}

/* 颜色编码左边框：中等等待（15-30 分钟）→ 橙色 */
.order-card.card-wait-medium {
  border-left-color: var(--warning);
  background-color: #fffdf7;
}

/* 颜色编码左边框：长等待（>30 分钟）→ 红色 */
.order-card.card-wait-long {
  border-left-color: var(--danger);
  background-color: #fffafa;
}

/* 新订单动画徽章 */
.new-badge {
  position: absolute;
  top: -8px;
  right: 12px;
  background: linear-gradient(135deg, #ff6b6b, #ee5a24);
  color: #fff;
  font-size: 11px;
  font-weight: 700;
  padding: 3px 10px;
  border-radius: 10px;
  animation: newPulse 1.5s ease-in-out infinite;
  box-shadow: 0 2px 6px rgba(238, 90, 36, 0.3);
}

@keyframes newPulse {
  0%, 100% { transform: scale(1); opacity: 1; }
  50% { transform: scale(1.08); opacity: 0.85; }
}

/* 卡片头部 */
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.order-no-large {
  font-size: 18px;
  font-weight: 700;
  font-family: monospace;
  color: var(--text);
}

/* 卡片信息行 */
.card-info {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 14px;
  padding-bottom: 12px;
  border-bottom: 1px solid #f0f0f0;
}

.info-item {
  font-size: 13px;
  color: var(--text-light);
}

.info-icon {
  font-style: normal;
  margin-right: 2px;
}

.wait-minutes {
  font-weight: 600;
}

.wait-minutes.wait-orange {
  color: var(--warning);
}

.wait-minutes.wait-red {
  color: var(--danger);
  animation: blinkWait 1s ease-in-out infinite;
}

@keyframes blinkWait {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.5; }
}

/* 菜品明细列表 */
.card-dishes {
  margin-bottom: 14px;
}

.dish-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 0;
  border-bottom: 1px dashed #f5f5f5;
  font-size: 13px;
}

.dish-row:last-child {
  border-bottom: none;
}

.dish-name {
  flex: 1;
  color: var(--text);
}

.dish-qty {
  font-weight: 600;
  color: var(--primary);
  min-width: 32px;
  text-align: right;
}

.dish-remark {
  font-size: 11px;
  color: var(--warning);
  background-color: #fff8e1;
  padding: 1px 6px;
  border-radius: 3px;
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 卡片操作按钮 */
.card-actions {
  margin-top: 4px;
}

/* ========== 响应式 ========== */
@media (max-width: 768px) {
  .filter-row {
    flex-direction: column;
    align-items: stretch;
  }

  .search-input {
    width: 100%;
  }

  .status-tabs {
    flex-wrap: wrap;
  }

  .tab-item {
    flex: none;
    width: calc(33.33% - 4px);
    font-size: 12px;
    padding: 8px 4px;
  }

  .queue-grid {
    grid-template-columns: 1fr;
  }

  .order-no-large {
    font-size: 15px;
  }
}
</style>
