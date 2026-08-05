package com.farmhouse.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.farmhouse.config.LoginInterceptor;
import com.farmhouse.dto.OrderSubmitDto;
import com.farmhouse.entity.Dish;
import com.farmhouse.entity.OrderItem;
import com.farmhouse.entity.Orders;
import com.farmhouse.exception.BusinessException;
import com.farmhouse.mapper.DishMapper;
import com.farmhouse.mapper.OrderItemMapper;
import com.farmhouse.mapper.OrderMapper;
import com.farmhouse.service.CartService;
import com.farmhouse.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 订单服务实现类
 * 管理订单从提交、确认、烹饪到完成的完整生命周期
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    /** 订单数据访问层 */
    private final OrderMapper orderMapper;

    /** 订单明细数据访问层 */
    private final OrderItemMapper orderItemMapper;

    /** 菜品数据访问层（用于查询菜品信息、更新销量） */
    private final DishMapper dishMapper;

    /** 购物车服务（用于提交订单时读取购物车数据） */
    private final CartService cartService;

    /** Redis模板（用于读取购物车原始数据） */
    private final StringRedisTemplate stringRedisTemplate;

    /** Jackson ObjectMapper，用于购物车JSON反序列化 */
    private final ObjectMapper objectMapper;

    /** 购物车Redis Key前缀 */
    private static final String CART_KEY_PREFIX = "cart:";

    /**
     * 判断当前登录用户是否为管理员或员工角色
     *
     * @return true表示是管理员或员工，false表示是普通顾客
     */
    private boolean isAdminOrStaff() {
        String role = LoginInterceptor.getCurrentUserRole();
        return "ADMIN".equals(role) || "STAFF".equals(role);
    }

    /**
     * 提交订单
     * 1. 从Redis读取当前用户购物车数据
     * 2. 生成订单编号（格式：NL + yyyyMMddHHmmss + 4位随机数）
     * 3. 计算订单总金额
     * 4. 创建订单主表和明细表记录
     * 5. 清空购物车
     *
     * @param dto 订单提交信息
     * @return 创建成功的订单实体
     * @throws BusinessException 购物车为空时抛出
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Orders submit(OrderSubmitDto dto) {
        Long currentUserId = LoginInterceptor.getCurrentUserId();

        // 读取购物车数据
        String cartKey = CART_KEY_PREFIX + currentUserId;
        String cartJson = stringRedisTemplate.opsForValue().get(cartKey);
        if (cartJson == null || cartJson.isEmpty()) {
            throw new BusinessException("购物车为空，无法提交订单");
        }

        // 反序列化购物车项（使用 Jackson）
        List<CartServiceImpl.CartItemVO> cartItems;
        try {
            cartItems = objectMapper.readValue(cartJson,
                    new TypeReference<List<CartServiceImpl.CartItemVO>>() {});
        } catch (Exception e) {
            log.error("购物车数据解析失败", e);
            throw new BusinessException("购物车数据异常，请重新添加菜品");
        }
        if (CollectionUtils.isEmpty(cartItems)) {
            throw new BusinessException("购物车为空，无法提交订单");
        }

        // 生成订单编号：NL + 年月日时分秒 + 4位随机数
        String dateTimeStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        int randomNum = ThreadLocalRandom.current().nextInt(1000, 10000);
        String orderNo = "NL" + dateTimeStr + randomNum;

        // 计算订单总金额：所有购物项小计之和
        BigDecimal totalAmount = cartItems.stream()
                .map(CartServiceImpl.CartItemVO::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 创建订单主表记录
        Orders order = new Orders();
        order.setOrderNo(orderNo);
        order.setUserId(currentUserId);
        // 将前端传来的日期字符串转换为 LocalDate
        order.setDineDate(java.time.LocalDate.parse(dto.getDineDate()));
        order.setDineTime(dto.getDineTime());
        order.setGuestCount(dto.getGuestCount());
        order.setTableType(dto.getTableType());
        order.setContactName(dto.getContactName());
        order.setContactPhone(dto.getContactPhone());
        order.setRemark(dto.getRemark());
        order.setStatus("PENDING_CONFIRM"); // 初始状态：待确认
        order.setTotalAmount(totalAmount);
        order.setPayAmount(totalAmount); // 无优惠时实付等于总金额
        order.setCreateTime(LocalDateTime.now());
        order.setUpdateTime(LocalDateTime.now());

        // 保存订单主表
        orderMapper.insert(order);

        // 创建订单明细记录（每个购物车项对应一条明细）
        for (CartServiceImpl.CartItemVO cartItem : cartItems) {
            OrderItem orderItem = new OrderItem();
            orderItem.setOrderId(order.getId());
            orderItem.setDishId(cartItem.getDishId());
            orderItem.setName(cartItem.getName());
            orderItem.setPrice(cartItem.getPrice());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setSubtotal(cartItem.getSubtotal());
            orderItem.setRemark(cartItem.getRemark());
            orderItemMapper.insert(orderItem);
        }

        // 清空购物车
        cartService.clear();

        log.info("订单提交成功：orderNo={}, userId={}, totalAmount={}", orderNo, currentUserId, totalAmount);
        return order;
    }

    /**
     * 分页查询订单列表
     * 普通顾客只能查看自己的订单（强制设置userId为当前用户ID）
     * 管理员和员工可查看全部订单，支持多条件筛选
     *
     * @param pageNum   当前页码
     * @param pageSize  每页数量
     * @param userId    用户ID（顾客不可指定，由系统自动设置）
     * @param status    订单状态
     * @param orderNo   订单编号
     * @param startDate 开始日期
     * @param endDate   结束日期
     * @return 包含用户信息的订单分页数据
     */
    @Override
    public Page<Map<String, Object>> getPage(int pageNum, int pageSize, Long userId, String status,
                                              String orderNo, String startDate, String endDate) {
        // 权限控制：普通顾客只能查看自己的订单
        if (!isAdminOrStaff()) {
            userId = LoginInterceptor.getCurrentUserId();
        }

        // 构建分页对象
        Page<Orders> page = new Page<>(pageNum, pageSize);
        // 调用Mapper的自定义动态SQL方法，LEFT JOIN用户表获取用户信息
        return orderMapper.selectPageWithUser(page, userId, status, orderNo, startDate, endDate);
    }

    /**
     * 根据ID查询订单详情
     * 同时查询订单基本信息和订单明细列表
     * 普通顾客只能查看自己的订单，管理员不受限制
     *
     * @param id 订单主键ID
     * @return 包含订单明细列表的订单完整信息
     * @throws BusinessException 订单不存在或无权查看时抛出
     */
    @Override
    public Orders getById(Long id) {
        Orders order = orderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }

        // 权限校验：普通顾客只能查看自己的订单
        if (!isAdminOrStaff() && !order.getUserId().equals(LoginInterceptor.getCurrentUserId())) {
            throw new BusinessException("无权查看该订单");
        }

        // 查询订单明细列表
        List<OrderItem> orderItems = orderItemMapper.selectByOrderId(id);
        order.setOrderItems(orderItems);

        return order;
    }

    /**
     * 取消订单
     * 仅当订单状态不是COOKING（烹饪中）或COMPLETED（已完成）时允许取消
     *
     * @param id     订单主键ID
     * @param reason 取消原因
     * @throws BusinessException 订单不存在、无权操作或状态不允许时抛出
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long id, String reason) {
        Orders order = orderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }

        // 权限校验
        if (!isAdminOrStaff() && !order.getUserId().equals(LoginInterceptor.getCurrentUserId())) {
            throw new BusinessException("无权操作该订单");
        }

        // 状态校验：已进入烹饪或已完成状态后不允许取消
        if ("COOKING".equals(order.getStatus()) || "COMPLETED".equals(order.getStatus())) {
            throw new BusinessException("当前订单状态不允许取消");
        }

        // 更新订单状态为已取消
        order.setStatus("CANCELLED");
        order.setCancelReason(reason);
        order.setCancelTime(LocalDateTime.now());
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);

        log.info("订单取消成功：orderId={}, reason={}", id, reason);
    }

    /**
     * 商家确认订单
     * 将订单状态从PENDING_CONFIRM（待确认）变更为CONFIRMED（已确认）
     *
     * @param id 订单主键ID
     * @throws BusinessException 订单不存在或状态不匹配时抛出
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirm(Long id) {
        Orders order = orderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }

        // 校验当前状态必须为待确认
        if (!"PENDING_CONFIRM".equals(order.getStatus())) {
            throw new BusinessException("当前订单状态不允许确认操作");
        }

        // 更新状态并记录确认时间
        order.setStatus("CONFIRMED");
        order.setConfirmTime(LocalDateTime.now());
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);

        log.info("订单确认成功：orderId={}", id);
    }

    /**
     * 顾客确认订单
     * 将订单状态从PENDING_CONFIRM（待确认）变更为CONFIRMED（已确认）。
     * 与商家确认的区别：仅允许订单本人操作。
     *
     * @param id 订单主键ID
     * @throws BusinessException 订单不存在、无权操作或状态不匹配时抛出
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void customerConfirm(Long id) {
        Orders order = orderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }

        // 权限校验：仅订单本人可确认
        if (!order.getUserId().equals(LoginInterceptor.getCurrentUserId())) {
            throw new BusinessException("无权操作该订单");
        }

        // 校验当前状态必须为待确认
        if (!"PENDING_CONFIRM".equals(order.getStatus())) {
            throw new BusinessException("当前订单状态不允许确认操作");
        }

        // 更新状态并记录确认时间
        order.setStatus("CONFIRMED");
        order.setConfirmTime(LocalDateTime.now());
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);

        log.info("顾客确认订单成功：orderId={}, userId={}", id, order.getUserId());
    }

    /**
     * 订单开始烹饪
     * 将订单状态从CONFIRMED（已确认）变更为COOKING（烹饪中）
     *
     * @param id 订单主键ID
     * @throws BusinessException 订单不存在或状态不匹配时抛出
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cooking(Long id) {
        Orders order = orderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }

        // 校验当前状态必须为已确认
        if (!"CONFIRMED".equals(order.getStatus())) {
            throw new BusinessException("当前订单状态不允许开始烹饪");
        }

        // 更新状态为烹饪中
        order.setStatus("COOKING");
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);

        log.info("订单开始烹饪：orderId={}", id);
    }

    /**
     * 订单完成
     * 将订单状态从COOKING（烹饪中）变更为COMPLETED（已完成）
     * 同时更新每个菜品的销量统计（salesCount累加）
     *
     * @param id 订单主键ID
     * @throws BusinessException 订单不存在或状态不匹配时抛出
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void complete(Long id) {
        Orders order = orderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }

        // 校验当前状态必须为烹饪中
        if (!"COOKING".equals(order.getStatus())) {
            throw new BusinessException("当前订单状态不允许完成操作");
        }

        // 更新订单状态为已完成，记录完成时间
        order.setStatus("COMPLETED");
        order.setCompleteTime(LocalDateTime.now());
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);

        // 更新菜品销量：遍历订单明细，为每个菜品的salesCount增加对应数量
        List<OrderItem> orderItems = orderItemMapper.selectByOrderId(id);
        for (OrderItem item : orderItems) {
            Dish dish = dishMapper.selectById(item.getDishId());
            if (dish != null) {
                // 累加销量：原销量 + 本次购买数量
                int newSalesCount = (dish.getSalesCount() == null ? 0 : dish.getSalesCount()) + item.getQuantity();
                dish.setSalesCount(newSalesCount);
                dishMapper.updateById(dish);
            }
        }

        log.info("订单完成：orderId={}, 共{}个菜品销量已更新", id, orderItems.size());
    }

    /**
     * 查询厨房待制作队列
     * 查询所有状态为CONFIRMED（已确认）或COOKING（烹饪中）的订单
     * 按创建时间升序排列（先下单先制作），包含订单明细
     *
     * @return 厨房队列中的订单列表，每个订单含orderItems明细
     */
    @Override
    public List<Orders> kitchenQueue() {
        // 查询已确认和烹饪中的订单，按创建时间升序（先到先做）
        LambdaQueryWrapper<Orders> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.in(Orders::getStatus, Arrays.asList("CONFIRMED", "COOKING"))
                .orderByAsc(Orders::getCreateTime);
        List<Orders> orders = orderMapper.selectList(queryWrapper);

        // 为每个订单查询关联的订单明细
        for (Orders order : orders) {
            List<OrderItem> orderItems = orderItemMapper.selectByOrderId(order.getId());
            order.setOrderItems(orderItems);
        }

        return orders;
    }
}
