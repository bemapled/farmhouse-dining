<!--
  MyOrders.vue — 农家乐订餐管理系统 我的订单页面（顾客端）

  本组件提供顾客订单历史查看和管理功能，包括：
  1. 订单状态筛选标签（全部 / 待确认 / 已确认 / 制作中 / 已完成 / 已取消）
  2. 订单卡片列表（订单编号、状态徽章、用餐信息、菜品明细、总金额）
  3. 订单详情展开/收起
  4. 取消订单（仅允许在待确认和已确认状态下操作，需要填写取消原因）
  5. 分页加载
  6. 数据加载中和空状态占位
-->
<template>
  <div class="container">
    <!-- ========== 页面标题栏 ========== -->
    <div class="page-header">
      <h2>我的订单</h2>
    </div>

    <!-- ========== 订单状态筛选标签 ========== -->
    <div class="status-tabs">
      <span
        v-for="tab in statusTabs"
        :key="tab.value"
        class="status-tab"
        :class="{ active: activeStatus === tab.value }"
        @click="switchStatus(tab.value)"
      >{{ tab.label }}</span>
    </div>

    <!-- ========== 加载中状态 ========== -->
    <div v-if="loading" class="loading">加载中，请稍候...</div>

    <!-- ========== 空状态 ========== -->
    <div v-if="!loading && orders.length === 0" class="empty-state">
      <p>暂无订单</p>
      <template v-if="activeStatus">
        <p class="empty-hint">当前分类下没有订单，看看其他状态吧</p>
      </template>
      <template v-else>
        <p class="empty-hint">快去菜单页下单吧</p>
        <router-link to="/menu" class="btn btn-primary" style="margin-top: 12px;">
          去点菜
        </router-link>
      </template>
    </div>

    <!-- ========== 订单列表 ========== -->
    <div v-if="!loading && orders.length > 0" class="order-list">
      <div
        v-for="order in orders"
        :key="order.id"
        class="order-card card"
      >
        <!-- 订单头部信息行 -->
        <div class="order-header">
          <div class="order-header-left">
            <span class="order-number">订单号：{{ order.orderNo || order.id }}</span>
            <span class="badge" :class="getStatusBadgeClass(order.status)">
              {{ getStatusLabel(order.status) }}
            </span>
          </div>
          <div class="order-header-right">
            <span class="order-time">
              {{ formatDate(order.createTime || order.createdAt) }}
            </span>
          </div>
        </div>

        <!-- 用餐信息行 -->
        <div class="order-dine-info">
          <span v-if="order.dineDate">
            📅 {{ order.dineDate }}
            {{ getDineTimeLabel(order.dineTime) }}
          </span>
          <span v-if="order.guestCount">👥 {{ order.guestCount }}人</span>
          <span v-if="order.tableType">{{ getTableTypeLabel(order.tableType) }}</span>
        </div>

        <!-- 菜品明细列表 -->
        <div class="order-items">
          <div
            v-for="(item, idx) in (order.items || order.dishes || [])"
            :key="idx"
            class="order-item-row"
          >
            <span class="order-item-name">
              {{ item.name || item.dishName }}
              <span class="order-item-qty">x{{ item.quantity }}</span>
            </span>
            <span class="order-item-price">
              &yen;{{ (item.price || item.dishPrice || 0) * (item.quantity || 1) }}
            </span>
          </div>
        </div>

        <!-- 订单底部：总金额 + 操作按钮 -->
        <div class="order-footer">
          <div class="order-total">
            合计：<strong class="total-price">&yen;{{ order.totalAmount || order.totalPrice || 0 }}</strong>
          </div>

          <div class="order-actions">
            <!-- 查看详情 / 收起详情 -->
            <button
              class="btn btn-sm detail-toggle-btn"
              @click="toggleDetail(order.id)"
            >
              {{ expandedOrderId === order.id ? '收起详情' : '查看详情' }}
            </button>

            <!-- 确认订单（仅待确认状态，顾客确认后变为已确认） -->
            <button
              v-if="order.status === 'PENDING_CONFIRM'"
              class="btn btn-primary btn-sm"
              :disabled="confirmingOrderId === order.id"
              @click="confirmOrder(order)"
            >
              {{ confirmingOrderId === order.id ? '确认中...' : '确认订单' }}
            </button>

            <!-- 取消订单（仅待确认和已确认状态可取消） -->
            <button
              v-if="canCancel(order.status)"
              class="btn btn-danger btn-sm"
              @click="showCancelDialog(order)"
            >
              取消订单
            </button>
          </div>
        </div>

        <!-- ========== 订单详情展开区 ========== -->
        <div v-if="expandedOrderId === order.id" class="order-detail-expanded">
          <div class="detail-section">
            <h4 class="detail-title">订单详情</h4>

            <!-- 基本信息 -->
            <div class="detail-grid">
              <div class="detail-item">
                <span class="detail-label">订单编号</span>
                <span class="detail-value">{{ order.orderNo || order.id }}</span>
              </div>
              <div class="detail-item">
                <span class="detail-label">订单状态</span>
                <span class="badge" :class="getStatusBadgeClass(order.status)">
                  {{ getStatusLabel(order.status) }}
                </span>
              </div>
              <div class="detail-item">
                <span class="detail-label">用餐日期</span>
                <span class="detail-value">{{ order.dineDate || '—' }}</span>
              </div>
              <div class="detail-item">
                <span class="detail-label">用餐时段</span>
                <span class="detail-value">{{ getDineTimeLabel(order.dineTime) }}</span>
              </div>
              <div class="detail-item">
                <span class="detail-label">用餐人数</span>
                <span class="detail-value">{{ order.guestCount || '—' }}人</span>
              </div>
              <div class="detail-item">
                <span class="detail-label">桌型偏好</span>
                <span class="detail-value">{{ getTableTypeLabel(order.tableType) || '—' }}</span>
              </div>
              <div class="detail-item">
                <span class="detail-label">联系人</span>
                <span class="detail-value">{{ order.contactName || '—' }}</span>
              </div>
              <div class="detail-item">
                <span class="detail-label">联系电话</span>
                <span class="detail-value">{{ order.contactPhone || '—' }}</span>
              </div>
              <div class="detail-item">
                <span class="detail-label">下单时间</span>
                <span class="detail-value">{{ formatDate(order.createTime || order.createdAt) }}</span>
              </div>
            </div>

            <!-- 备注 -->
            <div v-if="order.remark" class="detail-remark">
              <span class="detail-label">订单备注：</span>
              <span class="detail-value">{{ order.remark }}</span>
            </div>

            <!-- 菜品明细表格 -->
            <div class="detail-items-table">
              <h4 class="detail-title">菜品明细</h4>
              <table class="table">
                <thead>
                  <tr>
                    <th>菜品名称</th>
                    <th>单价</th>
                    <th>数量</th>
                    <th>备注</th>
                    <th>小计</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="(item, idx) in (order.items || order.dishes || [])" :key="idx">
                    <td>{{ item.name || item.dishName }}</td>
                    <td>&yen;{{ item.price || item.dishPrice || 0 }}</td>
                    <td>{{ item.quantity }}</td>
                    <td>{{ item.remark || '—' }}</td>
                    <td>
                      <strong>&yen;{{ (item.price || item.dishPrice || 0) * (item.quantity || 1) }}</strong>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>

            <!-- 取消原因（仅已取消的订单显示） -->
            <div v-if="order.status === 'CANCELLED' && order.cancelReason" class="cancel-reason">
              <span class="detail-label">取消原因：</span>
              <span class="detail-value">{{ order.cancelReason }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- ========== 分页 ========== -->
    <div v-if="totalPages > 1" class="pagination">
      <button
        class="btn btn-sm page-btn"
        :disabled="currentPage <= 1"
        @click="goToPage(currentPage - 1)"
      >上一页</button>
      <span class="page-info">第 {{ currentPage }} / {{ totalPages }} 页</span>
      <button
        class="btn btn-sm page-btn"
        :disabled="currentPage >= totalPages"
        @click="goToPage(currentPage + 1)"
      >下一页</button>
    </div>

    <!-- ========== 取消订单弹窗 ========== -->
    <div v-if="showCancelModal" class="modal-overlay" @click="closeCancelDialog">
      <div class="modal-content card cancel-dialog" @click.stop>
        <h3 class="dialog-title">取消订单</h3>
        <p class="cancel-warning">
          确定要取消订单 <strong>{{ cancelTarget.orderNo || cancelTarget.id }}</strong> 吗？
        </p>
        <p class="cancel-note">取消后无法恢复，请谨慎操作。</p>

        <div class="form-group">
          <label>取消原因（必选）</label>
          <div class="reason-options">
            <label
              v-for="reason in cancelReasonOptions"
              :key="reason"
              class="reason-option"
              :class="{ selected: cancelReason === reason }"
            >
              <input type="radio" v-model="cancelReason" :value="reason" />
              <span>{{ reason }}</span>
            </label>
          </div>
        </div>

        <!-- 错误提示 -->
        <div v-if="cancelErrorMsg" class="alert alert-error">{{ cancelErrorMsg }}</div>

        <div class="dialog-actions">
          <button
            class="btn btn-danger"
            :disabled="cancelling"
            @click="confirmCancel"
          >
            {{ cancelling ? '取消中...' : '确认取消' }}
          </button>
          <button class="btn cancel-btn" @click="closeCancelDialog">返回</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
// 导入 Axios 实例
import api from '@/api/index.js'

/**
 * 订单状态标签映射表
 */
const STATUS_LABELS = {
  PENDING_CONFIRM: '待确认',
  CONFIRMED: '已确认',
  COOKING: '制作中',
  COMPLETED: '已完成',
  CANCELLED: '已取消'
}

/**
 * 订单状态徽章样式映射表
 */
const STATUS_BADGE_CLASS = {
  PENDING_CONFIRM: 'badge-warning',
  CONFIRMED: 'badge-info',
  COOKING: 'badge-warning',
  COMPLETED: 'badge-success',
  CANCELLED: 'badge-danger'
}

/**
 * 用餐时段标签映射表
 */
const DINE_TIME_LABELS = {
  LUNCH: '午餐',
  DINNER: '晚餐'
}

/**
 * 桌型标签映射表
 */
const TABLE_TYPE_LABELS = {
  PRIVATE_ROOM: '包间',
  HALL: '大厅',
  OUTDOOR: '户外'
}

export default {
  name: 'MyOrders',

  // ==================== 组件数据 ====================
  data() {
    return {
      /** 是否正在加载数据 */
      loading: false,

      /** 订单列表 */
      orders: [],

      /** 状态筛选标签列表 */
      statusTabs: [
        { label: '全部', value: '' },
        { label: '待确认', value: 'PENDING_CONFIRM' },
        { label: '已确认', value: 'CONFIRMED' },
        { label: '制作中', value: 'COOKING' },
        { label: '已完成', value: 'COMPLETED' },
        { label: '已取消', value: 'CANCELLED' }
      ],

      /** 当前选中的状态筛选值（空字符串表示"全部"） */
      activeStatus: '',

      /** 当前页码 */
      currentPage: 1,

      /** 每页条数 */
      pageSize: 10,

      /** 总页数 */
      totalPages: 0,

      /** 总条数 */
      total: 0,

      /** 当前展开详情的订单 ID（null 表示没有展开） */
      expandedOrderId: null,

      /** 是否显示取消弹窗 */
      showCancelModal: false,

      /** 当前要取消的订单对象 */
      cancelTarget: null,

      /** 取消原因（从预设选项中选择） */
      cancelReason: '',

      /** 取消原因预设选项 */
      cancelReasonOptions: [
        '行程有变，无法到店',
        '重复下单',
        '订单信息填写错误',
        '想修改菜品或用餐时间',
        '其他原因'
      ],

      /** 取消过程中的错误信息 */
      cancelErrorMsg: '',

      /** 是否正在执行取消操作 */
      cancelling: false,

      /** 正在执行确认操作的订单 ID（防止重复点击） */
      confirmingOrderId: null
    }
  },

  // ==================== 生命周期 ====================
  mounted() {
    // 检查登录状态
    if (!this.isLoggedIn()) {
      this.$router.push('/login')
      return
    }

    // 加载订单数据
    this.fetchOrders()
  },

  // ==================== 方法 ====================
  methods: {
    /**
     * 检查是否已登录
     *
     * @returns {boolean}
     */
    isLoggedIn() {
      return !!localStorage.getItem('token')
    },

    // ==================== 数据获取 ====================

    /**
     * 获取订单列表数据
     * 根据当前筛选状态和页码请求数据
     */
    async fetchOrders() {
      this.loading = true

      // 构建请求参数
      const params = {
        page: this.currentPage,
        pageSize: this.pageSize
      }

      // 状态筛选（非"全部"时传递）
      if (this.activeStatus) {
        params.status = this.activeStatus
      }

      try {
        const res = await api.get('/api/order/list', { params })
        const data = res.data

        if (data.code === 200 || data.code === 0) {
          const payload = data.data
          // 兼容不同的分页返回结构
          if (payload && payload.records) {
            this.orders = payload.records
            this.total = payload.total
            this.totalPages = payload.pages || Math.ceil(payload.total / this.pageSize)
          } else if (payload && payload.list) {
            this.orders = payload.list
            this.total = payload.total
            this.totalPages = payload.pages || Math.ceil(payload.total / this.pageSize)
          } else if (Array.isArray(payload)) {
            this.orders = payload
            this.total = payload.length
            this.totalPages = 1
          } else {
            this.orders = []
            this.total = 0
            this.totalPages = 0
          }
        } else {
          this.orders = []
          this.total = 0
          this.totalPages = 0
        }
      } catch (err) {
        console.error('获取订单列表失败：', err)
        this.orders = []
        this.total = 0
        this.totalPages = 0
      } finally {
        this.loading = false
      }
    },

    // ==================== 状态筛选 ====================

    /**
     * 切换订单状态筛选并重新加载
     *
     * @param {string} status — 状态值，空字符串表示"全部"
     */
    switchStatus(status) {
      if (this.activeStatus === status) return
      this.activeStatus = status
      this.currentPage = 1
      this.expandedOrderId = null
      this.fetchOrders()
    },

    // ==================== 分页 ====================

    /**
     * 跳转到指定页码
     *
     * @param {number} page — 目标页码
     */
    goToPage(page) {
      if (page < 1 || page > this.totalPages) return
      this.currentPage = page
      this.expandedOrderId = null
      this.fetchOrders()

      // 滚动到页面顶部
      window.scrollTo({ top: 0, behavior: 'smooth' })
    },

    // ==================== 订单详情展开/收起 ====================

    /**
     * 切换订单详情的展开/收起状态
     * 点击同一个订单则收起，否则展开新的
     * 展开时调用订单详情接口补全菜品明细（列表接口不返回明细）
     *
     * @param {string|number} orderId — 订单 ID
     */
    async toggleDetail(orderId) {
      if (this.expandedOrderId === orderId) {
        // 收起
        this.expandedOrderId = null
        return
      }

      // 展开
      this.expandedOrderId = orderId

      // 补全菜品明细
      const order = this.orders.find(o => o.id === orderId)
      if (order && !order.items) {
        try {
          const res = await api.get(`/api/order/${orderId}`)
          const data = res.data
          if ((data.code === 200 || data.code === 0) && data.data) {
            // 将明细挂到订单对象上（模板读取 order.items）
            order.items = data.data.orderItems || []
          }
        } catch (err) {
          console.error('获取订单明细失败：', err)
        }
      }
    },

    // ==================== 取消订单 ====================

    /**
     * 显示取消订单弹窗
     *
     * @param {Object} order — 要取消的订单对象
     */
    showCancelDialog(order) {
      this.cancelTarget = order
      // 默认选中第一个原因，减少用户操作
      this.cancelReason = this.cancelReasonOptions[0]
      this.cancelErrorMsg = ''
      this.showCancelModal = true
    },

    /**
     * 关闭取消订单弹窗
     */
    closeCancelDialog() {
      this.showCancelModal = false
      this.cancelTarget = null
      this.cancelReason = ''
      this.cancelErrorMsg = ''
    },

    /**
     * 确认取消订单
     * 验证取消原因后调用后端 API
     */
    async confirmCancel() {
      // 验证取消原因（单选项，必选一个）
      if (!this.cancelReason) {
        this.cancelErrorMsg = '请选择取消原因'
        return
      }

      if (!this.cancelTarget) return

      this.cancelErrorMsg = ''
      this.cancelling = true

      try {
        const res = await api.put(
          `/api/order/cancel/${this.cancelTarget.id}`,
          { reason: this.cancelReason }
        )

        const data = res.data

        if (data.code === 200 || data.code === 0) {
          // 取消成功，关闭弹窗并刷新列表
          this.closeCancelDialog()
          this.fetchOrders()
        } else {
          this.cancelErrorMsg = data.message || data.msg || '取消订单失败，请稍后重试'
        }
      } catch (err) {
        if (err.response && err.response.data) {
          this.cancelErrorMsg = err.response.data.message || err.response.data.msg || '取消订单失败'
        } else {
          this.cancelErrorMsg = '网络异常，请检查网络连接'
        }
      } finally {
        this.cancelling = false
      }
    },

    // ==================== 顾客确认订单 ====================

    /**
     * 顾客确认订单
     * 将"待确认"订单确认为"已确认"，确认后等待商家安排制作
     *
     * @param {Object} order — 要确认的订单对象
     */
    async confirmOrder(order) {
      if (!order || this.confirmingOrderId) return

      this.confirmingOrderId = order.id
      try {
        const res = await api.put(`/api/order/customer/confirm/${order.id}`)
        const data = res.data

        if (data.code === 200 || data.code === 0) {
          // 确认成功，刷新列表（订单进入"已确认"状态）
          this.fetchOrders()
        } else {
          alert(data.message || data.msg || '确认订单失败，请稍后重试')
        }
      } catch (err) {
        if (err.response && err.response.data) {
          alert(err.response.data.message || err.response.data.msg || '确认订单失败')
        } else {
          alert('网络异常，请检查网络连接')
        }
      } finally {
        this.confirmingOrderId = null
      }
    },

    // ==================== 辅助/格式化方法 ====================

    /**
     * 获取订单状态的中文标签
     *
     * @param {string} status — 订单状态码
     * @returns {string}      — 中文状态标签
     */
    getStatusLabel(status) {
      return STATUS_LABELS[status] || status || '未知'
    },

    /**
     * 获取订单状态对应的徽章样式类名
     *
     * @param {string} status — 订单状态码
     * @returns {string}      — CSS 类名
     */
    getStatusBadgeClass(status) {
      return STATUS_BADGE_CLASS[status] || 'badge-info'
    },

    /**
     * 判断当前订单状态是否允许取消
     * 仅"待确认"和"已确认"状态可取消
     *
     * @param {string} status — 订单状态码
     * @returns {boolean}
     */
    canCancel(status) {
      return status === 'PENDING_CONFIRM' || status === 'CONFIRMED'
    },

    /**
     * 获取用餐时段的中文标签
     *
     * @param {string} dineTime — 时段代码（LUNCH / DINNER）
     * @returns {string}        — 中文标签
     */
    getDineTimeLabel(dineTime) {
      return DINE_TIME_LABELS[dineTime] || dineTime || ''
    },

    /**
     * 获取桌型的中文标签
     *
     * @param {string} tableType — 桌型代码
     * @returns {string}         — 中文标签
     */
    getTableTypeLabel(tableType) {
      return TABLE_TYPE_LABELS[tableType] || tableType || ''
    },

    /**
     * 格式化日期时间为可读字符串
     *
     * @param {string|number} dateStr — 日期时间字符串或时间戳
     * @returns {string}              — 格式化后的日期时间
     */
    formatDate(dateStr) {
      if (!dateStr) return ''
      const d = new Date(dateStr)
      // 检查是否为有效日期
      if (isNaN(d.getTime())) return String(dateStr)

      const year = d.getFullYear()
      const month = String(d.getMonth() + 1).padStart(2, '0')
      const day = String(d.getDate()).padStart(2, '0')
      const hour = String(d.getHours()).padStart(2, '0')
      const min = String(d.getMinutes()).padStart(2, '0')

      return `${year}-${month}-${day} ${hour}:${min}`
    }
  }
}
</script>

<style scoped>
/* ========== 状态筛选标签栏 ========== */
.status-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 20px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--border);
}

.status-tab {
  padding: 6px 18px;
  border-radius: 20px;
  font-size: 14px;
  cursor: pointer;
  background-color: #f0f0f0;
  color: var(--text-light);
  transition: all 0.2s;
  user-select: none;
  white-space: nowrap;
}

.status-tab:hover {
  background-color: #e0e0e0;
}

/* 当前选中的状态标签：绿色主题 */
.status-tab.active {
  background-color: var(--primary);
  color: var(--white);
}

/* ========== 空状态加强 ========== */
.empty-hint {
  font-size: 14px;
  color: var(--text-light);
  margin-top: 4px;
}

/* ========== 订单卡片 ========== */
.order-card {
  padding: 16px 20px;
  margin-bottom: 14px;
}

/* ========== 订单头部 ========== */
.order-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--border);
}

.order-header-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.order-number {
  font-size: 14px;
  font-weight: 600;
  color: var(--text);
}

.order-time {
  font-size: 13px;
  color: var(--text-light);
}

/* ========== 用餐信息行 ========== */
.order-dine-info {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  margin-bottom: 12px;
  font-size: 13px;
  color: var(--text-light);
}

/* ========== 菜品明细行 ========== */
.order-items {
  margin-bottom: 12px;
  padding: 10px 0;
  border-top: 1px dashed var(--border);
  border-bottom: 1px dashed var(--border);
}

.order-item-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 4px 0;
  font-size: 14px;
}

.order-item-name {
  color: var(--text);
}

.order-item-qty {
  color: var(--text-light);
  font-size: 12px;
  margin-left: 6px;
}

.order-item-price {
  color: var(--text);
  font-weight: 500;
}

/* ========== 订单底部：金额 + 操作 ========== */
.order-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.order-total {
  font-size: 14px;
  color: var(--text);
}

.total-price {
  font-size: 20px;
  color: var(--danger);
  margin-left: 4px;
}

.order-actions {
  display: flex;
  gap: 8px;
}

.detail-toggle-btn {
  background-color: #f0f0f0;
  color: var(--text);
  border: 1px solid var(--border);
}

.detail-toggle-btn:hover {
  border-color: var(--primary);
  color: var(--primary);
}

/* ========== 订单详情展开区 ========== */
.order-detail-expanded {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 2px solid var(--border);
}

.detail-section {
  font-size: 14px;
}

.detail-title {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 12px;
  color: var(--text);
}

/* 详情网格布局：两列 */
.detail-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
  margin-bottom: 12px;
}

/* 移动端一列 */
@media (max-width: 640px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }
}

.detail-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.detail-label {
  color: var(--text-light);
  font-size: 13px;
  flex-shrink: 0;
}

.detail-value {
  color: var(--text);
  font-size: 14px;
  word-break: break-all;
}

/* 备注区域 */
.detail-remark {
  margin: 12px 0;
  padding: 8px 12px;
  background-color: #fafafa;
  border-radius: 6px;
  border-left: 3px solid var(--primary);
}

/* 菜品明细表格容器 */
.detail-items-table {
  margin-top: 16px;
}

/* 取消原因 */
.cancel-reason {
  margin-top: 12px;
  padding: 8px 12px;
  background-color: #fff3e0;
  border-radius: 6px;
  border-left: 3px solid var(--warning);
}

/* ========== 分页 ========== */
.pagination {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  margin-top: 28px;
  padding-top: 20px;
  border-top: 1px solid var(--border);
}

.page-btn {
  background-color: var(--white);
  border: 1px solid var(--border);
  color: var(--text);
  min-width: 72px;
}

.page-btn:hover:not(:disabled) {
  border-color: var(--primary);
  color: var(--primary);
}

.page-btn:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.page-info {
  font-size: 14px;
  color: var(--text-light);
}

/* ========== 取消订单弹窗 ========== */
.modal-overlay {
  position: fixed;
  inset: 0;
  background-color: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
  padding: 20px;
}

.cancel-dialog {
  max-width: 420px;
  width: 100%;
}

.dialog-title {
  font-size: 20px;
  font-weight: 700;
  margin-bottom: 12px;
  text-align: center;
}

/* 警告文字 */
.cancel-warning {
  font-size: 14px;
  margin-bottom: 6px;
  text-align: center;
}

.cancel-note {
  font-size: 13px;
  color: #999;
  text-align: center;
  margin-bottom: 16px;
}

/* 取消原因选项组 */
.reason-options {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.reason-option {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  border: 1px solid var(--border);
  border-radius: 8px;
  font-size: 14px;
  color: var(--text);
  cursor: pointer;
  transition: all 0.2s;
}

.reason-option:hover {
  border-color: var(--primary);
}

/* 选中的原因选项高亮 */
.reason-option.selected {
  border-color: var(--primary);
  background-color: #f1f8e9;
  color: var(--primary);
  font-weight: 600;
}

.reason-option input[type="radio"] {
  width: auto;
  margin: 0;
  accent-color: var(--primary);
}

/* 错误提示 */
.alert {
  padding: 10px 14px;
  border-radius: 6px;
  font-size: 13px;
  margin-bottom: 16px;
  line-height: 1.5;
}

.alert-error {
  background-color: #ffebee;
  color: #c62828;
  border: 1px solid #ffcdd2;
}

/* 弹窗按钮区 */
.dialog-actions {
  display: flex;
  gap: 12px;
  margin-top: 8px;
}

.dialog-actions .btn {
  flex: 1;
}

.cancel-btn {
  background-color: #f0f0f0;
  color: var(--text);
}

.cancel-btn:hover {
  background-color: #e0e0e0;
}
</style>
