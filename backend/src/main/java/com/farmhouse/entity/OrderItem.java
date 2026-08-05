package com.farmhouse.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 订单明细实体类
 * <p>
 * 对应数据库中的 order_item 表，存储每个订单中所包含的菜品明细。
 * 菜品名称和单价采用快照方式存储（下单时的值），
 * 即使后续菜品信息发生变更，已生成订单的明细数据也不受影响。
 * 一个订单（orders）可以包含多条订单明细（order_item）。
 */
@Data
@TableName("order_item")
public class OrderItem {

    /**
     * 订单明细主键ID
     * 使用雪花算法（ASSIGN_ID）自动生成全局唯一ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 所属订单ID
     * 关联 orders 表的主键，表示该明细属于哪个订单
     */
    private Long orderId;

    /**
     * 关联菜品ID
     * 关联 dish 表的主键，用于追溯原始菜品信息
     */
    private Long dishId;

    /**
     * 菜品名称快照
     * 下单时 dish 表中该菜品的名称，以快照形式保存
     * 即使后续菜品改名，此处记录的名称不受影响，保证历史订单的可追溯性
     */
    private String name;

    /**
     * 菜品单价快照
     * 下单时 dish 表中该菜品的单价，以快照形式保存
     * 即使后续菜品调价，此处记录的价格不受影响，保证历史订单金额的准确性
     */
    private BigDecimal price;

    /**
     * 菜品数量
     * 该菜品在订单中点了几份
     */
    private Integer quantity;

    /**
     * 小计金额
     * 计算公式：price（单价快照） × quantity（数量）
     * 方便前端直接展示每行明细的小计，无需重复计算
     */
    private BigDecimal subtotal;

    /**
     * 菜品备注
     * 顾客针对该道菜品的特殊要求
     * 例如：不要香菜、微辣、少放盐等
     */
    private String remark;
}
