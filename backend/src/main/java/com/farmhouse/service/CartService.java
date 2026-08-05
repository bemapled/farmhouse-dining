package com.farmhouse.service;

import com.farmhouse.service.impl.CartServiceImpl.CartItemVO;

import java.util.List;
import java.util.Map;

/**
 * 购物车服务接口
 * 基于Redis实现购物车的增删改查操作
 */
public interface CartService {

    /**
     * 添加菜品到购物车
     * 若菜品已存在于购物车中，则累加数量；否则新增一项
     *
     * @param dishId   菜品ID
     * @param quantity 数量
     * @param remark   备注（如口味要求等）
     */
    void add(Long dishId, Integer quantity, String remark);

    /**
     * 获取当前用户的购物车列表
     * 返回所有购物项、总数量和总金额
     *
     * @return 包含items（购物项列表）、totalCount（总数量）、totalAmount（总金额）的Map
     */
    Map<String, Object> list();

    /**
     * 更新购物车中某项菜品的数量和备注
     * 若数量设为0，则自动移除该项
     *
     * @param dishId   菜品ID
     * @param quantity 新数量
     * @param remark   新备注
     */
    void update(Long dishId, Integer quantity, String remark);

    /**
     * 从购物车中移除指定菜品
     *
     * @param dishId 菜品ID
     */
    void remove(Long dishId);

    /**
     * 清空当前用户的购物车
     * 删除Redis中对应的购物车key
     */
    void clear();
}
