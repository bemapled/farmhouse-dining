package com.farmhouse.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 菜品分类实体类
 * <p>
 * 对应数据库中的 dish_category 表，用于对菜品进行分组管理。
 * 常见分类如：热菜、凉菜、汤羹、主食、饮品、特色农家菜等。
 * 通过 sort 字段控制分类在前端的展示顺序。
 */
@Data
@TableName("dish_category")
public class DishCategory {

    /**
     * 分类主键ID
     * 使用雪花算法（ASSIGN_ID）自动生成全局唯一ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 分类名称
     * 例如：热菜、凉菜、汤羹、主食、饮品、特色农家菜
     * 用于前端菜品列表的分组标题展示
     */
    private String name;

    /**
     * 排序值
     * 数值越小，排序越靠前，用于控制分类在前端菜单中的展示顺序
     * 例如：热菜sort=1排在最前，饮品sort=5排在后面
     */
    private Integer sort;

    /**
     * 分类状态
     * 1：启用（前端展示该分类及其下的菜品）
     * 0：禁用（前端隐藏该分类及其下的菜品）
     */
    private Integer status;

    /**
     * 该分类下的菜品数量
     * 非数据库字段，由 Service 层查询填充，用于分类管理页面展示
     */
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private Integer dishCount;
}
