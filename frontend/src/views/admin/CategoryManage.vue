<!--
  CategoryManage.vue — 农家乐订餐管理系统 分类管理页面（管理员）

  本组件提供：
  1. 分类列表表格（排序、名称、菜品数量、操作）
  2. 新增/编辑分类对话框（名称、排序号）
  3. 删除分类（有菜品时禁止删除并提示错误）
  4. 简洁实现，无需分页
-->
<template>
  <!-- ========== 页面容器 ========== -->
  <div class="container">
    <!-- ========== 页面标题栏 ========== -->
    <div class="page-header">
      <h2>分类管理</h2>
      <button class="btn btn-primary" @click="openAddDialog">+ 新增分类</button>
    </div>

    <!-- ========== 加载中状态 ========== -->
    <div v-if="loading" class="loading">数据加载中，请稍候...</div>

    <!-- ========== 空状态 ========== -->
    <div v-else-if="categories.length === 0" class="empty-state">
      <p>暂无分类数据</p>
      <p class="empty-sub">点击"新增分类"按钮添加第一个分类</p>
    </div>

    <!-- ========== 分类列表表格 ========== -->
    <template v-else>
      <div class="card table-card">
        <table class="table">
          <thead>
            <tr>
              <th style="width: 100px">排序</th>
              <th>分类名称</th>
              <th style="width: 100px">菜品数</th>
              <th style="width: 160px">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="cat in categories" :key="cat.id">
              <td>{{ cat.sort }}</td>
              <td class="name-cell">{{ cat.name }}</td>
              <td>{{ cat.dishCount || 0 }}</td>
              <td class="action-cell">
                <button class="btn btn-sm" @click="openEditDialog(cat)">编辑</button>
                <button class="btn btn-sm btn-danger" @click="handleDelete(cat)">删除</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </template>

    <!-- ========== 新增/编辑分类对话框 ========== -->
    <div v-if="dialogVisible" class="dialog-overlay" @click.self="closeDialog">
      <div class="dialog-card">
        <!-- 对话框标题 -->
        <div class="dialog-header">
          <h3>{{ isEditing ? '编辑分类' : '新增分类' }}</h3>
          <button class="dialog-close" @click="closeDialog">&times;</button>
        </div>

        <!-- 表单内容 -->
        <div class="dialog-body">
          <!-- 分类名称 -->
          <div class="form-group">
            <label>分类名称 <span class="required">*</span></label>
            <input
              v-model="form.name"
              type="text"
              placeholder="请输入分类名称（如：热菜、凉菜、汤品）"
              maxlength="20"
            />
          </div>

          <!-- 排序号 -->
          <div class="form-group">
            <label>排序号</label>
            <input
              v-model.number="form.sort"
              type="number"
              placeholder="数字越小越靠前（默认 0）"
              min="0"
            />
            <p class="form-hint">数字越小越靠前，相同数字按名称排序</p>
          </div>
        </div>

        <!-- 对话框底部按钮 -->
        <div class="dialog-footer">
          <button class="btn" @click="closeDialog">取消</button>
          <button class="btn btn-primary" @click="handleSave" :disabled="saving">
            {{ saving ? '保存中...' : '保存' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
// 导入 Axios 实例
import api from '@/api/index.js'

export default {
  name: 'CategoryManage',

  // ==================== 组件数据 ====================
  data() {
    return {
      /** 是否正在加载 */
      loading: false,

      /** 分类列表 */
      categories: [],

      // ---- 对话框相关 ----

      /** 是否显示对话框 */
      dialogVisible: false,

      /** 是否处于编辑模式 */
      isEditing: false,

      /** 编辑中的分类 ID（新增时为 null） */
      editingId: null,

      /** 是否正在保存 */
      saving: false,

      /** 表单数据 */
      form: {
        name: '',
        sort: 0
      }
    }
  },

  // ==================== 生命周期 ====================
  mounted() {
    // 页面挂载后加载分类列表
    this.fetchCategories()
  },

  // ==================== 方法 ====================
  methods: {
    /**
     * 获取分类列表
     */
    async fetchCategories() {
      this.loading = true
      try {
        const res = await api.get('/api/dish/category/list')
        const data = res.data

        if (data.code === 200 || data.code === 0) {
          this.categories = data.data || []
          // 按排序号升序排列
          this.categories.sort((a, b) => (a.sort || 0) - (b.sort || 0))
        } else {
          this.categories = []
        }
      } catch (err) {
        console.error('获取分类列表失败:', err)
        this.categories = []
      } finally {
        this.loading = false
      }
    },

    // ==================== 对话框操作 ====================

    /**
     * 打开新增分类对话框
     */
    openAddDialog() {
      this.isEditing = false
      this.editingId = null
      this.form = { name: '', sort: 0 }
      this.dialogVisible = true
    },

    /**
     * 打开编辑分类对话框，回填已有数据
     * @param {Object} cat — 分类对象
     */
    openEditDialog(cat) {
      this.isEditing = true
      this.editingId = cat.id
      this.form = {
        name: cat.name || '',
        sort: cat.sort || 0
      }
      this.dialogVisible = true
    },

    /**
     * 关闭对话框
     */
    closeDialog() {
      this.dialogVisible = false
    },

    // ==================== 保存 ====================

    /**
     * 保存分类（新增或编辑）
     */
    async handleSave() {
      // --- 前端验证 ---
      if (!this.form.name.trim()) {
        alert('请输入分类名称')
        return
      }

      this.saving = true
      try {
        const body = {
          name: this.form.name.trim(),
          sort: Number(this.form.sort) || 0
        }

        let res
        if (this.isEditing) {
          // 编辑：PUT 请求
          body.id = this.editingId
          res = await api.put('/api/dish/category', body)
        } else {
          // 新增：POST 请求
          res = await api.post('/api/dish/category', body)
        }

        const data = res.data
        if (data.code === 200 || data.code === 0) {
          this.closeDialog()
          this.fetchCategories()
        } else {
          alert(data.message || data.msg || '保存失败')
        }
      } catch (err) {
        console.error('保存分类失败:', err)
        alert('保存失败，请稍后重试')
      } finally {
        this.saving = false
      }
    },

    // ==================== 删除 ====================

    /**
     * 删除分类
     * 如果该分类下还有菜品，禁止删除并提示错误
     * @param {Object} cat — 分类对象
     */
    async handleDelete(cat) {
      // 检查是否有关联菜品
      if (cat.dishCount > 0) {
        alert(`无法删除分类"${cat.name}"：该分类下还有 ${cat.dishCount} 个菜品。请先将菜品移至其他分类或删除菜品后再操作。`)
        return
      }

      if (!confirm(`确认删除分类"${cat.name}"？删除后不可恢复。`)) return

      try {
        const res = await api.delete(`/api/dish/category/${cat.id}`)
        const data = res.data
        if (data.code === 200 || data.code === 0) {
          this.fetchCategories()
        } else {
          alert(data.message || data.msg || '删除失败')
        }
      } catch (err) {
        console.error('删除分类失败:', err)
        alert('删除失败，请稍后重试')
      }
    }
  }
}
</script>

<style scoped>
/* ========== 表格卡片 ========== */
.table-card {
  padding: 0;
  overflow: hidden;
}

/* ========== 表格样式 ========== */
.name-cell {
  font-weight: 500;
}

.action-cell {
  white-space: nowrap;
}

.action-cell .btn {
  margin-right: 4px;
}

/* ========== 必填标记 ========== */
.required {
  color: var(--danger);
}

/* ========== 表单提示文字 ========== */
.form-hint {
  font-size: 12px;
  color: var(--text-light);
  margin-top: 4px;
}

/* ========== 对话框遮罩 ========== */
.dialog-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background-color: rgba(0, 0, 0, 0.4);
  display: flex;
  justify-content: center;
  align-items: flex-start;
  padding-top: 80px;
  z-index: 1000;
}

/* ========== 对话框卡片 ========== */
.dialog-card {
  background-color: var(--white);
  border-radius: 12px;
  width: 100%;
  max-width: 460px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.16);
}

.dialog-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px 24px;
  border-bottom: 1px solid var(--border);
}

.dialog-header h3 {
  font-size: 18px;
  font-weight: 600;
}

.dialog-close {
  background: none;
  border: none;
  font-size: 24px;
  color: var(--text-light);
  cursor: pointer;
  padding: 0;
  line-height: 1;
}

.dialog-close:hover {
  color: var(--text);
}

/* 对话框内容区 */
.dialog-body {
  padding: 24px;
}

/* 对话框底部 */
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding: 16px 24px;
  border-top: 1px solid var(--border);
}

/* ========== 空状态辅助文字 ========== */
.empty-sub {
  font-size: 13px;
  margin-top: 6px;
}

/* ========== 响应式 ========== */
@media (max-width: 768px) {
  .dialog-card {
    margin: 10px;
    max-width: none;
  }
}
</style>
