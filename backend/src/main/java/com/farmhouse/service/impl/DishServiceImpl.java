package com.farmhouse.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.farmhouse.entity.Dish;
import com.farmhouse.entity.DishIngredient;
import com.farmhouse.entity.OrderItem;
import com.farmhouse.exception.BusinessException;
import com.farmhouse.mapper.DishIngredientMapper;
import com.farmhouse.mapper.DishMapper;
import com.farmhouse.mapper.OrderItemMapper;
import com.farmhouse.service.DishService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 菜品服务实现类
 * 处理菜品的增删改查、状态管理及食材关联维护
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DishServiceImpl implements DishService {

    /** 菜品数据访问层 */
    private final DishMapper dishMapper;

    /** 菜品食材数据访问层 */
    private final DishIngredientMapper dishIngredientMapper;

    /** 订单明细数据访问层（用于判断菜品是否已有订单引用） */
    private final OrderItemMapper orderItemMapper;

    /**
     * 分页查询菜品列表
     * 调用DishMapper.selectPageWithCategory进行动态条件查询，
     * sortBy参数映射为SQL排序规则：price_asc→价格升序，price_desc→价格降序，sales_desc→销量降序
     *
     * @param pageNum    当前页码（从1开始）
     * @param pageSize   每页记录数
     * @param categoryId 菜品分类ID（可选）
     * @param name       菜品名称关键词（可选）
     * @param status     菜品状态（可选）
     * @param isSeasonal 是否时令（可选）
     * @param sortBy     排序方式（可选）
     * @return 包含分类名称的菜品分页结果
     */
    @Override
    public Page<Map<String, Object>> getPage(int pageNum, int pageSize, Long categoryId,
                                              String name, Integer status, Integer isSeasonal, String sortBy) {
        // 构建MyBatis-Plus分页对象
        Page<Dish> page = new Page<>(pageNum, pageSize);
        // 调用Mapper的自定义动态SQL方法，LEFT JOIN分类表获取分类名称
        return dishMapper.selectPageWithCategory(page, categoryId, name, status, isSeasonal, sortBy);
    }

    /**
     * 根据ID查询菜品详情
     * 同时查询菜品基本信息和关联的食材列表，合并后返回
     *
     * @param id 菜品主键ID
     * @return 包含食材列表的菜品实体
     * @throws BusinessException 菜品不存在时抛出
     */
    @Override
    public Dish getById(Long id) {
        // 查询菜品基本信息
        Dish dish = dishMapper.selectById(id);
        if (dish == null) {
            throw new BusinessException("菜品不存在");
        }
        // 查询该菜品关联的食材列表，设置到菜品实体中
        List<DishIngredient> ingredients = dishIngredientMapper.selectByDishId(id);
        dish.setIngredients(ingredients);
        return dish;
    }

    /**
     * 新增菜品
     * 保存菜品基本信息后，批量保存食材关联关系
     * 整个操作在一个事务中完成，保证数据一致性
     *
     * @param dish 菜品实体（含食材列表）
     * @return 保存后的菜品实体（含自增主键ID）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Dish add(Dish dish) {
        // 设置默认值和创建时间
        if (dish.getStatus() == null) {
            dish.setStatus(1); // 默认上架
        }
        if (dish.getIsSeasonal() == null) {
            dish.setIsSeasonal(0); // 默认非时令
        }
        dish.setCreateTime(LocalDateTime.now());
        dish.setUpdateTime(LocalDateTime.now());

        // 保存菜品基本信息
        dishMapper.insert(dish);

        // 批量保存食材关联：为每个食材设置关联的菜品ID后批量插入
        if (!CollectionUtils.isEmpty(dish.getIngredients())) {
            for (DishIngredient ingredient : dish.getIngredients()) {
                ingredient.setDishId(dish.getId());
            }
            // 批量插入食材数据
            for (DishIngredient ingredient : dish.getIngredients()) {
                dishIngredientMapper.insert(ingredient);
            }
        }

        log.info("菜品新增成功：dishId={}, name={}", dish.getId(), dish.getName());
        return dish;
    }

    /**
     * 更新菜品信息
     * 先更新菜品基本信息，再删除旧食材关联后重新批量插入新食材
     *
     * @param dish 菜品实体（含更新后的字段和食材列表）
     * @return 更新后的菜品实体
     * @throws BusinessException 菜品不存在时抛出
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Dish update(Dish dish) {
        // 校验菜品是否存在
        Dish existDish = dishMapper.selectById(dish.getId());
        if (existDish == null) {
            throw new BusinessException("菜品不存在");
        }

        // 更新基本信息
        dish.setUpdateTime(LocalDateTime.now());
        dishMapper.updateById(dish);

        // 更新食材关联：先删除旧关联，再批量插入新关联
        LambdaQueryWrapper<DishIngredient> deleteWrapper = Wrappers.lambdaQuery();
        deleteWrapper.eq(DishIngredient::getDishId, dish.getId());
        dishIngredientMapper.delete(deleteWrapper);

        if (!CollectionUtils.isEmpty(dish.getIngredients())) {
            for (DishIngredient ingredient : dish.getIngredients()) {
                ingredient.setDishId(dish.getId());
                dishIngredientMapper.insert(ingredient);
            }
        }

        log.info("菜品更新成功：dishId={}", dish.getId());
        return dish;
    }

    /**
     * 删除菜品
     * 若菜品状态不是下架（status != 0），不允许删除
     * 若菜品已有订单引用，执行逻辑删除（设置为下架）而非物理删除
     * 若菜品无订单引用且已下架，执行物理删除
     *
     * @param id 菜品主键ID
     * @throws BusinessException 菜品不存在或状态不允许删除时抛出
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Dish dish = dishMapper.selectById(id);
        if (dish == null) {
            throw new BusinessException("菜品不存在");
        }

        // 只有已下架的菜品才允许删除操作
        if (dish.getStatus() != 0) {
            throw new BusinessException("请先下架菜品后再删除");
        }

        // 检查是否有订单引用了该菜品
        LambdaQueryWrapper<OrderItem> orderItemWrapper = Wrappers.lambdaQuery();
        orderItemWrapper.eq(OrderItem::getDishId, id);
        Long orderItemCount = orderItemMapper.selectCount(orderItemWrapper);

        if (orderItemCount != null && orderItemCount > 0) {
            // 有订单引用，执行逻辑删除：仅标记为不可用状态
            dish.setStatus(-1); // -1 表示已删除/不可用
            dish.setUpdateTime(LocalDateTime.now());
            dishMapper.updateById(dish);
            log.info("菜品存在订单引用，执行逻辑删除：dishId={}", id);
        } else {
            // 无订单引用，执行物理删除：删除菜品及关联食材
            dishMapper.deleteById(id);
            LambdaQueryWrapper<DishIngredient> ingredientWrapper = Wrappers.lambdaQuery();
            ingredientWrapper.eq(DishIngredient::getDishId, id);
            dishIngredientMapper.delete(ingredientWrapper);
            log.info("菜品物理删除成功：dishId={}", id);
        }
    }

    /**
     * 切换菜品上架/下架状态
     * 直接设置为传入的目标状态值
     *
     * @param id     菜品主键ID
     * @param status 目标状态（0=下架 1=上架）
     * @throws BusinessException 菜品不存在时抛出
     */
    @Override
    public void updateStatus(Long id, Integer status) {
        Dish dish = dishMapper.selectById(id);
        if (dish == null) {
            throw new BusinessException("菜品不存在");
        }
        dish.setStatus(status);
        dish.setUpdateTime(LocalDateTime.now());
        dishMapper.updateById(dish);
        log.info("菜品状态更新成功：dishId={}, status={}", id, status);
    }
}
