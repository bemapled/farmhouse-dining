package com.farmhouse.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 菜品食材实体类
 * <p>
 * 对应数据库中的 dish_ingredient 表，记录每道菜品所使用的食材及其用量。
 * 一个菜品可以关联多条食材记录，用于向顾客展示菜品的食材构成，
 * 方便有食物过敏或饮食偏好的顾客进行选择。
 */
@Data
@TableName("dish_ingredient")
public class DishIngredient {

    /**
     * 食材记录主键ID
     * 使用雪花算法（ASSIGN_ID）自动生成全局唯一ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 关联的菜品ID
     * 对应 dish 表的主键，表示该食材属于哪道菜品
     */
    private Long dishId;

    /**
     * 食材名称
     * 例如：土豆、五花肉、青椒、大葱、生姜等
     */
    private String ingredientName;

    /**
     * 食材用量
     * 使用 BigDecimal 支持小数精度，例如：0.5（半斤）、1.5（一斤半）
     */
    private BigDecimal quantity;

    /**
     * 食材用量单位
     * 例如：斤、克、个、根、勺、毫升等
     */
    private String unit;
}
