package com.farmhouse.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 菜品实体类
 * <p>
 * 对应数据库中的 dish 表，存储农家院可预订的所有菜品信息。
 * 支持菜品分类、辣度分级、时令标记、上下架管理以及逻辑删除。
 * 使用 MyBatis-Plus 的 @TableLogic 实现逻辑删除，数据不真正从数据库移除。
 */
@Data
@TableName("dish")
public class Dish {

    /**
     * 菜品主键ID
     * 使用雪花算法（ASSIGN_ID）自动生成全局唯一ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 菜品名称
     * 例如：铁锅炖大鹅、农家小炒肉、地三鲜等
     */
    private String name;

    /**
     * 菜品所属分类ID
     * 关联 dish_category 表的主键，用于按分类筛选菜品
     */
    private Long categoryId;

    /**
     * 菜品单价
     * 使用 BigDecimal 确保金额计算的精度，避免浮点数运算误差
     */
    private BigDecimal price;

    /**
     * 菜品图片URL
     * 存储菜品展示图片的访问地址，用于前端菜品列表和详情页展示
     */
    private String image;

    /**
     * 菜品描述
     * 详细介绍菜品的口味、食材、特色等，帮助顾客了解菜品
     */
    private String description;

    /**
     * 辣度等级
     * 0：不辣（适合不吃辣的顾客）
     * 1：微辣（轻微的辣味，大多数人都能接受）
     * 2：中辣（明显的辣味，需有一定吃辣能力）
     * 3：特辣（强烈的辣味，仅适合吃辣爱好者）
     */
    private Integer spicyLevel;

    /**
     * 份量/规格
     * 描述菜品的份量信息，例如：小份、中份、大份，或适合X人食用
     */
    private String servingSize;

    /**
     * 是否时令菜品
     * 1：是（仅在特定季节供应，如春季野菜、秋季河蟹）
     * 0：否（全年常规供应的菜品）
     */
    private Integer isSeasonal;

    /**
     * 时令说明
     * 当时令菜品(isSeasonal=1)时，说明具体的供应季节或时间范围
     * 例如：每年3-5月供应、秋季限定等
     */
    private String seasonalNote;

    /**
     * 菜品上下架状态
     * 1：已上架（前端展示，顾客可下单）
     * 0：已下架（前端不展示，顾客无法下单）
     */
    private Integer status;

    /**
     * 菜品累计销量
     * 记录该菜品的历史销售总份数，用于热门推荐和销售统计
     */
    private Integer salesCount;

    /**
     * 逻辑删除标记
     * 使用 MyBatis-Plus 的 @TableLogic 注解
     * 0：未删除（正常数据），1：已删除（查询时自动过滤）
     * 删除操作会自动转为 UPDATE 语句，将本字段更新为 1
     */
    @TableLogic
    private Integer isDeleted;

    /**
     * 菜品创建时间
     * 由 MyBatis-Plus 在插入数据时自动填充当前时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 菜品信息最后更新时间
     * 由 MyBatis-Plus 在插入和更新时自动填充当前时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /**
     * 菜品食材构成列表（非数据库字段，仅用于数据传输）
     * 查询菜品详情时动态组装，不映射到数据库表
     */
    @TableField(exist = false)
    private List<DishIngredient> ingredients;
}
