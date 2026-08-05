<!--
  Menu.vue — 农家乐订餐管理系统 菜品菜单页面（顾客端）

  本组件提供菜品浏览和选购功能，包括：
  1. 分类筛选标签（全部 + 动态加载的分类列表）
  2. 菜品名称搜索栏
  3. 排序方式切换（默认、价格升降、销量）
  4. 响应式网格布局的菜品卡片（3/2/1 列自适应）
  5. 菜品详情弹窗（点击卡片查看大图和完整信息）
  6. 加入购物车（内联表单：数量加减 + 备注）
  7. 未登录用户提示登录后再操作
  8. 分页加载
  9. 数据加载中的 loading 占位
-->
<template>
  <div class="container">
    <!-- ========== 页面标题栏 ========== -->
    <div class="page-header">
      <h2>菜品菜单</h2>
    </div>

    <!-- ========== 顶部工具栏：搜索、排序 ========== -->
    <div class="toolbar">
      <!-- 搜索框 -->
      <div class="search-box">
        <input
          v-model="searchKeyword"
          type="text"
          placeholder="搜索菜品名称..."
          @input="onSearchInput"
        />
        <span class="search-icon">🔍</span>
      </div>

      <!-- 排序下拉框 -->
      <select v-model="sortType" class="sort-select" @change="fetchDishes">
        <option value="default">默认排序</option>
        <option value="price_asc">价格升序</option>
        <option value="price_desc">价格降序</option>
        <option value="sales">销量排序</option>
      </select>
    </div>

    <!-- ========== 分类筛选标签 ========== -->
    <div class="category-tabs">
      <span
        class="category-tab"
        :class="{ active: activeCategory === '' }"
        @click="switchCategory('')"
      >全部</span>
      <span
        v-for="cat in categories"
        :key="cat.id"
        class="category-tab"
        :class="{ active: activeCategory === cat.id }"
        @click="switchCategory(cat.id)"
      >{{ cat.name }}</span>
    </div>

    <!-- ========== 加载中状态 ========== -->
    <div v-if="loading" class="loading">加载中，请稍候...</div>

    <!-- ========== 菜品网格 ========== -->
    <div v-if="!loading" class="dish-grid">
      <!-- 没有数据时的空状态 -->
      <div v-if="dishes.length === 0" class="empty-state">
        暂无菜品，换个分类或搜索词试试吧~
      </div>

      <!-- 菜品卡片 -->
      <div
        v-for="dish in dishes"
        :key="dish.id"
        class="dish-card card"
        @click="openDetail(dish)"
      >
        <!-- 菜品图片：有图用图，无图显示渐变色占位 -->
        <div class="dish-image">
          <img
            v-if="dish.image"
            :src="dish.image"
            :alt="dish.name"
            class="dish-img"
          />
          <div v-else class="dish-placeholder">
            {{ dish.name.charAt(0) }}
          </div>

          <!-- 时令标签（左上角） -->
          <span v-if="dish.isSeasonal" class="seasonal-badge">时令</span>
        </div>

        <!-- 菜品信息 -->
        <div class="dish-info">
          <!-- 名称 + 分类标签 -->
          <div class="dish-name-row">
            <span class="dish-name">{{ dish.name }}</span>
            <span class="badge badge-info category-badge">{{ dish.categoryName || '未分类' }}</span>
          </div>

          <!-- 描述文字（截断两行） -->
          <p v-if="dish.description" class="dish-desc">{{ dish.description }}</p>
          <p v-else class="dish-desc dish-desc-empty">暂无描述</p>

          <!-- 辣度 + 销量 -->
          <div class="dish-meta">
            <!-- 辣度：用 🌶️ 数量表示 -->
            <span v-if="dish.spicyLevel > 0" class="spicy-indicator">
              <span v-for="n in dish.spicyLevel" :key="n">🌶️</span>
            </span>
            <span v-else class="spicy-indicator spicy-none">不辣</span>

            <!-- 销量 -->
            <span class="sales-count">已售 {{ dish.salesCount || 0 }}</span>
          </div>

          <!-- 价格（大号红色） + 加入购物车按钮 -->
          <div class="dish-bottom">
            <span class="dish-price">&yen;{{ dish.price }}</span>
            <button
              v-if="isCustomer"
              class="btn btn-primary btn-sm add-cart-btn"
              @click.stop="toggleAddToCart(dish)"
            >
              加入购物车
            </button>
            <span v-else-if="!isLoggedIn" class="login-hint" @click.stop="goToLogin">
              请先登录
            </span>
          </div>

          <!-- ========== 内联加入购物车表单 ========== -->
          <div v-if="activeAddDishId === dish.id" class="add-to-cart-form" @click.stop>
            <div class="quantity-row">
              <label>数量：</label>
              <button class="qty-btn" @click="decreaseQty">−</button>
              <span class="qty-value">{{ addToCartQty }}</span>
              <button class="qty-btn" @click="increaseQty">+</button>
            </div>
            <textarea
              v-model="addToCartRemark"
              class="remark-input"
              placeholder="备注（如：少放辣、不要香菜）"
              rows="2"
            ></textarea>
            <div class="form-actions">
              <button class="btn btn-primary btn-sm" @click="confirmAddToCart(dish)">
                确认添加
              </button>
              <button class="btn btn-sm cancel-btn" @click="cancelAddToCart">
                取消
              </button>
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

    <!-- ========== Toast 提示 ========== -->
    <transition name="toast-fade">
      <div v-if="toastMsg" class="toast">{{ toastMsg }}</div>
    </transition>

    <!-- ========== 菜品详情弹窗 ========== -->
    <div v-if="detailDish" class="modal-overlay" @click="closeDetail">
      <div class="modal-content card" @click.stop>
        <!-- 弹窗头部：图片 -->
        <div class="modal-image">
          <img
            v-if="detailDish.image"
            :src="detailDish.image"
            :alt="detailDish.name"
          />
          <div v-else class="dish-placeholder large">
            {{ detailDish.name.charAt(0) }}
          </div>
        </div>

        <!-- 弹窗正文 -->
        <div class="modal-body">
          <h3 class="modal-dish-name">{{ detailDish.name }}</h3>
          <span class="badge badge-info">{{ detailDish.categoryName || '未分类' }}</span>

          <!-- 辣度 -->
          <p v-if="detailDish.spicyLevel > 0" class="modal-spicy">
            辣度：<span v-for="n in detailDish.spicyLevel" :key="n">🌶️</span>
          </p>

          <!-- 时令标签 -->
          <p v-if="detailDish.isSeasonal" class="modal-seasonal">🍃 时令菜品</p>

          <!-- 描述 -->
          <p class="modal-desc">{{ detailDish.description || '暂无描述' }}</p>

          <!-- 价格和销量 -->
          <div class="modal-bottom">
            <span class="dish-price">&yen;{{ detailDish.price }}</span>
            <span class="sales-count">已售 {{ detailDish.salesCount || 0 }}</span>
          </div>

          <!-- 关闭按钮 -->
          <button class="btn btn-block modal-close-btn" @click="closeDetail">关闭</button>
        </div>
      </div>
    </div>

    <!-- ========== 底部悬浮结算栏（仅顾客且有已选菜品时显示） ========== -->
    <div v-if="isCustomer && cartTotalCount > 0" class="cart-bar">
      <div class="cart-bar-inner">
        <span class="cart-bar-info">
          🛒 已选 <strong>{{ cartTotalCount }}</strong> 件
        </span>
        <span class="cart-bar-amount">
          合计：<strong>&yen;{{ cartTotalAmount.toFixed(2) }}</strong>
        </span>
        <button class="btn btn-primary cart-bar-btn" @click="openCheckout">去结算</button>
      </div>
    </div>

    <!-- ========== 结算弹窗（确认菜品 + 填写就餐信息） ========== -->
    <div v-if="showCheckout" class="modal-overlay" @click="closeCheckout">
      <div class="modal-content card checkout-dialog" @click.stop>
        <h3 class="checkout-title">确认订单</h3>

        <!-- 已选菜品清单 -->
        <div class="checkout-items">
          <div v-for="item in cartItems" :key="item.dishId" class="checkout-item">
            <span class="checkout-item-name">{{ item.name }}</span>
            <span class="checkout-item-qty">x{{ item.quantity }}</span>
            <span class="checkout-item-sub">&yen;{{ item.subtotal }}</span>
            <button class="checkout-item-del" @click="removeCartItem(item.dishId)">移除</button>
          </div>
          <div v-if="cartItems.length === 0" class="checkout-empty">
            暂无已选菜品，请先挑选菜品
          </div>
        </div>

        <!-- 用餐日期 -->
        <div class="form-group">
          <label>用餐日期</label>
          <input v-model="orderForm.dineDate" type="date" :min="todayStr" />
        </div>

        <!-- 用餐时段 -->
        <div class="form-group">
          <label>用餐时段</label>
          <div class="radio-group">
            <label class="radio-item">
              <input type="radio" v-model="orderForm.dineTime" value="LUNCH" /> 午餐
            </label>
            <label class="radio-item">
              <input type="radio" v-model="orderForm.dineTime" value="DINNER" /> 晚餐
            </label>
          </div>
        </div>

        <!-- 用餐人数 -->
        <div class="form-group">
          <label>用餐人数</label>
          <input
            v-model.number="orderForm.guestCount"
            type="number"
            min="1"
            max="99"
            placeholder="请输入用餐人数"
          />
        </div>

        <!-- 桌型偏好 -->
        <div class="form-group">
          <label>桌型偏好</label>
          <select v-model="orderForm.tableType">
            <option value="HALL">大厅</option>
            <option value="PRIVATE_ROOM">包间</option>
            <option value="OUTDOOR">户外</option>
          </select>
        </div>

        <!-- 联系人 -->
        <div class="form-group">
          <label>联系人</label>
          <input v-model="orderForm.contactName" type="text" placeholder="请输入联系人姓名" />
        </div>

        <!-- 联系电话 -->
        <div class="form-group">
          <label>联系电话</label>
          <input
            v-model="orderForm.contactPhone"
            type="text"
            maxlength="11"
            placeholder="请输入11位手机号"
          />
        </div>

        <!-- 订单备注 -->
        <div class="form-group">
          <label>订单备注</label>
          <textarea
            v-model="orderForm.remark"
            rows="2"
            placeholder="如：有小孩需要宝宝椅、靠窗位置等"
          ></textarea>
        </div>

        <!-- 错误提示 -->
        <div v-if="orderErrorMsg" class="alert-error">{{ orderErrorMsg }}</div>

        <!-- 操作按钮 -->
        <div class="checkout-actions">
          <button
            class="btn btn-primary"
            :disabled="submitting || cartItems.length === 0"
            @click="submitOrder"
          >
            {{ submitting ? '提交中...' : `提交订单（¥${cartTotalAmount.toFixed(2)}）` }}
          </button>
          <button class="btn checkout-cancel-btn" @click="closeCheckout">再逛逛</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
// 导入 Axios 实例
import api from '@/api/index.js'

export default {
  name: 'Menu',

  // ==================== 组件数据 ====================
  data() {
    return {
      /** 是否正在加载数据 */
      loading: false,

      /** 菜品列表 */
      dishes: [],

      /** 分类列表 */
      categories: [],

      /** 当前选中的分类 ID（空字符串表示"全部"） */
      activeCategory: '',

      /** 搜索关键词 */
      searchKeyword: '',

      /** 搜索防抖定时器 */
      searchTimer: null,

      /** 排序方式：default | price_asc | price_desc | sales */
      sortType: 'default',

      /** 当前页码 */
      currentPage: 1,

      /** 每页条数 */
      pageSize: 12,

      /** 总页数 */
      totalPages: 0,

      /** 总条数 */
      total: 0,

      /** Toast 提示信息 */
      toastMsg: '',

      /** Toast 定时器 */
      toastTimer: null,

      /** 当前正在操作的加入购物车菜品 ID */
      activeAddDishId: null,

      /** 加入购物车数量 */
      addToCartQty: 1,

      /** 加入购物车备注 */
      addToCartRemark: '',

      /** 详情弹窗中显示的菜品 */
      detailDish: null,

      // ---- 已选菜品与结算（原购物车功能整合） ----

      /** 已选菜品列表（后端购物车数据，作为下单前的暂存） */
      cartItems: [],

      /** 已选菜品总件数 */
      cartTotalCount: 0,

      /** 已选菜品总金额 */
      cartTotalAmount: 0,

      /** 是否显示结算弹窗 */
      showCheckout: false,

      /** 是否正在提交订单 */
      submitting: false,

      /** 订单提交错误信息 */
      orderErrorMsg: '',

      /** 订单表单数据 */
      orderForm: {
        dineDate: '',
        dineTime: 'LUNCH',
        guestCount: 1,
        tableType: 'HALL',
        contactName: '',
        contactPhone: '',
        remark: ''
      }
    }
  },

  // ==================== 计算属性 ====================
  computed: {
    /**
     * 是否已登录（检查 localStorage 中的 token）
     *
     * @returns {boolean}
     */
    isLoggedIn() {
      return !!localStorage.getItem('token')
    },

    /**
     * 是否为顾客角色（仅顾客可加入购物车/下单）
     * 员工和管理员可以浏览菜单，但不显示加购按钮
     *
     * @returns {boolean}
     */
    isCustomer() {
      try {
        const info = JSON.parse(localStorage.getItem('userInfo') || '{}')
        return info.role === 'CUSTOMER'
      } catch (e) {
        return false
      }
    },

    /**
     * 今天的日期字符串（YYYY-MM-DD），用于用餐日期的最小值限制
     *
     * @returns {string}
     */
    todayStr() {
      const d = new Date()
      const year = d.getFullYear()
      const month = String(d.getMonth() + 1).padStart(2, '0')
      const day = String(d.getDate()).padStart(2, '0')
      return `${year}-${month}-${day}`
    }
  },

  // ==================== 生命周期 ====================
  mounted() {
    // 页面加载时获取分类列表和菜品列表
    this.fetchCategories()
    this.fetchDishes()
    // 顾客登录时同步已选菜品（用于底部结算栏显示）
    if (this.isCustomer) {
      this.fetchCartSummary()
    }
  },

  // ==================== 方法 ====================
  methods: {
    // ==================== 数据获取 ====================

    /**
     * 菜品字段归一化
     * 兼容后端可能返回 snake_case 字段名（category_name、sales_count 等）的情况，
     * 统一映射为前端使用的 camelCase 字段
     *
     * @param {Object} d — 后端返回的菜品对象
     * @returns {Object} — 归一化后的菜品对象
     */
    normalizeDish(d) {
      if (!d || typeof d !== 'object') return d
      return {
        ...d,
        categoryId: d.categoryId !== undefined ? d.categoryId : d.category_id,
        categoryName: d.categoryName || d.category_name || '',
        spicyLevel: d.spicyLevel !== undefined ? d.spicyLevel : (d.spicy_level || 0),
        servingSize: d.servingSize || d.serving_size || '',
        isSeasonal: d.isSeasonal !== undefined ? d.isSeasonal : (d.is_seasonal || 0),
        seasonalNote: d.seasonalNote || d.seasonal_note || '',
        salesCount: d.salesCount !== undefined ? d.salesCount : (d.sales_count || 0),
        createTime: d.createTime || d.create_time || ''
      }
    },

    /**
     * 获取分类列表
     * 显示在顶部分类筛选标签中
     */
    async fetchCategories() {
      try {
        const res = await api.get('/api/dish/category/list')
        const data = res.data
        // 兼容不同后端返回结构
        if (data.code === 200 || data.code === 0) {
          this.categories = data.data || []
        } else if (Array.isArray(data)) {
          this.categories = data
        } else {
          this.categories = data.data || data.list || []
        }
      } catch (err) {
        console.error('获取分类列表失败：', err)
        this.categories = []
      }
    },

    /**
     * 获取菜品列表
     * 根据当前分类、搜索关键词、排序方式和页码请求数据
     */
    async fetchDishes() {
      this.loading = true

      // 构建请求参数
      const params = {
        page: this.currentPage,
        pageSize: this.pageSize,
        status: 1 // 仅获取上架菜品
      }

      // 分类筛选
      if (this.activeCategory) {
        params.categoryId = this.activeCategory
      }

      // 关键词搜索（后端参数名为 name）
      if (this.searchKeyword.trim()) {
        params.name = this.searchKeyword.trim()
      }

      // 排序（后端参数：price_asc / price_desc / sales_desc）
      if (this.sortType === 'price_asc' || this.sortType === 'price_desc') {
        params.sortBy = this.sortType
      } else if (this.sortType === 'sales') {
        params.sortBy = 'sales_desc'
      }

      try {
        const res = await api.get('/api/dish/list', { params })
        const data = res.data

        if (data.code === 200 || data.code === 0) {
          const payload = data.data
          let list = []
          // 兼容不同的分页返回结构
          if (payload && payload.records) {
            // MyBatis-Plus 分页格式
            list = payload.records
            this.total = payload.total
            this.totalPages = payload.pages || Math.ceil(payload.total / this.pageSize)
          } else if (payload && payload.list) {
            list = payload.list
            this.total = payload.total
            this.totalPages = payload.pages || Math.ceil(payload.total / this.pageSize)
          } else if (Array.isArray(payload)) {
            list = payload
            this.total = payload.length
            this.totalPages = 1
          } else {
            list = []
            this.total = 0
            this.totalPages = 0
          }
          // 字段名归一化（兼容后端返回 snake_case 的情况）
          this.dishes = list.map(this.normalizeDish)
        } else {
          this.dishes = []
          this.total = 0
          this.totalPages = 0
        }
      } catch (err) {
        console.error('获取菜品列表失败：', err)
        this.dishes = []
        this.total = 0
        this.totalPages = 0
      } finally {
        this.loading = false
      }
    },

    // ==================== 分类切换 ====================

    /**
     * 切换选中分类并重新加载菜品
     *
     * @param {string|number} categoryId — 分类 ID，空字符串表示"全部"
     */
    switchCategory(categoryId) {
      if (this.activeCategory === categoryId) return
      this.activeCategory = categoryId
      this.currentPage = 1
      this.fetchDishes()
    },

    // ==================== 搜索 ====================

    /**
     * 搜索框输入事件处理（带防抖）
     * 用户停止输入 400ms 后再触发搜索
     */
    onSearchInput() {
      if (this.searchTimer) {
        clearTimeout(this.searchTimer)
      }
      this.searchTimer = setTimeout(() => {
        this.currentPage = 1
        this.fetchDishes()
      }, 400)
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
      this.fetchDishes()

      // 滚动到页面顶部
      window.scrollTo({ top: 0, behavior: 'smooth' })
    },

    // ==================== 菜品详情弹窗 ====================

    /**
     * 打开菜品详情弹窗
     *
     * @param {Object} dish — 菜品对象
     */
    openDetail(dish) {
      // 如果正在操作加入购物车，忽略点击（防止误触）
      if (this.activeAddDishId) return
      this.detailDish = dish
    },

    /**
     * 关闭菜品详情弹窗
     */
    closeDetail() {
      this.detailDish = null
    },

    // ==================== 加入购物车 ====================

    /**
     * 展开/切换某个菜品的加入购物车内联表单
     * 点击同一个菜品则关闭，点击不同菜品则切换
     *
     * @param {Object} dish — 菜品对象
     */
    toggleAddToCart(dish) {
      if (this.activeAddDishId === dish.id) {
        // 同一个菜品，关闭表单
        this.cancelAddToCart()
      } else {
        // 打开该菜品的表单
        this.activeAddDishId = dish.id
        this.addToCartQty = 1
        this.addToCartRemark = ''
      }
    },

    /**
     * 增加选购数量
     */
    increaseQty() {
      if (this.addToCartQty < 99) {
        this.addToCartQty++
      }
    },

    /**
     * 减少选购数量（最少 1）
     */
    decreaseQty() {
      if (this.addToCartQty > 1) {
        this.addToCartQty--
      }
    },

    /**
     * 确认加入购物车
     * 调用后端接口，成功后显示 Toast
     *
     * @param {Object} dish — 菜品对象
     */
    async confirmAddToCart(dish) {
      try {
        const res = await api.post('/api/cart/add', {
          dishId: dish.id,
          quantity: this.addToCartQty,
          remark: this.addToCartRemark.trim() || ''
        })

        const data = res.data

        if (data.code === 200 || data.code === 0) {
          // 添加成功
          this.showToast('已加入订单，点击底部"去结算"提交')
          this.cancelAddToCart()
          // 刷新底部结算栏数据
          this.fetchCartSummary()
        } else {
          this.showToast(data.message || data.msg || '添加失败，请稍后重试')
        }
      } catch (err) {
        if (err.response && err.response.data) {
          this.showToast(err.response.data.message || err.response.data.msg || '添加失败')
        } else {
          this.showToast('网络异常，请检查网络连接')
        }
      }
    },

    /**
     * 取消加入购物车操作，关闭内联表单
     */
    cancelAddToCart() {
      this.activeAddDishId = null
      this.addToCartQty = 1
      this.addToCartRemark = ''
    },

    // ==================== Toast 提示 ====================

    /**
     * 显示 Toast 提示信息（自动 2 秒后消失）
     *
     * @param {string} msg — 提示信息
     */
    showToast(msg) {
      this.toastMsg = msg
      if (this.toastTimer) {
        clearTimeout(this.toastTimer)
      }
      this.toastTimer = setTimeout(() => {
        this.toastMsg = ''
      }, 2000)
    },

    // ==================== 结算（原购物车功能整合） ====================

    /**
     * 获取已选菜品汇总（底部结算栏数据）
     * 后端购物车接口返回 { items: [...], totalCount, totalAmount }
     */
    async fetchCartSummary() {
      try {
        const res = await api.get('/api/cart/list')
        const data = res.data
        if ((data.code === 200 || data.code === 0) && data.data) {
          this.cartItems = data.data.items || []
          this.cartTotalCount = data.data.totalCount || 0
          this.cartTotalAmount = data.data.totalAmount || 0
        }
      } catch (err) {
        // 未登录或请求失败时静默处理（游客浏览不显示结算栏）
        this.cartItems = []
        this.cartTotalCount = 0
        this.cartTotalAmount = 0
      }
    },

    /**
     * 打开结算弹窗
     * 预填联系人和联系电话（来自登录用户信息）
     */
    openCheckout() {
      try {
        const info = JSON.parse(localStorage.getItem('userInfo') || '{}')
        this.orderForm.contactName = this.orderForm.contactName || info.name || ''
        this.orderForm.contactPhone = this.orderForm.contactPhone || info.phone || ''
      } catch (e) {
        // 忽略解析错误
      }
      if (!this.orderForm.dineDate) {
        this.orderForm.dineDate = this.todayStr
      }
      this.orderErrorMsg = ''
      this.showCheckout = true
    },

    /**
     * 关闭结算弹窗
     */
    closeCheckout() {
      this.showCheckout = false
      this.orderErrorMsg = ''
    },

    /**
     * 从已选清单中移除某个菜品
     *
     * @param {number} dishId — 菜品 ID
     */
    async removeCartItem(dishId) {
      try {
        const res = await api.delete(`/api/cart/${dishId}`)
        const data = res.data
        if (data.code === 200 || data.code === 0) {
          await this.fetchCartSummary()
          // 清空后自动关闭弹窗
          if (this.cartItems.length === 0) {
            this.closeCheckout()
          }
        }
      } catch (err) {
        console.error('移除菜品失败：', err)
      }
    },

    /**
     * 验证订单表单
     *
     * @returns {boolean}
     */
    validateOrderForm() {
      if (!this.orderForm.dineDate) {
        this.orderErrorMsg = '请选择用餐日期'
        return false
      }
      if (!this.orderForm.guestCount || this.orderForm.guestCount < 1 || this.orderForm.guestCount > 99) {
        this.orderErrorMsg = '请输入正确的用餐人数（1-99）'
        return false
      }
      if (!this.orderForm.tableType) {
        this.orderErrorMsg = '请选择桌型偏好'
        return false
      }
      if (!this.orderForm.contactName.trim()) {
        this.orderErrorMsg = '请输入联系人姓名'
        return false
      }
      if (!/^\d{11}$/.test(this.orderForm.contactPhone.trim())) {
        this.orderErrorMsg = '请输入正确的11位联系电话'
        return false
      }
      return true
    },

    /**
     * 提交订单
     * 成功后跳转到"我的订单"（订单初始状态为"待确认"）
     */
    async submitOrder() {
      this.orderErrorMsg = ''
      if (!this.validateOrderForm()) return

      this.submitting = true
      try {
        const res = await api.post('/api/order', {
          dineDate: this.orderForm.dineDate,
          dineTime: this.orderForm.dineTime,
          guestCount: this.orderForm.guestCount,
          tableType: this.orderForm.tableType,
          contactName: this.orderForm.contactName.trim(),
          contactPhone: this.orderForm.contactPhone.trim(),
          remark: this.orderForm.remark.trim()
        })

        const data = res.data
        if (data.code === 200 || data.code === 0) {
          this.showCheckout = false
          this.showToast('下单成功，请在"我的订单"中查看')
          // 下单后后端自动清空已选清单
          this.cartItems = []
          this.cartTotalCount = 0
          this.cartTotalAmount = 0
          // 跳转到我的订单页
          this.$router.push('/orders')
        } else {
          this.orderErrorMsg = data.message || data.msg || '订单提交失败，请稍后重试'
        }
      } catch (err) {
        if (err.response && err.response.data) {
          this.orderErrorMsg = err.response.data.message || err.response.data.msg || '订单提交失败'
        } else {
          this.orderErrorMsg = '网络异常，请检查网络连接'
        }
      } finally {
        this.submitting = false
      }
    },

    // ==================== 跳转登录 ====================

    /**
     * 未登录用户跳转到登录页面
     */
    goToLogin() {
      this.$router.push('/login')
    }
  }
}
</script>

<style scoped>
/* ========== 顶部工具栏 ========== */
.toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
  align-items: center;
}

/* 搜索框容器 */
.search-box {
  flex: 1;
  position: relative;
}

.search-box input {
  width: 100%;
  padding: 10px 14px 10px 40px;
  border: 1px solid var(--border);
  border-radius: 8px;
  font-size: 14px;
  outline: none;
  transition: border-color 0.3s;
}

.search-box input:focus {
  border-color: var(--primary);
}

/* 搜索图标 */
.search-icon {
  position: absolute;
  left: 12px;
  top: 50%;
  transform: translateY(-50%);
  font-size: 16px;
  pointer-events: none;
}

/* 排序下拉框 */
.sort-select {
  padding: 10px 12px;
  border: 1px solid var(--border);
  border-radius: 8px;
  font-size: 14px;
  outline: none;
  background-color: var(--white);
  cursor: pointer;
  min-width: 120px;
}

.sort-select:focus {
  border-color: var(--primary);
}

/* ========== 分类筛选标签 ========== */
.category-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 20px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--border);
}

.category-tab {
  padding: 6px 16px;
  border-radius: 20px;
  font-size: 14px;
  cursor: pointer;
  background-color: #f0f0f0;
  color: var(--text-light);
  transition: all 0.2s;
  user-select: none;
  white-space: nowrap;
}

.category-tab:hover {
  background-color: #e0e0e0;
}

/* 当前选中的分类标签：绿色主题 */
.category-tab.active {
  background-color: var(--primary);
  color: var(--white);
}

/* ========== 菜品网格布局 ========== */
.dish-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}

/* 平板：两列 */
@media (max-width: 1024px) {
  .dish-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

/* 手机：一列 */
@media (max-width: 640px) {
  .dish-grid {
    grid-template-columns: 1fr;
  }
}

/* ========== 菜品卡片 ========== */
.dish-card {
  padding: 0;
  overflow: hidden;
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
}

.dish-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
}

/* ========== 菜品图片区域 ========== */
.dish-image {
  position: relative;
  width: 100%;
  height: 180px;
  overflow: hidden;
}

.dish-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

/* 无图片时的渐变色占位 */
.dish-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 48px;
  font-weight: 700;
  color: var(--white);
  background: linear-gradient(135deg, #81c784, #4caf50, #388e3c);
}

/* 时令标签 */
.seasonal-badge {
  position: absolute;
  top: 10px;
  left: 10px;
  padding: 3px 10px;
  background-color: #ff9800;
  color: #fff;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 600;
}

/* ========== 菜品信息区域 ========== */
.dish-info {
  padding: 14px;
}

/* 名称行：名称 + 分类标签 */
.dish-name-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.dish-name {
  font-size: 16px;
  font-weight: 600;
  color: var(--text);
}

.category-badge {
  flex-shrink: 0;
}

/* 描述文字（截断两行） */
.dish-desc {
  font-size: 13px;
  color: var(--text-light);
  line-height: 1.5;
  margin-bottom: 8px;
  /* 两行截断 */
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  text-overflow: ellipsis;
}

.dish-desc-empty {
  font-style: italic;
  opacity: 0.6;
}

/* 辣度和销量行 */
.dish-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
  font-size: 12px;
}

.spicy-indicator {
  color: #e65100;
}

.spicy-none {
  color: #9e9e9e;
}

.sales-count {
  color: var(--text-light);
}

/* 底部行：价格 + 按钮 */
.dish-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.dish-price {
  font-size: 22px;
  font-weight: 700;
  color: var(--danger);
}

.add-cart-btn {
  flex-shrink: 0;
}

/* 未登录提示 */
.login-hint {
  font-size: 13px;
  color: var(--primary);
  cursor: pointer;
  text-decoration: underline;
}

/* ========== 内联加入购物车表单 ========== */
.add-to-cart-form {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid var(--border);
}

/* 数量选择行 */
.quantity-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
  font-size: 14px;
}

/* 数量加减按钮 */
.qty-btn {
  width: 30px;
  height: 30px;
  border: 1px solid var(--border);
  border-radius: 4px;
  background-color: var(--white);
  cursor: pointer;
  font-size: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background-color 0.2s;
}

.qty-btn:hover {
  background-color: #f0f0f0;
}

.qty-value {
  min-width: 30px;
  text-align: center;
  font-weight: 600;
}

/* 备注输入框 */
.remark-input {
  width: 100%;
  padding: 8px 10px;
  border: 1px solid var(--border);
  border-radius: 6px;
  font-size: 13px;
  resize: none;
  outline: none;
  margin-bottom: 10px;
}

.remark-input:focus {
  border-color: var(--primary);
}

/* 表单底部按钮 */
.form-actions {
  display: flex;
  gap: 8px;
}

.cancel-btn {
  background-color: #f0f0f0;
  color: var(--text-light);
}

.cancel-btn:hover {
  background-color: #e0e0e0;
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

/* ========== Toast 提示 ========== */
.toast {
  position: fixed;
  top: 80px;
  left: 50%;
  transform: translateX(-50%);
  background-color: rgba(0, 0, 0, 0.78);
  color: #fff;
  padding: 10px 28px;
  border-radius: 24px;
  font-size: 14px;
  z-index: 9999;
  pointer-events: none;
}

/* Toast 淡入淡出动画 */
.toast-fade-enter-active,
.toast-fade-leave-active {
  transition: opacity 0.3s, transform 0.3s;
}

.toast-fade-enter-from,
.toast-fade-leave-to {
  opacity: 0;
  transform: translateX(-50%) translateY(-10px);
}

/* ========== 详情弹窗遮罩 ========== */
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

/* 弹窗卡片 */
.modal-content {
  max-width: 520px;
  width: 100%;
  max-height: 85vh;
  overflow-y: auto;
  padding: 0;
  border-radius: 12px;
}

/* 弹窗图片 */
.modal-image {
  width: 100%;
  height: 260px;
  overflow: hidden;
}

.modal-image img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

/* 详情弹窗中的大号占位图 */
.dish-placeholder.large {
  height: 260px;
  font-size: 72px;
}

/* 弹窗正文 */
.modal-body {
  padding: 20px;
}

.modal-dish-name {
  font-size: 22px;
  font-weight: 700;
  margin-bottom: 8px;
}

.modal-spicy {
  margin: 8px 0;
  font-size: 14px;
}

.modal-seasonal {
  color: #e65100;
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 8px;
}

.modal-desc {
  color: var(--text-light);
  font-size: 14px;
  line-height: 1.7;
  margin: 12px 0;
}

.modal-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 16px 0;
}

.modal-close-btn {
  margin-top: 8px;
  background-color: #f0f0f0;
  color: var(--text);
}

.modal-close-btn:hover {
  background-color: #e0e0e0;
}

/* ========== 底部悬浮结算栏 ========== */
.cart-bar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  background-color: var(--white);
  border-top: 1px solid var(--border);
  box-shadow: 0 -2px 12px rgba(0, 0, 0, 0.1);
  z-index: 900;
  padding: 0 20px;
}

.cart-bar-inner {
  max-width: 1200px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  gap: 20px;
  height: 60px;
}

.cart-bar-info {
  font-size: 14px;
  color: var(--text-light);
}

.cart-bar-info strong {
  color: var(--primary);
  font-size: 16px;
}

.cart-bar-amount {
  flex: 1;
  font-size: 14px;
  color: var(--text);
}

.cart-bar-amount strong {
  font-size: 20px;
  color: var(--danger);
}

.cart-bar-btn {
  padding: 10px 32px;
  font-size: 15px;
  border-radius: 24px;
}

/* ========== 结算弹窗 ========== */
.checkout-dialog {
  max-width: 520px;
  width: 100%;
  max-height: 85vh;
  overflow-y: auto;
  padding: 24px;
}

.checkout-title {
  font-size: 20px;
  font-weight: 700;
  text-align: center;
  margin-bottom: 16px;
}

/* 已选菜品清单 */
.checkout-items {
  border: 1px solid var(--border);
  border-radius: 8px;
  padding: 8px 14px;
  margin-bottom: 18px;
  max-height: 180px;
  overflow-y: auto;
  background-color: #fafafa;
}

.checkout-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 0;
  border-bottom: 1px dashed #eee;
  font-size: 13px;
}

.checkout-item:last-child {
  border-bottom: none;
}

.checkout-item-name {
  flex: 1;
  color: var(--text);
}

.checkout-item-qty {
  color: var(--primary);
  font-weight: 600;
}

.checkout-item-sub {
  color: var(--danger);
  font-weight: 600;
  min-width: 60px;
  text-align: right;
}

.checkout-item-del {
  border: none;
  background: none;
  color: var(--danger);
  font-size: 12px;
  cursor: pointer;
  padding: 2px 6px;
}

.checkout-item-del:hover {
  text-decoration: underline;
}

.checkout-empty {
  text-align: center;
  color: var(--text-light);
  padding: 20px 0;
  font-size: 13px;
}

/* 时段单选组 */
.radio-group {
  display: flex;
  gap: 20px;
}

.radio-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  cursor: pointer;
  font-weight: 400;
  color: var(--text);
}

.radio-item input[type="radio"] {
  width: auto;
  margin: 0;
  accent-color: var(--primary);
}

/* 错误提示 */
.alert-error {
  padding: 10px 14px;
  border-radius: 6px;
  font-size: 13px;
  margin-bottom: 14px;
  background-color: #ffebee;
  color: #c62828;
  border: 1px solid #ffcdd2;
}

/* 弹窗按钮区 */
.checkout-actions {
  display: flex;
  gap: 12px;
  margin-top: 8px;
}

.checkout-actions .btn {
  flex: 1;
}

.checkout-cancel-btn {
  background-color: #f0f0f0;
  color: var(--text);
}

.checkout-cancel-btn:hover {
  background-color: #e0e0e0;
}
</style>
