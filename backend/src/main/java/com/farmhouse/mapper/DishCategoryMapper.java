package com.farmhouse.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.farmhouse.entity.DishCategory;
import org.apache.ibatis.annotations.Mapper;

/**
 * 菜品分类数据访问层
 * 继承BaseMapper获得基础CRUD能力
 */
@Mapper
public interface DishCategoryMapper extends BaseMapper<DishCategory> {
    // BaseMapper 已提供完整的单表CRUD操作，无需额外定义
}
