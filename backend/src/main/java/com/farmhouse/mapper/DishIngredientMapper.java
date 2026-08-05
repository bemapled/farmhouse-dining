package com.farmhouse.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.farmhouse.entity.DishIngredient;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 菜品食材数据访问层
 * 管理菜品与食材的关联关系
 */
@Mapper
public interface DishIngredientMapper extends BaseMapper<DishIngredient> {

    /**
     * 根据菜品ID查询该菜品关联的所有食材列表
     *
     * @param dishId 菜品主键ID
     * @return 该菜品下所有食材的列表
     */
    @Select("SELECT * FROM dish_ingredient WHERE dish_id = #{dishId}")
    List<DishIngredient> selectByDishId(@Param("dishId") Long dishId);
}
