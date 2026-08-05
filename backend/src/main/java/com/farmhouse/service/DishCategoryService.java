package com.farmhouse.service;

import com.farmhouse.entity.DishCategory;

import java.util.List;

/**
 * 菜品分类服务接口
 * 定义菜品分类的CRUD操作
 */
public interface DishCategoryService {

    /**
     * 查询所有菜品分类列表
     *
     * @return 所有分类的列表（按排序字段升序排列）
     */
    List<DishCategory> list();

    /**
     * 新增菜品分类
     *
     * @param dishCategory 分类实体
     * @return 保存后的分类实体
     */
    DishCategory add(DishCategory dishCategory);

    /**
     * 更新菜品分类信息
     *
     * @param dishCategory 分类实体（含待更新的字段）
     * @return 更新后的分类实体
     */
    DishCategory update(DishCategory dishCategory);

    /**
     * 删除菜品分类
     * 若该分类下仍有菜品引用，不允许删除并返回409冲突状态
     *
     * @param id 分类主键ID
     */
    void delete(Long id);
}
