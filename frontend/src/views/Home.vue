<!--
  Home.vue — 农家乐订餐管理系统 首页（落地页）

  本组件是应用的入口页面，对所有用户（含未登录游客）开放，包括：
  1. Hero 横幅区：品牌标语 + 快捷入口按钮（浏览菜单 / 我的订单）
  2. 特色亮点区：展示农家乐的核心卖点
  3. 招牌热卖区：调用 /dish/list?sortBy=sales_desc 展示销量最高的 6 道菜品
  4. 时令推荐区：调用 /dish/list?isSeasonal=1 展示时令菜品
  5. 页脚：版权与联系信息
-->
<template>
  <div class="home-page">
    <!-- ========== Hero 横幅区 ========== -->
    <section class="hero">
      <div class="hero-overlay">
        <h1 class="hero-title">田园好味道，就在农家乐</h1>
        <p class="hero-subtitle">散养土鸡 · 时令鲜蔬 · 柴火慢炖 · 现点现做</p>
        <div class="hero-actions">
          <router-link to="/menu" class="btn btn-primary hero-btn">立即点餐</router-link>
          <router-link v-if="!isLoggedIn" to="/login" class="btn hero-btn hero-btn-ghost">登录 / 注册</router-link>
          <router-link v-else-if="userRole === 'CUSTOMER'" to="/orders" class="btn hero-btn hero-btn-ghost">我的订单</router-link>
        </div>
      </div>
    </section>

    <!-- ========== 特色亮点区 ========== -->
    <section class="features container">
      <div class="feature-card card">
        <div class="feature-icon">🐔</div>
        <h3>散养土鸡</h3>
        <p>山间散养 180 天以上，肉质紧实，柴火慢炖 3 小时</p>
      </div>
      <div class="feature-card card">
        <div class="feature-icon">🥬</div>
        <h3>现摘时蔬</h3>
        <p>自家菜园每日现摘，从田间到餐桌不超过 4 小时</p>
      </div>
      <div class="feature-card card">
        <div class="feature-icon">🔥</div>
        <h3>柴火灶烹饪</h3>
        <p>传统柴火大灶，保留食材最原始的锅气与香味</p>
      </div>
      <div class="feature-card card">
        <div class="feature-icon">🏡</div>
        <h3>多种就餐环境</h3>
        <p>包间 / 大厅 / 户外田园桌任选，适合家庭聚餐</p>
      </div>
    </section>

    <!-- ========== 招牌热卖区 ========== -->
    <section class="container">
      <div class="section-header">
        <h2>招牌热卖</h2>
        <router-link to="/menu" class="section-more">查看全部菜品 →</router-link>
      </div>

      <div v-if="loadingHot" class="loading">加载中，请稍候...</div>

      <div v-else class="dish-grid">
        <div
          v-for="dish in hotDishes"
          :key="dish.id"
          class="dish-card card"
          @click="goMenu"
        >
          <div class="dish-image">
            <img v-if="dish.image" :src="dish.image" :alt="dish.name" class="dish-img" />
            <div v-else class="dish-placeholder">{{ dish.name.charAt(0) }}</div>
            <span v-if="dish.isSeasonal" class="seasonal-badge">时令</span>
          </div>
          <div class="dish-info">
            <div class="dish-name-row">
              <span class="dish-name">{{ dish.name }}</span>
            </div>
            <div class="dish-bottom">
              <span class="dish-price">&yen;{{ dish.price }}</span>
              <span class="sales-count">已售 {{ dish.salesCount || 0 }}</span>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- ========== 时令推荐区 ========== -->
    <section v-if="seasonalDishes.length > 0" class="container">
      <div class="section-header">
        <h2>🍃 时令推荐</h2>
        <router-link to="/menu" class="section-more">尝尝鲜 →</router-link>
      </div>
      <div class="seasonal-list">
        <div
          v-for="dish in seasonalDishes"
          :key="dish.id"
          class="seasonal-item card"
          @click="goMenu"
        >
          <img v-if="dish.image" :src="dish.image" :alt="dish.name" class="seasonal-img" />
          <div class="seasonal-info">
            <span class="seasonal-name">{{ dish.name }}</span>
            <span v-if="dish.seasonalNote" class="badge badge-warning">{{ dish.seasonalNote }}</span>
            <span class="dish-price">&yen;{{ dish.price }}</span>
          </div>
        </div>
      </div>
    </section>

    <!-- ========== 页脚 ========== -->
    <footer class="footer">
      <div class="container footer-inner">
        <p>农家乐订餐管理系统 · 田园美味，即刻下单</p>
        <p>营业时间：午市 11:00-14:00 / 晚市 17:00-21:00</p>
      </div>
    </footer>
  </div>
</template>

<script>
// 导入 Axios 实例
import api from '@/api/index.js'

export default {
  name: 'Home',

  // ==================== 组件数据 ====================
  data() {
    return {
      /** 招牌热卖菜品（按销量降序） */
      hotDishes: [],

      /** 时令菜品 */
      seasonalDishes: [],

      /** 热卖区加载状态 */
      loadingHot: false
    }
  },

  // ==================== 计算属性 ====================
  computed: {
    /** 是否已登录 */
    isLoggedIn() {
      return !!localStorage.getItem('token')
    },

    /** 当前用户角色 */
    userRole() {
      try {
        const info = JSON.parse(localStorage.getItem('userInfo') || '{}')
        return info.role || ''
      } catch (e) {
        return ''
      }
    }
  },

  // ==================== 生命周期 ====================
  mounted() {
    this.fetchHotDishes()
    this.fetchSeasonalDishes()
  },

  // ==================== 方法 ====================
  methods: {
    /**
     * 菜品字段归一化（兼容后端 snake_case 字段名）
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
     * 获取招牌热卖菜品（销量最高的 6 道上架菜品）
     */
    async fetchHotDishes() {
      this.loadingHot = true
      try {
        const res = await api.get('/api/dish/list', {
          params: { page: 1, pageSize: 6, status: 1, sortBy: 'sales_desc' }
        })
        const data = res.data
        if ((data.code === 200 || data.code === 0) && data.data) {
          this.hotDishes = (data.data.records || data.data.list || []).map(this.normalizeDish)
        }
      } catch (err) {
        console.error('获取热卖菜品失败：', err)
        this.hotDishes = []
      } finally {
        this.loadingHot = false
      }
    },

    /**
     * 获取时令菜品（最多 4 道）
     */
    async fetchSeasonalDishes() {
      try {
        const res = await api.get('/api/dish/list', {
          params: { page: 1, pageSize: 4, status: 1, isSeasonal: 1 }
        })
        const data = res.data
        if ((data.code === 200 || data.code === 0) && data.data) {
          this.seasonalDishes = (data.data.records || data.data.list || []).map(this.normalizeDish)
        }
      } catch (err) {
        console.error('获取时令菜品失败：', err)
        this.seasonalDishes = []
      }
    },

    /**
     * 点击菜品卡片跳转到菜单页
     */
    goMenu() {
      this.$router.push('/menu')
    }
  }
}
</script>

<style scoped>
/* ========== Hero 横幅区 ========== */
.hero {
  /* 使用已下载到本地的菜品图作为横幅背景 */
  background: url('/images/dishes/demo3.jpg') center/cover no-repeat;
  min-height: 420px;
  display: flex;
  align-items: center;
  justify-content: center;
}

/* 半透明遮罩，保证文字可读性 */
.hero-overlay {
  width: 100%;
  min-height: 420px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: rgba(0, 0, 0, 0.45);
  padding: 40px 20px;
  text-align: center;
}

.hero-title {
  font-size: 40px;
  font-weight: 700;
  color: #fff;
  margin-bottom: 12px;
  text-shadow: 0 2px 8px rgba(0, 0, 0, 0.4);
}

.hero-subtitle {
  font-size: 17px;
  color: rgba(255, 255, 255, 0.9);
  margin-bottom: 32px;
  letter-spacing: 2px;
}

.hero-actions {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
  justify-content: center;
}

.hero-btn {
  padding: 12px 36px;
  font-size: 16px;
  border-radius: 24px;
  text-decoration: none;
}

/* 描边风格按钮（透明底白边） */
.hero-btn-ghost {
  background: rgba(255, 255, 255, 0.15);
  color: #fff;
  border: 1px solid rgba(255, 255, 255, 0.8);
}

.hero-btn-ghost:hover {
  background: rgba(255, 255, 255, 0.28);
}

/* ========== 特色亮点区 ========== */
.features {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-top: 28px;
}

.feature-card {
  text-align: center;
  margin-bottom: 0;
}

.feature-icon {
  font-size: 40px;
  margin-bottom: 10px;
}

.feature-card h3 {
  font-size: 16px;
  margin-bottom: 6px;
}

.feature-card p {
  font-size: 13px;
  color: var(--text-light);
  line-height: 1.6;
}

/* ========== 区块标题 ========== */
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: 28px 0 16px;
}

.section-header h2 {
  font-size: 22px;
  font-weight: 700;
}

.section-more {
  font-size: 14px;
  color: var(--primary);
  text-decoration: none;
}

.section-more:hover {
  text-decoration: underline;
}

/* ========== 菜品网格（复用菜单页风格） ========== */
.dish-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}

.dish-card {
  padding: 0;
  overflow: hidden;
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
  margin-bottom: 0;
}

.dish-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
}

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

.dish-info {
  padding: 14px;
}

.dish-name-row {
  margin-bottom: 8px;
}

.dish-name {
  font-size: 16px;
  font-weight: 600;
}

.dish-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.dish-price {
  font-size: 20px;
  font-weight: 700;
  color: var(--danger);
}

.sales-count {
  font-size: 12px;
  color: var(--text-light);
}

/* ========== 时令推荐区 ========== */
.seasonal-list {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.seasonal-item {
  padding: 0;
  overflow: hidden;
  cursor: pointer;
  margin-bottom: 0;
  transition: transform 0.2s, box-shadow 0.2s;
}

.seasonal-item:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
}

.seasonal-img {
  width: 100%;
  height: 120px;
  object-fit: cover;
}

.seasonal-info {
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  align-items: flex-start;
}

.seasonal-name {
  font-size: 15px;
  font-weight: 600;
}

/* ========== 页脚 ========== */
.footer {
  margin-top: 48px;
  background-color: #2e7d32;
  color: rgba(255, 255, 255, 0.9);
  padding: 24px 0;
}

.footer-inner {
  text-align: center;
  font-size: 13px;
  line-height: 1.9;
}

/* ========== 响应式 ========== */
@media (max-width: 1024px) {
  .features,
  .seasonal-list {
    grid-template-columns: repeat(2, 1fr);
  }
  .dish-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 640px) {
  .hero-title {
    font-size: 28px;
  }
  .features,
  .seasonal-list,
  .dish-grid {
    grid-template-columns: 1fr;
  }
}
</style>
