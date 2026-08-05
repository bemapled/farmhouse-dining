/**
 * api/upload.js — 文件上传相关 API 接口
 *
 * 本模块封装文件上传功能，用于上传菜品图片、二维码等资源文件。
 * 上传使用 multipart/form-data 格式，通过 FormData 对象提交。
 *
 * 使用场景：
 * - 管理员新增/编辑菜品时上传菜品封面图片
 * - 上传其他业务所需的图片资源
 */

// 导入配置好的 Axios 实例
import apiClient from './index'

/**
 * 上传文件到服务器
 *
 * 将本地文件以 FormData 格式发送到后端统一上传接口。
 * 后端会保存文件并返回文件的访问 URL。
 *
 * @param {File}   file — 要上传的文件对象（来自 <input type="file"> 或拖拽事件的 File 对象）
 * @param {string} type — 文件用途类型标识，后端据此决定存储路径和命名规则。
 *                        例如：'dish' = 菜品图片, 'avatar' = 用户头像
 * @returns {Promise}   — 返回上传结果，通常包含文件的访问 URL
 *
 * 调用示例：
 *   const file = event.target.files[0]  // 获取用户选择的文件
 *   const result = await uploadFile(file, 'dish')
 *   console.log(result.data.url)         // 文件在线访问地址
 */
export function uploadFile(file, type) {
  // 创建 FormData 对象，用于以 multipart/form-data 格式提交文件
  const formData = new FormData()

  // 将文件对象添加到 FormData 中
  // 'file' 是后端期望的字段名（与后端 Controller 中的 @RequestParam 名称对应）
  formData.append('file', file)

  // 将文件类型标识也添加到 FormData，后端据此区分处理逻辑
  formData.append('type', type)

  // 发送 POST 请求上传文件
  // 注意：需要显式设置 Content-Type 为 multipart/form-data，
  // Axios 会自动根据 FormData 对象设置正确的 Content-Type 和 boundary
  return apiClient.post('/api/common/upload', formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}
