<!--
  Login.vue — 农家乐订餐管理系统 登录/注册页面

  本组件提供用户登录和注册功能，包括：
  1. 登录/注册模式切换（Tab 切换）
  2. 表单验证（手机号11位、密码至少6位）
  3. 登录成功后存储认证信息至 localStorage 并跳转角色对应首页
  4. 注册成功后自动切换到登录页并显示成功提示
  5. 统一的错误提示处理
-->
<template>
  <!-- ========== 外层容器：垂直水平居中登录卡片 ========== -->
  <div class="login-page">
    <div class="login-card card">
      <!-- 标题 -->
      <h2 class="login-title">农家乐订餐</h2>
      <p class="login-subtitle">田园美味，即刻下单</p>

      <!-- ========== 登录/注册 Tab 切换 ========== -->
      <div class="tab-switch">
        <span
          class="tab-item"
          :class="{ active: mode === 'login' }"
          @click="switchTab('login')"
        >登录</span>
        <span
          class="tab-item"
          :class="{ active: mode === 'register' }"
          @click="switchTab('register')"
        >注册</span>
      </div>

      <!-- ========== 成功/错误提示区域 ========== -->
      <div v-if="successMsg" class="alert alert-success">{{ successMsg }}</div>
      <div v-if="errorMsg" class="alert alert-error">{{ errorMsg }}</div>

      <!-- ========== 登录表单 ========== -->
      <form v-if="mode === 'login'" @submit.prevent="handleLogin">
        <!-- 手机号 -->
        <div class="form-group">
          <label>手机号</label>
          <input
            v-model="loginForm.phone"
            type="text"
            maxlength="11"
            placeholder="请输入11位手机号"
            autocomplete="tel"
          />
        </div>

        <!-- 密码 -->
        <div class="form-group">
          <label>密码</label>
          <input
            v-model="loginForm.password"
            type="password"
            placeholder="请输入密码（至少6位）"
            autocomplete="current-password"
          />
        </div>

        <!-- 提交按钮 -->
        <button
          type="submit"
          class="btn btn-primary btn-block"
          :disabled="loading"
        >
          {{ loading ? '登录中...' : '登录' }}
        </button>
      </form>

      <!-- ========== 注册表单 ========== -->
      <form v-if="mode === 'register'" @submit.prevent="handleRegister">
        <!-- 手机号 -->
        <div class="form-group">
          <label>手机号</label>
          <input
            v-model="registerForm.phone"
            type="text"
            maxlength="11"
            placeholder="请输入11位手机号"
            autocomplete="tel"
          />
        </div>

        <!-- 昵称/姓名 -->
        <div class="form-group">
          <label>昵称</label>
          <input
            v-model="registerForm.name"
            type="text"
            placeholder="请输入您的昵称"
            autocomplete="name"
          />
        </div>

        <!-- 密码 -->
        <div class="form-group">
          <label>密码</label>
          <input
            v-model="registerForm.password"
            type="password"
            placeholder="请输入密码（至少6位）"
            autocomplete="new-password"
          />
        </div>

        <!-- 提交按钮 -->
        <button
          type="submit"
          class="btn btn-primary btn-block"
          :disabled="loading"
        >
          {{ loading ? '注册中...' : '注册' }}
        </button>
      </form>
    </div>
  </div>
</template>

<script>
// 导入 Axios 实例
import api from '@/api/index.js'

export default {
  name: 'Login',

  // ==================== 组件数据 ====================
  data() {
    return {
      /** 当前模式：'login' | 'register' */
      mode: 'login',

      /** 是否正在提交中 */
      loading: false,

      /** 错误提示信息 */
      errorMsg: '',

      /** 成功提示信息 */
      successMsg: '',

      /** 登录表单数据 */
      loginForm: {
        phone: '',
        password: ''
      },

      /** 注册表单数据 */
      registerForm: {
        phone: '',
        name: '',
        password: ''
      }
    }
  },

  // ==================== 生命周期 ====================
  mounted() {
    // 如果已登录，直接跳转到对应首页
    if (this.isLoggedIn()) {
      this.redirectByRole()
    }
  },

  // ==================== 方法 ====================
  methods: {
    /**
     * 切换登录/注册模式
     * 切换时清除错误和成功提示，重置对应表单
     *
     * @param {string} tab — 'login' | 'register'
     */
    switchTab(tab) {
      this.mode = tab
      this.errorMsg = ''
      this.successMsg = ''
    },

    /**
     * 检查是否已登录（localStorage 中存在 token）
     *
     * @returns {boolean}
     */
    isLoggedIn() {
      return !!localStorage.getItem('token')
    },

    /**
     * 根据用户角色跳转到对应首页
     * ADMIN → /admin/statistics
     * STAFF → /staff/orders
     * CUSTOMER → /menu
     * 其他 → /menu
     */
    redirectByRole() {
      const userInfoStr = localStorage.getItem('userInfo')
      let role = 'CUSTOMER'
      if (userInfoStr) {
        try {
          const userInfo = JSON.parse(userInfoStr)
          role = userInfo.role || 'CUSTOMER'
        } catch (e) {
          // 解析失败，使用默认角色
        }
      }

      const roleRouteMap = {
        ADMIN: '/admin/statistics',
        STAFF: '/staff/orders',
        CUSTOMER: '/menu'
      }

      const targetPath = roleRouteMap[role] || '/menu'

      // 如果 URL 中有 redirect 参数，优先跳转到原目标页
      const redirect = this.$route.query.redirect
      this.$router.push(redirect || targetPath)
    },

    /**
     * 存储认证信息至 localStorage
     * 格式与 App.vue 中的读取逻辑保持一致
     *
     * @param {string} token    — JWT Token
     * @param {Object} userInfo — 用户信息对象 { userId, role, name, ... }
     */
    saveAuthData(token, userInfo) {
      localStorage.setItem('token', token)
      localStorage.setItem('userInfo', JSON.stringify(userInfo))
    },

    // ==================== 登录 ====================

    /**
     * 处理登录表单提交
     * 1. 前端验证（手机号格式、密码长度）
     * 2. 调用后端登录 API
     * 3. 存储认证信息并跳转
     */
    async handleLogin() {
      // 清除之前的提示
      this.errorMsg = ''
      this.successMsg = ''

      // --- 前端验证 ---
      const phone = this.loginForm.phone.trim()
      const password = this.loginForm.password

      // 手机号必须为11位数字
      if (!/^\d{11}$/.test(phone)) {
        this.errorMsg = '请输入正确的11位手机号'
        return
      }

      // 密码至少6位
      if (!password || password.length < 6) {
        this.errorMsg = '密码至少需要6位'
        return
      }

      // 开始请求
      this.loading = true

      try {
        const res = await api.post('/api/user/login', {
          phone,
          password
        })

        const data = res.data

        // 后端返回的数据结构：{ code, message, data: { token, userinfo: { id, name, role, ... } } }
        if (data.code === 200 || data.code === 0) {
          const payload = data.data
          // 用户信息在 userinfo 字段中（兼容 userInfo / 顶层平铺两种结构）
          const info = payload.userinfo || payload.userInfo || payload

          // 存储 Token 和用户信息
          this.saveAuthData(payload.token, {
            userId: info.id || info.userId,
            role: info.role,
            name: info.name || info.username,
            avatar: info.avatar || ''
          })

          // 按角色跳转
          this.redirectByRole()
        } else {
          // 后端返回的业务错误
          this.errorMsg = data.message || data.msg || '登录失败，请稍后重试'
        }
      } catch (err) {
        // 网络错误或服务端错误
        if (err.response && err.response.data) {
          this.errorMsg = err.response.data.message || err.response.data.msg || '登录失败，请检查手机号和密码'
        } else {
          this.errorMsg = '网络异常，请检查网络连接'
        }
      } finally {
        this.loading = false
      }
    },

    // ==================== 注册 ====================

    /**
     * 处理注册表单提交
     * 1. 前端验证（手机号格式、昵称、密码长度）
     * 2. 调用后端注册 API
     * 3. 成功后自动切换到登录页并显示成功提示
     */
    async handleRegister() {
      // 清除之前的提示
      this.errorMsg = ''
      this.successMsg = ''

      // --- 前端验证 ---
      const phone = this.registerForm.phone.trim()
      const name = this.registerForm.name.trim()
      const password = this.registerForm.password

      // 手机号必须为11位数字
      if (!/^\d{11}$/.test(phone)) {
        this.errorMsg = '请输入正确的11位手机号'
        return
      }

      // 昵称不能为空
      if (!name) {
        this.errorMsg = '请输入您的昵称'
        return
      }

      // 密码至少6位
      if (!password || password.length < 6) {
        this.errorMsg = '密码至少需要6位'
        return
      }

      // 开始请求
      this.loading = true

      try {
        const res = await api.post('/api/user/register', {
          phone,
          name,
          password
        })

        const data = res.data

        if (data.code === 200 || data.code === 0) {
          // 注册成功：切换到登录页，显示成功提示
          this.mode = 'login'
          this.successMsg = '注册成功！请使用手机号和密码登录'

          // 预填登录表单的手机号
          this.loginForm.phone = phone
          this.loginForm.password = ''

          // 清空注册表单
          this.registerForm.phone = ''
          this.registerForm.name = ''
          this.registerForm.password = ''
        } else {
          this.errorMsg = data.message || data.msg || '注册失败，请稍后重试'
        }
      } catch (err) {
        if (err.response && err.response.data) {
          this.errorMsg = err.response.data.message || err.response.data.msg || '注册失败，该手机号可能已被注册'
        } else {
          this.errorMsg = '网络异常，请检查网络连接'
        }
      } finally {
        this.loading = false
      }
    }
  }
}
</script>

<style scoped>
/* ========== 页面容器：全屏垂直水平居中 ========== */
.login-page {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: calc(100vh - 56px); /* 减去导航栏高度 */
  padding: 20px;
  background: linear-gradient(135deg, #e8f5e9 0%, #c8e6c9 50%, #a5d6a7 100%);
}

/* ========== 登录卡片 ========== */
.login-card {
  width: 100%;
  max-width: 420px;
  padding: 40px 36px;
  border-radius: 12px;
}

/* 标题 */
.login-title {
  text-align: center;
  font-size: 26px;
  font-weight: 700;
  color: var(--primary);
  margin-bottom: 4px;
}

/* 副标题 */
.login-subtitle {
  text-align: center;
  font-size: 14px;
  color: var(--text-light);
  margin-bottom: 28px;
}

/* ========== Tab 切换 ========== */
.tab-switch {
  display: flex;
  border-bottom: 2px solid var(--border);
  margin-bottom: 24px;
}

.tab-item {
  flex: 1;
  text-align: center;
  padding: 10px 0;
  font-size: 16px;
  cursor: pointer;
  color: var(--text-light);
  border-bottom: 2px solid transparent;
  margin-bottom: -2px;
  transition: color 0.2s, border-color 0.2s;
  user-select: none;
}

.tab-item:hover {
  color: var(--primary);
}

/* 当前激活的 Tab：绿色文字 + 绿色底部边框 */
.tab-item.active {
  color: var(--primary);
  font-weight: 600;
  border-bottom-color: var(--primary);
}

/* ========== 提示信息 ========== */
.alert {
  padding: 10px 14px;
  border-radius: 6px;
  font-size: 13px;
  margin-bottom: 16px;
  line-height: 1.5;
}

/* 成功提示：浅绿色背景 */
.alert-success {
  background-color: #e8f5e9;
  color: #2e7d32;
  border: 1px solid #c8e6c9;
}

/* 错误提示：浅红色背景 */
.alert-error {
  background-color: #ffebee;
  color: #c62828;
  border: 1px solid #ffcdd2;
}

/* ========== 按钮禁用状态 ========== */
.btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
</style>
