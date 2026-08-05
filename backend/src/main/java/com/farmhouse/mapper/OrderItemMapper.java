package com.farmhouse.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.farmhouse.entity.OrderItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 订单明细数据访问层
 * 管理订单中每个菜品项的查询
 */
@Mapper
public interface OrderItemMapper extends BaseMapper<OrderItem> {

    /**
     * 根据订单ID查询该订单下所有菜品明细
     *
     * @param orderId 订单主键ID
     * @return 该订单包含的所有订单明细列表
     */
    @Select("SELECT * FROM order_item WHERE order_id = #{orderId}")
    List<OrderItem> selectByOrderId(@Param("orderId") Long orderId);
}
