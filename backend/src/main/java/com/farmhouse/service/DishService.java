package com.farmhouse.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.farmhouse.entity.Dish;

import java.util.Map;

/**
 * 菜品服务接口
 * 定义菜品的CRUD、状态管理及分页查询能力
 */
public interface DishService {

    /**
     * 分页查询菜品列表（支持动态筛选和排序）
     *
     * @param pageNum    当前页码
     * @param pageSize   每页数量
     * @param categoryId 菜品分类ID（可选）
     * @param name       菜品名称模糊搜索（可选）
     * @param status     菜品状态筛选（可选，0=下架 1=上架）
     * @param isSeasonal 是否时令菜品（可选，0=否 1=是）
     * @param sortBy     排序方式（price_asc / price_desc / sales_desc）
     * @return 包含分类名称的菜品分页数据
     */
    Page<Map<String, Object>> getPage(int pageNum, int pageSize, Long categoryId, String name,
                                       Integer status, Integer isSeasonal, String sortBy);

    /**
     * 根据ID查询菜品详情（含食材列表）
     *
     * @param id 菜品主键ID
     * @return 包含食材列表的菜品完整信息
     */
    Dish getById(Long id);

    /**
     * 新增菜品
     * 保存菜品基本信息及其关联的食材列表
     *
     * @param dish 菜品实体（含食材列表ingredients字段）
     * @return 保存后的菜品实体
     */
    Dish add(Dish dish);

    /**
     * 更新菜品信息
     * 更新菜品基本字段及食材关联关系
     *
     * @param dish 菜品实体（含更新后的食材列表）
     * @return 更新后的菜品实体
     */
    Dish update(Dish dish);

    /**
     * 删除菜品
     * 若菜品有关联订单则执行逻辑删除（修改状态而非物理删除）
     *
     * @param id 菜品主键ID
     */
    void delete(Long id);

    /**
     * 切换菜品上架/下架状态
     * 经典toggle：当前为0则置为1，当前为1则置为0
     *
     * @param id     菜品主键ID
     * @param status 目标状态（0=下架 1=上架）
     */
    void updateStatus(Long id, Integer status);
}
