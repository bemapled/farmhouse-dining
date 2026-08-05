package com.farmhouse.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.farmhouse.config.LoginInterceptor;
import com.farmhouse.entity.Dish;
import com.farmhouse.mapper.DishMapper;
import com.farmhouse.service.CartService;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * 购物车服务实现类
 * 基于Redis存储购物车数据，以用户ID为维度隔离
 * Redis Key格式：cart:{userId}
 * Value格式：List<CartItemVO>的JSON序列化字符串
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    /** Redis模板，用于购物车数据读写 */
    private final StringRedisTemplate stringRedisTemplate;

    /** 菜品数据访问层，用于查询菜品信息 */
    private final DishMapper dishMapper;

    /** Jackson ObjectMapper，用于购物车JSON序列化/反序列化 */
    private final ObjectMapper objectMapper;

    /** 购物车Redis Key前缀 */
    private static final String CART_KEY_PREFIX = "cart:";

    /** 购物车过期时间：7天 */
    private static final long CART_EXPIRE_DAYS = 7;

    /**
     * 购物车单项数据传输对象（内部静态类）
     * 表示购物车中一个菜品项的全部信息
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CartItemVO {
        /** 菜品ID */
        private Long dishId;
        /** 菜品名称 */
        private String name;
        /** 菜品单价 */
        private BigDecimal price;
        /** 菜品图片URL */
        private String image;
        /** 购买数量 */
        private Integer quantity;
        /** 备注信息（如口味要求） */
        private String remark;
        /** 小计金额（price * quantity） */
        private BigDecimal subtotal;
    }

    /**
     * 获取当前用户的购物车Redis Key
     *
     * @return Redis Key，格式为 cart:{userId}
     */
    private String getCartKey() {
        Long userId = LoginInterceptor.getCurrentUserId();
        return CART_KEY_PREFIX + userId;
    }

    /**
     * 从Redis读取当前用户的购物车数据并反序列化为CartItemVO列表
     *
     * @return 购物车项列表，购物车为空时返回空列表
     */
    private List<CartItemVO> getCartItems() {
        String cartJson = stringRedisTemplate.opsForValue().get(getCartKey());
        if (cartJson == null || cartJson.isEmpty()) {
            return new ArrayList<>();
        }
        // 使用 Jackson 将 JSON 字符串反序列化为 CartItemVO 列表
        try {
            return objectMapper.readValue(cartJson, new TypeReference<List<CartItemVO>>() {});
        } catch (Exception e) {
            log.error("购物车数据解析失败", e);
            return new ArrayList<>();
        }
    }

    /**
     * 将购物车列表序列化后保存到Redis，并设置过期时间
     *
     * @param items 购物车项列表
     */
    private void saveCartItems(List<CartItemVO> items) {
        try {
            stringRedisTemplate.opsForValue().set(
                    getCartKey(),
                    objectMapper.writeValueAsString(items),
                    CART_EXPIRE_DAYS,
                    TimeUnit.DAYS
            );
        } catch (Exception e) {
            log.error("购物车数据序列化失败", e);
            throw new RuntimeException("购物车操作失败");
        }
    }

    /**
     * 添加菜品到购物车
     * 1. 查询菜品信息（名称、价格、图片）
     * 2. 若菜品已存在于购物车中，累加数量并重新计算小计
     * 3. 若菜品不在购物车中，新增购物项
     * 4. 保存到Redis
     *
     * @param dishId   菜品ID
     * @param quantity 购买数量
     * @param remark   备注（口味要求等，可为空）
     */
    @Override
    public void add(Long dishId, Integer quantity, String remark) {
        // 查询菜品信息获取名称、价格、图片
        Dish dish = dishMapper.selectById(dishId);
        if (dish == null) {
            throw new RuntimeException("菜品不存在");
        }
        // 仅上架中的菜品可加入购物车
        if (dish.getStatus() == null || dish.getStatus() != 1) {
            throw new RuntimeException("该菜品已下架，无法加入购物车");
        }

        // 获取当前购物车数据
        List<CartItemVO> items = getCartItems();

        // 查找购物车中是否已有该菜品
        Optional<CartItemVO> existItem = items.stream()
                .filter(item -> item.getDishId().equals(dishId))
                .findFirst();

        if (existItem.isPresent()) {
            // 已存在：累加数量，重新计算小计
            CartItemVO item = existItem.get();
            item.setQuantity(item.getQuantity() + quantity);
            item.setSubtotal(dish.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
            if (remark != null && !remark.isEmpty()) {
                item.setRemark(remark);
            }
        } else {
            // 不存在：新增购物项
            CartItemVO newItem = new CartItemVO();
            newItem.setDishId(dishId);
            newItem.setName(dish.getName());
            newItem.setPrice(dish.getPrice());
            newItem.setImage(dish.getImage());
            newItem.setQuantity(quantity);
            newItem.setRemark(remark);
            // 计算小计 = 单价 * 数量
            newItem.setSubtotal(dish.getPrice().multiply(BigDecimal.valueOf(quantity)));
            items.add(newItem);
        }

        // 保存到Redis
        saveCartItems(items);
        log.info("购物车添加成功：userId={}, dishId={}, quantity={}", LoginInterceptor.getCurrentUserId(), dishId, quantity);
    }

    /**
     * 获取当前用户的购物车完整信息
     * 包含购物项列表、总数量和总金额
     *
     * @return Map包含：
     *         - items: List<CartItemVO> 购物项列表
     *         - totalCount: int 总数量
     *         - totalAmount: BigDecimal 总金额
     */
    @Override
    public Map<String, Object> list() {
        List<CartItemVO> items = getCartItems();

        // 计算总数量：所有购物项的数量之和
        int totalCount = items.stream()
                .mapToInt(CartItemVO::getQuantity)
                .sum();

        // 计算总金额：所有购物项的小计之和
        BigDecimal totalAmount = items.stream()
                .map(CartItemVO::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 组装返回数据
        Map<String, Object> result = new HashMap<>();
        result.put("items", items);
        result.put("totalCount", totalCount);
        result.put("totalAmount", totalAmount);
        return result;
    }

    /**
     * 更新购物车中某项菜品的数量和备注
     * 若数量设置为0，则自动移除该菜品
     *
     * @param dishId   菜品ID
     * @param quantity 新的购买数量（为0时移除）
     * @param remark   新的备注信息
     */
    @Override
    public void update(Long dishId, Integer quantity, String remark) {
        List<CartItemVO> items = getCartItems();

        // 查找目标购物项
        Optional<CartItemVO> existItem = items.stream()
                .filter(item -> item.getDishId().equals(dishId))
                .findFirst();

        if (!existItem.isPresent()) {
            throw new RuntimeException("购物车中没有该菜品");
        }

        if (quantity != null && quantity == 0) {
            // 数量为0：移除该菜品
            items.removeIf(item -> item.getDishId().equals(dishId));
            log.info("购物车项移除（数量设为0）：dishId={}", dishId);
        } else {
            // 更新数量和备注，重新计算小计
            CartItemVO item = existItem.get();
            if (quantity != null) {
                item.setQuantity(quantity);
                // 重新计算小计 = 单价 * 新数量
                item.setSubtotal(item.getPrice().multiply(BigDecimal.valueOf(quantity)));
            }
            if (remark != null) {
                item.setRemark(remark);
            }
        }

        // 保存更新后的购物车
        saveCartItems(items);
        log.info("购物车更新成功：userId={}, dishId={}", LoginInterceptor.getCurrentUserId(), dishId);
    }

    /**
     * 从购物车中移除指定菜品
     *
     * @param dishId 菜品ID
     */
    @Override
    public void remove(Long dishId) {
        List<CartItemVO> items = getCartItems();
        // 过滤掉目标菜品
        items.removeIf(item -> item.getDishId().equals(dishId));
        saveCartItems(items);
        log.info("购物车菜品移除成功：userId={}, dishId={}", LoginInterceptor.getCurrentUserId(), dishId);
    }

    /**
     * 清空当前用户的购物车
     * 直接删除Redis中对应的key
     */
    @Override
    public void clear() {
        stringRedisTemplate.delete(getCartKey());
        log.info("购物车清空成功：userId={}", LoginInterceptor.getCurrentUserId());
    }
}
