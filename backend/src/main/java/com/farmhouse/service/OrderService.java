package com.farmhouse.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.farmhouse.dto.OrderSubmitDto;
import com.farmhouse.entity.Orders;

import java.util.List;
import java.util.Map;

/**
 * 订单服务接口
 * 定义订单从提交到完成的完整生命周期管理
 */
public interface OrderService {

    /**
     * 提交订单
     * 从Redis读取当前用户购物车数据，生成订单及订单明细
     *
     * @param dto 订单提交信息（就餐日期、时间、人数、联系方式等）
     * @return 创建成功的订单实体
     */
    Orders submit(OrderSubmitDto dto);

    /**
     * 分页查询订单列表
     * 普通顾客只能查看自己的订单，管理员可查看全部
     *
     * @param pageNum   当前页码
     * @param pageSize  每页数量
     * @param userId    用户ID筛选（管理员用，可选）
     * @param status    订单状态筛选（可选）
     * @param orderNo   订单编号搜索（可选）
     * @param startDate 开始日期（可选）
     * @param endDate   结束日期（可选）
     * @return 包含用户信息的订单分页数据
     */
    Page<Map<String, Object>> getPage(int pageNum, int pageSize, Long userId, String status,
                                       String orderNo, String startDate, String endDate);

    /**
     * 根据ID查询订单详情（含订单明细）
     *
     * @param id 订单主键ID
     * @return 包含订单明细列表的订单完整信息
     */
    Orders getById(Long id);

    /**
     * 取消订单
     * 仅在订单状态非COOKING和COMPLETED时允许取消
     *
     * @param id     订单主键ID
     * @param reason 取消原因
     */
    void cancel(Long id, String reason);

    /**
     * 商家确认订单
     * 将订单状态从PENDING_CONFIRM变更为CONFIRMED
     *
     * @param id 订单主键ID
     */
    void confirm(Long id);

    /**
     * 顾客确认订单
     * 顾客确认自己提交的预订订单，将订单状态从PENDING_CONFIRM变更为CONFIRMED。
     * 仅允许订单本人操作，且订单必须处于待确认状态。
     *
     * @param id 订单主键ID
     */
    void customerConfirm(Long id);

    /**
     * 订单开始烹饪
     * 将订单状态从CONFIRMED变更为COOKING
     *
     * @param id 订单主键ID
     */
    void cooking(Long id);

    /**
     * 订单完成
     * 将订单状态从COOKING变更为COMPLETED，并更新各菜品的销量统计
     *
     * @param id 订单主键ID
     */
    void complete(Long id);

    /**
     * 查询厨房待制作队列
     * 查询所有状态为CONFIRMED或COOKING的订单，按创建时间升序排列
     *
     * @return 厨房队列中的订单列表（含订单明细）
     */
    List<Orders> kitchenQueue();
}
