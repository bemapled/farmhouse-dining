<!--
  App.vue — 农家乐订餐管理系统 根组件

  本组件是整个应用的顶层容器，包含：
  1. 顶部导航栏（Navbar）：根据登录状态和用户角色展示不同链接
  2. 路由视图（router-view）：动态渲染当前路由对应的页面组件
  3. 登录状态管理：从 localStorage 读取 token 和用户信息，提供登出功能
-->
<template>
  <div id="app-root">
    <!-- ========== 顶部导航栏 ========== -->
    <nav class="navbar">
      <div class="navbar-inner">
        <!-- 左侧：应用标题，点击回到首页 -->
        <router-link to="/" class="navbar-brand">农家乐订餐</router-link>

        <!-- 右侧：导航链接，根据登录状态动态渲染 -->
        <div class="navbar-links">
          <!-- 未登录状态：显示首页和登录入口 -->
          <template v-if="!isLoggedIn">
            <router-link to="/" class="nav-link">首页</router-link>
            <router-link to="/login" class="nav-link">登录</router-link>
          </template>

          <!-- 顾客（CUSTOMER）角色导航 -->
          <template v-if="isLoggedIn && userRole === 'CUSTOMER'">
            <router-link to="/" class="nav-link">首页</router-link>
            <router-link to="/menu" class="nav-link">菜品菜单</router-link>
            <router-link to="/orders" class="nav-link">我的订单</router-link>
            <!-- 用户名下拉菜单 -->
            <div class="nav-dropdown">
              <span class="nav-link nav-username">{{ userName }}</span>
              <div class="dropdown-menu">
                <a href="#" @click.prevent="handleLogout">退出登录</a>
              </div>
            </div>
          </template>

          <!-- 员工（STAFF）角色导航 -->
          <template v-if="isLoggedIn && userRole === 'STAFF'">
            <router-link to="/" class="nav-link">首页</router-link>
            <router-link to="/menu" class="nav-link">菜品菜单</router-link>
            <router-link to="/staff/orders" class="nav-link">订单处理</router-link>
            <div class="nav-dropdown">
              <span class="nav-link nav-username">{{ userName }}</span>
              <div class="dropdown-menu">
                <a href="#" @click.prevent="handleLogout">退出登录</a>
              </div>
            </div>
          </template>

          <!-- 管理员（ADMIN）角色导航 -->
          <template v-if="isLoggedIn && userRole === 'ADMIN'">
            <router-link to="/" class="nav-link">首页</router-link>
            <router-link to="/menu" class="nav-link">菜品菜单</router-link>
            <router-link to="/admin/dishes" class="nav-link">菜品管理</router-link>
            <router-link to="/admin/categories" class="nav-link">分类管理</router-link>
            <router-link to="/admin/orders" class="nav-link">订单处理</router-link>
            <router-link to="/admin/statistics" class="nav-link">数据统计</router-link>
            <div class="nav-dropdown">
              <span class="nav-link nav-username">{{ userName }}</span>
              <div class="dropdown-menu">
                <a href="#" @click.prevent="handleLogout">退出登录</a>
              </div>
            </div>
          </template>
        </div>
      </div>
    </nav>

    <!-- ========== 路由视图：动态渲染当前路由对应的页面组件 ========== -->
    <main class="main-content">
      <router-view />
    </main>
  </div>
</template>

<script>
/**
 * 引入 Vue 的 ref 函数，用于创建响应式数据
 * 在组件挂载（mounted）时从 localStorage 恢复登录状态
 * 导航栏的渲染完全依赖这些响应式数据
 */
import { ref, onMounted, watch } from 'vue'
// 引入 vue-router 的 useRouter / useRoute，用于编程式导航和监听路由变化
import { useRouter, useRoute } from 'vue-router'
// 引入 Axios 实例，用于在本地用户信息缺失时向后端补全
import api from '@/api/index.js'

export default {
  // 组件名，便于调试时在 Vue Devtools 中识别
  name: 'App',

  setup() {
    // ---------- 响应式状态 ----------

    /**
     * isLoggedIn — 是否已登录
     * 初始值从 localStorage 中读取 token 是否存在来判断
     */
    const isLoggedIn = ref(false)

    /**
     * userRole — 当前登录用户的角色
     * 可能值：'CUSTOMER' | 'STAFF' | 'ADMIN' | ''
     */
    const userRole = ref('')

    /**
     * userName — 当前登录用户的昵称/姓名
     * 显示在导航栏右上角的用户名处
     */
    const userName = ref('')

    /**
     * userId — 当前登录用户的唯一标识
     * 后续 API 请求中可能需要用到
     */
    const userId = ref('')

    // 获取 router 实例，用于编程式导航
    const router = useRouter()
    // 获取当前路由对象，用于监听路由变化
    const route = useRoute()

    // ---------- 方法 ----------

    /**
     * 从 localStorage 恢复登录状态
     * 在应用首次加载时调用（onMounted 生命周期）
     * 读取 token 和用户信息，填充响应式变量
     * 若本地缺少角色/昵称（如旧版本登录存下的残缺数据），
     * 自动调用 /api/user/info 用 token 补全用户信息
     */
    const restoreLoginState = () => {
      // 读取 JWT token
      const token = localStorage.getItem('token')
      // 读取用户信息（JSON 字符串）
      const userInfoStr = localStorage.getItem('userInfo')

      // 没有 token：视为未登录，重置状态
      if (!token) {
        isLoggedIn.value = false
        userRole.value = ''
        userName.value = ''
        userId.value = ''
        return
      }

      if (userInfoStr) {
        try {
          const userInfo = JSON.parse(userInfoStr)

          // 本地数据完整：直接使用
          if (userInfo && (userInfo.role || userInfo.name)) {
            isLoggedIn.value = true
            userRole.value = userInfo.role || ''
            userName.value = userInfo.name || ''
            userId.value = userInfo.userId || userInfo.id || ''
            return
          }
        } catch (e) {
          // JSON 解析失败，走后端补全流程
        }
      }

      // 有 token 但本地用户信息缺失/残缺：调用后端接口补全
      fetchUserInfo()
    }

    /**
     * 调用 /api/user/info 获取当前用户信息
     * 用于补全 localStorage 中残缺的用户数据，并刷新导航栏显示
     */
    const fetchUserInfo = async () => {
      try {
        const res = await api.get('/api/user/info')
        const data = res.data
        if ((data.code === 200 || data.code === 0) && data.data) {
          const info = data.data
          isLoggedIn.value = true
          userRole.value = info.role || ''
          userName.value = info.name || ''
          userId.value = info.id || ''
          // 回写 localStorage，后续无需再次请求
          localStorage.setItem('userInfo', JSON.stringify({
            userId: info.id,
            role: info.role,
            name: info.name,
            avatar: info.avatar || ''
          }))
        } else {
          // token 无效，清除认证数据
          clearAuthData()
        }
      } catch (e) {
        // 请求失败（如 token 过期，拦截器会统一处理 401 跳转）
        console.error('获取用户信息失败：', e)
      }
    }

    /**
     * 清除所有认证相关数据
     * 同时重置所有响应式状态
     */
    const clearAuthData = () => {
      localStorage.removeItem('token')
      localStorage.removeItem('userInfo')
      isLoggedIn.value = false
      userRole.value = ''
      userName.value = ''
      userId.value = ''
    }

    /**
     * 处理退出登录
     * 1. 清除 localStorage 中的 token 和用户信息
     * 2. 重置响应式状态
     * 3. 跳转到登录页面
     */
    const handleLogout = () => {
      clearAuthData()
      router.push('/login')
    }

    // ---------- 生命周期 ----------

    /**
     * 组件挂载后立即恢复登录状态
     * 确保页面刷新后导航栏能正确显示
     */
    onMounted(() => {
      restoreLoginState()
    })

    /**
     * 监听路由变化：每次页面跳转后重新读取 localStorage 中的登录状态
     * 这样登录/注册成功后无需刷新页面，导航栏右上角即可立即显示用户信息
     */
    watch(
      () => route.fullPath,
      () => {
        restoreLoginState()
      }
    )

    /**
     * 监听其他标签页的 localStorage 变化（如在其他标签页退出登录）
     * 保持多个标签页之间的登录状态同步
     */
    window.addEventListener('storage', (e) => {
      if (e.key === 'token' || e.key === 'userInfo') {
        restoreLoginState()
      }
    })

    // 将响应式数据和方法暴露给模板使用
    return {
      isLoggedIn,
      userRole,
      userName,
      userId,
      handleLogout
    }
  }
}
</script>

<style scoped>
/* ========== 导航栏样式 ========== */

/* 导航栏整体容器：白色背景 + 底部阴影 */
.navbar {
  background-color: var(--white);
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.08);
  position: sticky;     /* 粘性定位，滚动时固定在顶部 */
  top: 0;
  z-index: 100;         /* 确保导航栏在其他内容之上 */
}

/* 导航栏内部布局：左右分布，垂直居中 */
.navbar-inner {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
  display: flex;
  justify-content: space-between; /* 左侧品牌名，右侧导航链接 */
  align-items: center;
  height: 56px;                   /* 固定高度 */
}

/* 品牌名/应用标题 */
.navbar-brand {
  font-size: 20px;
  font-weight: 700;
  color: var(--primary);
  text-decoration: none;          /* 去掉下划线 */
}

/* 右侧链接容器 */
.navbar-links {
  display: flex;
  align-items: center;
  gap: 4px;                       /* 链接之间的间距 */
}

/* 导航链接基础样式 */
.nav-link {
  padding: 8px 14px;
  color: var(--text);
  text-decoration: none;
  font-size: 14px;
  border-bottom: 2px solid transparent; /* 预留底部边框位置，用于激活态 */
  transition: color 0.2s, border-color 0.2s;
  white-space: nowrap;                  /* 不换行 */
}

/* 导航链接悬停效果 */
.nav-link:hover {
  color: var(--primary);
}

/* 当前活跃路由的高亮样式：加粗 + 绿色底部边框 */
.router-link-active.nav-link {
  color: var(--primary);
  font-weight: 600;
  border-bottom-color: var(--primary);
}

/* 用户名显示，鼠标样式为默认箭头 */
.nav-username {
  cursor: default;
}

/* ---------- 下拉菜单 ---------- */

/* 下拉菜单容器，相对定位以便下拉内容绝对定位 */
.nav-dropdown {
  position: relative;
}

/* 下拉菜单内容：默认隐藏，绝对定位在用户名下方 */
.dropdown-menu {
  display: none;
  position: absolute;
  top: 100%;              /* 紧贴用户名下方 */
  right: 0;
  background-color: var(--white);
  border: 1px solid var(--border);
  border-radius: 6px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  min-width: 120px;       /* 最小宽度 */
  z-index: 200;
}

/* 下拉菜单中的链接样式 */
.dropdown-menu a {
  display: block;
  padding: 10px 16px;
  color: var(--text);
  text-decoration: none;
  font-size: 14px;
}

/* 下拉链接悬停效果 */
.dropdown-menu a:hover {
  background-color: var(--bg);
}

/* 鼠标悬停在用户名上时显示下拉菜单 */
.nav-dropdown:hover .dropdown-menu {
  display: block;
}

/* ========== 主内容区域 ========== */

/* 主内容区：最小高度撑满一屏，底部留白 */
.main-content {
  min-height: calc(100vh - 56px); /* 减去导航栏高度 */
  padding-bottom: 40px;
}
</style>
