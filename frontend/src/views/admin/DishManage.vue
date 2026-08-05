<!--
  DishManage.vue — 农家乐订餐管理系统 菜品管理页面（管理员）

  本组件提供：
  1. 搜索栏 + 分类筛选 + 状态筛选 + 新增菜品按钮
  2. 菜品列表表格（缩略图、名称、分类、价格、状态徽章、时令标记、销量、创建时间、操作）
  3. 新增/编辑菜品对话框（名称、分类、价格、图片上传、描述、辣度、份量、时令标记）
  4. 图片上传到后端
  5. 上架/下架状态切换
  6. 删除菜品（已关联订单时提示将软删除）
  7. 分页、加载中和空状态提示
-->
<template>
  <!-- ========== 页面容器 ========== -->
  <div class="container">
    <!-- ========== 页面标题栏 ========== -->
    <div class="page-header">
      <h2>菜品管理</h2>
      <button class="btn btn-primary" @click="openAddDialog">+ 新增菜品</button>
    </div>

    <!-- ========== 筛选条件区域 ========== -->
    <div class="card filter-card">
      <div class="filter-row">
        <!-- 菜品名称搜索 -->
        <div class="filter-item">
          <label>菜品名称</label>
          <input
            v-model="searchKeyword"
            type="text"
            placeholder="搜索菜品名称"
            class="search-input"
            @keyup.enter="handleSearch"
          />
        </div>

        <!-- 分类筛选 -->
        <div class="filter-item">
          <label>分类</label>
          <select v-model="filterCategoryId" class="filter-select" @change="handleSearch">
            <option value="">全部分类</option>
            <option
              v-for="cat in categoryList"
              :key="cat.id"
              :value="cat.id"
            >
              {{ cat.name }}
            </option>
          </select>
        </div>

        <!-- 状态筛选 -->
        <div class="filter-item">
          <label>状态</label>
          <select v-model="filterStatus" class="filter-select" @change="handleSearch">
            <option value="">全部状态</option>
            <option value="1">上架</option>
            <option value="0">下架</option>
          </select>
        </div>

        <!-- 搜索/重置按钮 -->
        <div class="filter-item filter-actions">
          <button class="btn btn-primary btn-sm" @click="handleSearch">搜索</button>
          <button class="btn btn-reset" @click="handleReset">重置</button>
        </div>
      </div>
    </div>

    <!-- ========== 加载中状态 ========== -->
    <div v-if="loading" class="loading">数据加载中，请稍候...</div>

    <!-- ========== 空状态 ========== -->
    <div v-else-if="dishes.length === 0" class="empty-state">
      <p>暂无菜品数据</p>
      <p class="empty-sub">点击"新增菜品"按钮添加第一道菜</p>
    </div>

    <!-- ========== 菜品列表表格 ========== -->
    <template v-else>
      <div class="card table-card">
        <table class="table">
          <thead>
            <tr>
              <th style="width: 80px">图片</th>
              <th>菜品名称</th>
              <th>分类</th>
              <th>价格</th>
              <th>状态</th>
              <th>时令</th>
              <th>销量</th>
              <th>创建时间</th>
              <th style="width: 180px">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="dish in dishes" :key="dish.id">
              <!-- 缩略图 -->
              <td>
                <img
                  v-if="dish.image"
                  :src="dish.image"
                  class="dish-thumb"
                  alt="菜品图片"
                />
                <span v-else class="no-image">无图</span>
              </td>
              <!-- 菜品名称 -->
              <td class="dish-name-cell">{{ dish.name }}</td>
              <!-- 分类 -->
              <td>{{ dish.categoryName || '-' }}</td>
              <!-- 价格 -->
              <td class="price-cell">&yen;{{ dish.price }}</td>
              <!-- 状态徽章 -->
              <td>
                <span class="badge" :class="dish.status === 1 ? 'badge-success' : 'badge-danger'">
                  {{ dish.status === 1 ? '上架' : '下架' }}
                </span>
              </td>
              <!-- 时令标记 -->
              <td>
                <span v-if="dish.isSeasonal" class="seasonal-tag">时令</span>
                <span v-else>-</span>
              </td>
              <!-- 销量 -->
              <td>{{ dish.salesCount || 0 }}</td>
              <!-- 创建时间 -->
              <td class="time-cell">{{ formatDate(dish.createTime) }}</td>
              <!-- 操作按钮 -->
              <td class="action-cell">
                <button class="btn btn-sm" @click="openEditDialog(dish)">编辑</button>
                <button
                  class="btn btn-sm"
                  :class="dish.status === 1 ? 'btn-warning' : 'btn-success'"
                  @click="handleToggleStatus(dish)"
                >
                  {{ dish.status === 1 ? '下架' : '上架' }}
                </button>
                <button class="btn btn-sm btn-danger" @click="handleDelete(dish)">删除</button>
              </td>
            </tr>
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

    <!-- ========== 新增/编辑菜品对话框 ========== -->
    <div v-if="dialogVisible" class="dialog-overlay" @click.self="closeDialog">
      <div class="dialog-card">
        <!-- 对话框标题 -->
        <div class="dialog-header">
          <h3>{{ isEditing ? '编辑菜品' : '新增菜品' }}</h3>
          <button class="dialog-close" @click="closeDialog">&times;</button>
        </div>

        <!-- 对话框表单内容 -->
        <div class="dialog-body">
          <!-- 菜品名称 -->
          <div class="form-group">
            <label>菜品名称 <span class="required">*</span></label>
            <input
              v-model="form.name"
              type="text"
              placeholder="请输入菜品名称"
              maxlength="50"
            />
          </div>

          <!-- 所属分类 -->
          <div class="form-group">
            <label>所属分类 <span class="required">*</span></label>
            <select v-model="form.categoryId">
              <option value="">请选择分类</option>
              <option
                v-for="cat in categoryList"
                :key="cat.id"
                :value="cat.id"
              >
                {{ cat.name }}
              </option>
            </select>
          </div>

          <!-- 价格 -->
          <div class="form-group">
            <label>价格 <span class="required">*</span></label>
            <input
              v-model.number="form.price"
              type="number"
              placeholder="请输入价格"
              min="0"
              step="0.01"
            />
          </div>

          <!-- 图片上传 -->
          <div class="form-group">
            <label>菜品图片</label>
            <div class="upload-row">
              <input
                ref="fileInput"
                type="file"
                accept="image/*"
                class="file-input"
                @change="handleImageChange"
              />
              <button
                v-if="!uploading"
                class="btn btn-sm"
                type="button"
                @click="$refs.fileInput.click()"
              >
                选择图片
              </button>
              <span v-if="uploading" class="upload-status">上传中...</span>
            </div>
            <!-- 图片预览 -->
            <img
              v-if="form.image"
              :src="form.image"
              class="image-preview"
              alt="菜品预览"
            />
          </div>

          <!-- 描述 -->
          <div class="form-group">
            <label>菜品描述</label>
            <textarea
              v-model="form.description"
              placeholder="请输入菜品描述"
              rows="3"
              maxlength="500"
            ></textarea>
          </div>

          <!-- 辣度 -->
          <div class="form-group">
            <label>辣度</label>
            <select v-model="form.spicyLevel">
              <option :value="0">不辣</option>
              <option :value="1">微辣</option>
              <option :value="2">中辣</option>
              <option :value="3">重辣</option>
            </select>
          </div>

          <!-- 份量/规格 -->
          <div class="form-group">
            <label>份量/规格</label>
            <input
              v-model="form.servingSize"
              type="text"
              placeholder="如：1人份 / 500g"
              maxlength="50"
            />
          </div>

          <!-- 时令菜品 -->
          <div class="form-group form-check">
            <label class="check-label">
              <input
                v-model="form.isSeasonal"
                type="checkbox"
              />
              标记为时令菜品
            </label>
          </div>

          <!-- 时令备注 -->
          <div v-if="form.isSeasonal" class="form-group">
            <label>时令备注</label>
            <input
              v-model="form.seasonalNote"
              type="text"
              placeholder="如：春季限定 / 3-5 月供应"
              maxlength="100"
            />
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
  name: 'DishManage',

  // ==================== 组件数据 ====================
  data() {
    return {
      /** 是否正在加载表格数据 */
      loading: false,

      /** 菜品列表 */
      dishes: [],

      /** 分类列表（供筛选器和对话框下拉使用） */
      categoryList: [],

      /** 搜索关键词 */
      searchKeyword: '',

      /** 分类筛选值 */
      filterCategoryId: '',

      /** 状态筛选值 */
      filterStatus: '',

      /** 当前页码 */
      page: 1,

      /** 每页条数 */
      pageSize: 10,

      /** 总记录数 */
      total: 0,

      // ---- 对话框相关 ----

      /** 是否显示新增/编辑对话框 */
      dialogVisible: false,

      /** 是否处于编辑模式（true=编辑，false=新增） */
      isEditing: false,

      /** 编辑中的菜品 ID（新增时为 null） */
      editingId: null,

      /** 是否正在保存 */
      saving: false,

      /** 是否正在上传图片 */
      uploading: false,

      /** 表单数据 */
      form: {
        name: '',
        categoryId: '',
        price: '',
        image: '',
        description: '',
        spicyLevel: 0,
        servingSize: '',
        isSeasonal: false,
        seasonalNote: ''
      }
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
    // 页面挂载：加载分类列表和菜品列表
    this.fetchCategories()
    this.fetchDishes()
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
     * 获取所有分类（用于筛选下拉和表单下拉）
     */
    async fetchCategories() {
      try {
        const res = await api.get('/api/dish/category/list')
        const data = res.data
        if (data.code === 200 || data.code === 0) {
          this.categoryList = data.data || []
        }
      } catch (err) {
        console.error('获取分类列表失败:', err)
      }
    },

    /**
     * 获取菜品列表，携带筛选条件和分页参数
     */
    async fetchDishes() {
      this.loading = true
      try {
        const params = {
          page: this.page,
          pageSize: this.pageSize
        }
        if (this.searchKeyword) {
          params.name = this.searchKeyword
        }
        if (this.filterCategoryId) {
          params.categoryId = this.filterCategoryId
        }
        if (this.filterStatus !== '') {
          params.status = this.filterStatus
        }

        const res = await api.get('/api/dish/list', { params })
        const data = res.data

        if (data.code === 200 || data.code === 0) {
          const payload = data.data
          if (payload && payload.records) {
            this.dishes = payload.records.map(this.normalizeDish)
            this.total = payload.total || 0
          } else if (Array.isArray(payload)) {
            this.dishes = payload.map(this.normalizeDish)
            this.total = payload.length
          } else {
            this.dishes = []
            this.total = 0
          }
        } else {
          this.dishes = []
          this.total = 0
        }
      } catch (err) {
        console.error('获取菜品列表失败:', err)
        this.dishes = []
        this.total = 0
      } finally {
        this.loading = false
      }
    },

    // ==================== 筛选与分页 ====================

    /**
     * 搜索按钮：重置到第一页并加载数据
     */
    handleSearch() {
      this.page = 1
      this.fetchDishes()
    },

    /**
     * 重置所有筛选条件并重新加载
     */
    handleReset() {
      this.searchKeyword = ''
      this.filterCategoryId = ''
      this.filterStatus = ''
      this.page = 1
      this.fetchDishes()
    },

    /**
     * 切换页码
     * @param {number} newPage — 目标页码
     */
    changePage(newPage) {
      if (newPage < 1 || newPage > this.totalPages) return
      this.page = newPage
      this.fetchDishes()
    },

    // ==================== 对话框操作 ====================

    /**
     * 打开新增菜品对话框
     */
    openAddDialog() {
      this.isEditing = false
      this.editingId = null
      this.resetForm()
      this.dialogVisible = true
    },

    /**
     * 打开编辑菜品对话框，回填已有数据
     * @param {Object} dish — 菜品对象
     */
    openEditDialog(dish) {
      this.isEditing = true
      this.editingId = dish.id
      this.form = {
        name: dish.name || '',
        categoryId: dish.categoryId || '',
        price: dish.price || '',
        image: dish.image || '',
        description: dish.description || '',
        spicyLevel: dish.spicyLevel !== undefined ? dish.spicyLevel : 0,
        servingSize: dish.servingSize || '',
        isSeasonal: !!dish.isSeasonal,
        seasonalNote: dish.seasonalNote || ''
      }
      this.dialogVisible = true
    },

    /**
     * 关闭对话框
     */
    closeDialog() {
      this.dialogVisible = false
      this.resetForm()
    },

    /**
     * 重置表单数据为初始值
     */
    resetForm() {
      this.form = {
        name: '',
        categoryId: '',
        price: '',
        image: '',
        description: '',
        spicyLevel: 0,
        servingSize: '',
        isSeasonal: false,
        seasonalNote: ''
      }
      // 清空文件选择
      if (this.$refs.fileInput) {
        this.$refs.fileInput.value = ''
      }
    },

    // ==================== 图片上传 ====================

    /**
     * 文件选择变更事件：上传图片到服务器
     * @param {Event} e — 文件 input 的 change 事件
     */
    async handleImageChange(e) {
      const file = e.target.files[0]
      if (!file) return

      // 检查文件类型
      if (!file.type.startsWith('image/')) {
        alert('请选择图片文件')
        return
      }

      // 限制文件大小为 5MB
      if (file.size > 5 * 1024 * 1024) {
        alert('图片大小不能超过 5MB')
        return
      }

      this.uploading = true
      try {
        const formData = new FormData()
        formData.append('file', file)

        const res = await api.post('/api/common/upload', formData, {
          headers: { 'Content-Type': 'multipart/form-data' }
        })
        const data = res.data

        if (data.code === 200 || data.code === 0) {
          // 上传成功，设置图片 URL
          this.form.image = data.data || data.url || data
        } else {
          alert(data.message || data.msg || '图片上传失败')
        }
      } catch (err) {
        console.error('图片上传失败:', err)
        alert('图片上传失败，请稍后重试')
      } finally {
        this.uploading = false
      }
    },

    // ==================== 保存 ====================

    /**
     * 保存菜品（新增或编辑）
     */
    async handleSave() {
      // --- 前端验证 ---
      if (!this.form.name.trim()) {
        alert('请输入菜品名称')
        return
      }
      if (!this.form.categoryId) {
        alert('请选择所属分类')
        return
      }
      if (this.form.price === '' || this.form.price === null || Number(this.form.price) < 0) {
        alert('请输入有效的价格')
        return
      }

      this.saving = true
      try {
        // 构造请求体
        const body = {
          name: this.form.name.trim(),
          categoryId: this.form.categoryId,
          price: Number(this.form.price),
          image: this.form.image,
          description: this.form.description,
          spicyLevel: this.form.spicyLevel,
          servingSize: this.form.servingSize,
          isSeasonal: this.form.isSeasonal,
          seasonalNote: this.form.seasonalNote
        }

        let res
        if (this.isEditing) {
          // 编辑：PUT 请求
          body.id = this.editingId
          res = await api.put('/api/dish', body)
        } else {
          // 新增：POST 请求
          res = await api.post('/api/dish', body)
        }

        const data = res.data
        if (data.code === 200 || data.code === 0) {
          this.closeDialog()
          this.fetchDishes()
        } else {
          alert(data.message || data.msg || '保存失败')
        }
      } catch (err) {
        console.error('保存菜品失败:', err)
        alert('保存失败，请稍后重试')
      } finally {
        this.saving = false
      }
    },

    // ==================== 状态切换 ====================

    /**
     * 上架/下架切换
     * @param {Object} dish — 菜品对象
     */
    async handleToggleStatus(dish) {
      const action = dish.status === 1 ? '下架' : '上架'
      if (!confirm(`确认将"${dish.name}"${action}？`)) return

      try {
        const res = await api.put(`/api/dish/status/${dish.id}`, {
          status: dish.status === 1 ? 0 : 1
        })
        const data = res.data
        if (data.code === 200 || data.code === 0) {
          this.fetchDishes()
        } else {
          alert(data.message || data.msg || '操作失败')
        }
      } catch (err) {
        console.error('状态切换失败:', err)
        alert('操作失败，请稍后重试')
      }
    },

    // ==================== 删除 ====================

    /**
     * 删除菜品
     * 如果菜品有关联订单，弹出软删除提示
     * @param {Object} dish — 菜品对象
     */
    async handleDelete(dish) {
      // 检查是否有关联订单
      const hasOrders = dish.orderCount > 0 || dish.salesCount > 0
      let confirmMsg = `确认删除菜品"${dish.name}"？`
      if (hasOrders) {
        confirmMsg += '\n\n注意：该菜品已有订单记录，删除后将进行软删除（不再显示但保留历史数据）。'
      } else {
        confirmMsg += '\n删除后不可恢复。'
      }

      if (!confirm(confirmMsg)) return

      try {
        const res = await api.delete(`/api/dish/${dish.id}`)
        const data = res.data
        if (data.code === 200 || data.code === 0) {
          this.fetchDishes()
        } else {
          alert(data.message || data.msg || '删除失败')
        }
      } catch (err) {
        console.error('删除菜品失败:', err)
        alert('删除失败，请稍后重试')
      }
    },

    // ==================== 格式化辅助方法 ====================

    /**
     * 格式化日期（仅保留日期部分）
     * @param {string} dateStr — ISO 日期字符串
     * @returns {string}
     */
    formatDate(dateStr) {
      if (!dateStr) return '-'
      return dateStr.substring(0, 10)
    }
  }
}
</script>

<style scoped>
/* ========== 筛选区域 ========== */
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

.search-input {
  padding: 8px 12px;
  border: 1px solid var(--border);
  border-radius: 6px;
  font-size: 13px;
  width: 180px;
  outline: none;
}

.search-input:focus {
  border-color: var(--primary);
}

.filter-select {
  padding: 8px 10px;
  border: 1px solid var(--border);
  border-radius: 6px;
  font-size: 13px;
  outline: none;
  background: var(--white);
}

.filter-select:focus {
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

/* ========== 表格卡片 ========== */
.table-card {
  padding: 0;
  overflow: hidden;
}

/* ========== 菜品缩略图 ========== */
.dish-thumb {
  width: 60px;
  height: 60px;
  object-fit: cover;
  border-radius: 6px;
  border: 1px solid var(--border);
}

.no-image {
  display: inline-block;
  width: 60px;
  height: 60px;
  line-height: 60px;
  text-align: center;
  background-color: #f5f5f5;
  border-radius: 6px;
  font-size: 12px;
  color: var(--text-light);
  border: 1px solid var(--border);
}

/* ========== 表格单元格样式 ========== */
.dish-name-cell {
  font-weight: 500;
}

.price-cell {
  font-weight: 600;
  color: var(--danger);
}

.time-cell {
  font-size: 12px;
  color: var(--text-light);
}

.action-cell {
  white-space: nowrap;
}

.action-cell .btn {
  margin-right: 4px;
}

/* ========== 时令标记 ========== */
.seasonal-tag {
  display: inline-block;
  padding: 1px 6px;
  font-size: 11px;
  background-color: #e8f5e9;
  color: var(--primary);
  border-radius: 3px;
  font-weight: 500;
}

/* ========== 操作按钮颜色变体 ========== */
.btn-warning {
  background-color: #ff9800;
  color: #fff;
}

.btn-success {
  background-color: #4CAF50;
  color: #fff;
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
  padding-top: 40px;
  z-index: 1000;
  overflow-y: auto;
}

/* ========== 对话框卡片 ========== */
.dialog-card {
  background-color: var(--white);
  border-radius: 12px;
  width: 100%;
  max-width: 560px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.16);
  margin-bottom: 40px;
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
  max-height: 60vh;
  overflow-y: auto;
}

/* 对话框底部 */
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding: 16px 24px;
  border-top: 1px solid var(--border);
}

/* ========== 表单必填标记 ========== */
.required {
  color: var(--danger);
}

/* ========== 图片上传区域 ========== */
.upload-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
}

.file-input {
  display: none;
}

.upload-status {
  font-size: 13px;
  color: var(--text-light);
}

.image-preview {
  display: block;
  width: 120px;
  height: 120px;
  object-fit: cover;
  border-radius: 8px;
  border: 1px solid var(--border);
}

/* ========== 复选框标签 ========== */
.form-check {
  display: flex;
  align-items: center;
}

.check-label {
  display: flex !important;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  font-weight: normal !important;
  color: var(--text) !important;
}

.check-label input[type="checkbox"] {
  width: 16px;
  height: 16px;
  accent-color: var(--primary);
}

/* ========== 空状态辅助文字 ========== */
.empty-sub {
  font-size: 13px;
  margin-top: 6px;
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

  .dialog-card {
    margin: 10px;
    max-width: none;
  }
}
</style>
