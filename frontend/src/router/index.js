/**
 * router/index.js — 农家乐订餐管理系统 路由配置
 *
 * 本文件负责：
 * 1. 定义所有前端路由及其对应的页面组件（懒加载）
 * 2. 配置全局路由守卫（导航守卫），实现基于角色的权限控制
 * 3. 将路由实例导出，供 main.js 注册使用
 */

// 从 vue-router 导入路由创建函数和历史模式工厂
import { createRouter, createWebHistory } from 'vue-router'

/**
 * routes — 路由配置数组
 *
 * 每个路由对象包含：
 * - path：URL 路径
 * - name：路由名称（用于编程式导航）
 * - component：对应的页面组件，使用动态 import 实现懒加载
 * - meta：元信息，用于权限校验（如 requiresAuth：是否需要登录，roles：允许访问的角色列表）
 */
const routes = [
  // ---- 首页（落地页，公开访问） ----
  {
    path: '/',
    name: 'Home',
    // 首页落地页组件（懒加载）
    component: () => import('../views/Home.vue'),
    meta: {
      requiresAuth: false,
      title: '首页 - 农家乐订餐'
    }
  },

  // ---- 公开路由（无需登录） ----
  {
    path: '/login',
    name: 'Login',
    // 登录页面组件（懒加载）
    component: () => import('../views/Login.vue'),
    meta: {
      requiresAuth: false, // 不需要登录即可访问
      title: '登录 - 农家乐订餐'
    }
  },
  {
    path: '/register',
    name: 'Register',
    // 注册功能已整合到 Login.vue 中（Tab 切换），直接复用登录组件
    component: () => import('../views/Login.vue'),
    meta: {
      requiresAuth: false,
      title: '注册 - 农家乐订餐'
    }
  },

  // ---- 顾客（CUSTOMER）路由 ----
  {
    path: '/menu',
    name: 'Menu',
    // 菜品菜单页面 — 顾客浏览菜品
    component: () => import('../views/customer/Menu.vue'),
    meta: {
      requiresAuth: false, // 菜单页面公开可见（未登录也能浏览）
      title: '菜品菜单 - 农家乐订餐'
    }
  },
  {
    path: '/orders',
    name: 'MyOrders',
    // 我的订单页面 — 顾客查看自己的订单
    component: () => import('../views/customer/MyOrders.vue'),
    meta: {
      requiresAuth: true,
      roles: ['CUSTOMER'],
      title: '我的订单 - 农家乐订餐'
    }
  },

  // ---- 员工（STAFF）路由 ----
  {
    path: '/staff/orders',
    name: 'StaffOrderManage',
    // 订单处理页面 — 员工处理顾客订单（已整合原厨房队列视图为页内"厨房视图"）
    component: () => import('../views/staff/OrderManage.vue'),
    meta: {
      requiresAuth: true,
      roles: ['STAFF', 'ADMIN'],   // 员工和管理员都可以访问
      title: '订单处理 - 农家乐订餐'
    }
  },

  // ---- 管理员（ADMIN）路由 ----
  {
    path: '/admin/dishes',
    name: 'AdminDishManage',
    // 菜品管理页面 — 管理员增删改查菜品
    component: () => import('../views/admin/DishManage.vue'),
    meta: {
      requiresAuth: true,
      roles: ['ADMIN'],            // 仅管理员可访问
      title: '菜品管理 - 农家乐订餐'
    }
  },
  {
    path: '/admin/orders',
    name: 'AdminOrderManage',
    // 订单处理页面 — 管理员查看和处理所有订单（含厨房视图）
    component: () => import('../views/staff/OrderManage.vue'),
    meta: {
      requiresAuth: true,
      roles: ['ADMIN'],
      title: '订单处理 - 农家乐订餐'
    }
  },
  {
    path: '/admin/statistics',
    name: 'AdminStatistics',
    // 数据统计页面 — 管理员查看营收、菜品排行等数据
    component: () => import('../views/admin/Statistics.vue'),
    meta: {
      requiresAuth: true,
      roles: ['ADMIN'],
      title: '数据统计 - 农家乐订餐'
    }
  },
  {
    path: '/admin/categories',
    name: 'AdminCategoryManage',
    // 分类管理页面 — 管理员管理菜品分类
    component: () => import('../views/admin/CategoryManage.vue'),
    meta: {
      requiresAuth: true,
      roles: ['ADMIN'],
      title: '分类管理 - 农家乐订餐'
    }
  },

  // ---- 兜底路由：不匹配任何路径时重定向到首页 ----
  {
    path: '/:pathMatch(.*)*',
    redirect: '/menu'
  }
]

/**
 * 创建路由实例
 * createWebHistory — 使用 HTML5 History 模式，URL 中不带 # 号
 */
const router = createRouter({
  history: createWebHistory(),
  routes
})

/**
 * ==================== 全局路由守卫（导航守卫） ====================
 *
 * beforeEach 在每个路由跳转前执行，用于权限校验：
 * 1. 未登录用户访问需要登录的页面 → 重定向到 /login
 * 2. 顾客访问员工/管理员页面 → 重定向到 /menu
 * 3. 员工访问管理员页面 → 重定向到 /staff/orders
 */

/**
 * 判断哪些路由是公开的（无需登录即可访问）
 * 公开路由列表：/login, /register, /menu
 *
 * @param {string} path — 目标路径
 * @returns {boolean} — 是否公开
 */
const isPublicPath = (path) => {
  const publicPaths = ['/', '/login', '/register', '/menu']
  return publicPaths.includes(path)
}

router.beforeEach((to, from, next) => {
  // 读取 localStorage 中的认证信息
  const token = localStorage.getItem('token')
  const userInfoStr = localStorage.getItem('userInfo')

  let userRole = ''
  if (userInfoStr) {
    try {
      const userInfo = JSON.parse(userInfoStr)
      userRole = userInfo.role || ''
    } catch (e) {
      // JSON 解析失败，视为未登录
      userRole = ''
    }
  }

  const isLoggedIn = !!token && !!userRole

  // 设置页面标题
  document.title = to.meta.title || '农家乐订餐'

  // ------ 情况 1：目标路由需要登录，但用户未登录 ------
  if (to.meta.requiresAuth && !isLoggedIn) {
    // 重定向到登录页面，并在 query 中记录原目标路径，登录后可跳回
    next({ path: '/login', query: { redirect: to.fullPath } })
    return
  }

  // ------ 情况 2：已登录用户访问受限路由 ------

  // 如果是公开路由或未设定角色限制，直接放行
  if (!to.meta.roles || to.meta.roles.length === 0) {
    next()
    return
  }

  // 检查当前用户角色是否在允许访问的角色列表中
  if (to.meta.roles.includes(userRole)) {
    // 角色匹配，放行
    next()
    return
  }

  // 角色不匹配，按规则重定向到对应首页
  if (userRole === 'CUSTOMER') {
    // 顾客试图访问员工/管理员页面 → 重定向到菜单
    next('/menu')
  } else if (userRole === 'STAFF') {
    // 员工试图访问管理员页面 → 重定向到订单处理
    next('/staff/orders')
  } else {
    // 其他情况（未知角色或无权限）→ 重定向到登录
    next('/login')
  }
})

export default router
