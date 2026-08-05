package com.farmhouse.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.farmhouse.entity.Dish;
import com.farmhouse.entity.DishCategory;
import com.farmhouse.exception.BusinessException;
import com.farmhouse.mapper.DishCategoryMapper;
import com.farmhouse.mapper.DishMapper;
import com.farmhouse.service.DishCategoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 菜品分类服务实现类
 * 处理分类的增删改查，删除时校验菜品引用关系
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DishCategoryServiceImpl implements DishCategoryService {

    /** 菜品分类数据访问层 */
    private final DishCategoryMapper dishCategoryMapper;

    /** 菜品数据访问层（用于检查分类下是否有关联菜品） */
    private final DishMapper dishMapper;

    /**
     * 查询所有菜品分类
     * 按排序字段升序返回，用于前端分类导航展示
     *
     * @return 所有菜品分类列表
     */
    @Override
    public List<DishCategory> list() {
        // 按sort字段升序排列
        LambdaQueryWrapper<DishCategory> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.orderByAsc(DishCategory::getSort);
        List<DishCategory> categories = dishCategoryMapper.selectList(queryWrapper);

        // 为每个分类统计其下的菜品数量（排除已逻辑删除的菜品），用于分类管理页面展示
        for (DishCategory category : categories) {
            LambdaQueryWrapper<Dish> dishWrapper = Wrappers.lambdaQuery();
            dishWrapper.eq(Dish::getCategoryId, category.getId());
            Long count = dishMapper.selectCount(dishWrapper);
            category.setDishCount(count == null ? 0 : count.intValue());
        }
        return categories;
    }

    /**
     * 新增菜品分类
     *
     * @param dishCategory 分类实体
     * @return 保存后的分类（含自增主键ID）
     */
    @Override
    public DishCategory add(DishCategory dishCategory) {
        dishCategoryMapper.insert(dishCategory);
        log.info("菜品分类新增成功：id={}, name={}", dishCategory.getId(), dishCategory.getName());
        return dishCategory;
    }

    /**
     * 更新菜品分类
     *
     * @param dishCategory 分类实体（含待更新字段）
     * @return 更新后的分类实体
     * @throws BusinessException 分类不存在时抛出
     */
    @Override
    public DishCategory update(DishCategory dishCategory) {
        DishCategory exist = dishCategoryMapper.selectById(dishCategory.getId());
        if (exist == null) {
            throw new BusinessException("分类不存在");
        }
        dishCategoryMapper.updateById(dishCategory);
        log.info("菜品分类更新成功：id={}", dishCategory.getId());
        return dishCategory;
    }

    /**
     * 删除菜品分类
     * 删除前检查该分类下是否仍有菜品引用，若有则不允许删除（返回409冲突）
     *
     * @param id 分类主键ID
     * @throws BusinessException 分类不存在或存在菜品引用时抛出
     */
    @Override
    public void delete(Long id) {
        DishCategory dishCategory = dishCategoryMapper.selectById(id);
        if (dishCategory == null) {
            throw new BusinessException("分类不存在");
        }

        // 检查该分类下是否仍有菜品引用
        LambdaQueryWrapper<Dish> dishWrapper = Wrappers.lambdaQuery();
        dishWrapper.eq(Dish::getCategoryId, id);
        Long dishCount = dishMapper.selectCount(dishWrapper);

        if (dishCount != null && dishCount > 0) {
            // 存在菜品引用，抛出409冲突异常，不允许删除
            throw new BusinessException("该分类下还有" + dishCount + "个菜品，无法删除");
        }

        // 无引用，安全删除
        dishCategoryMapper.deleteById(id);
        log.info("菜品分类删除成功：id={}, name={}", id, dishCategory.getName());
    }
}
