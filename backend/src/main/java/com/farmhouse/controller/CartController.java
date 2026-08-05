package com.farmhouse.controller;

import com.farmhouse.config.LoginInterceptor;
import com.farmhouse.dto.Result;
import com.farmhouse.service.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 购物车控制器
 * <p>
 * 处理购物车的添加、查看、修改、移除和清空操作。
 * 购物车数据基于 Redis 存储，以用户 ID 为维度隔离。
 * 所有接口路径以 /api/cart 为前缀。
 * 仅顾客（CUSTOMER）角色可访问购物车接口。
 *
 * @author 小A
 */
@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    /**
     * 添加菜品到购物车
     * <p>
     * 功能：将指定菜品加入当前用户的购物车。若菜品已存在则累加数量，否则新增一项。
     * 权限：仅顾客（CUSTOMER）可操作。
     *
     * @param params 请求体，包含以下字段：
     *               dishId（Long，必填，菜品ID）、
     *               quantity（Integer，必填，购买数量）、
     *               remark（String，可选，备注如口味要求）
     * @return Result — code=200，message="已加入购物车"，data=null
     */
    @PostMapping("/add")
    public Result add(@RequestBody Map<String, Object> params) {
        String role = LoginInterceptor.getCurrentUserRole();
        if (!"CUSTOMER".equals(role)) {
            return Result.fail(403, "仅顾客可操作购物车");
        }
        Long dishId = Long.valueOf(params.get("dishId").toString());
        Integer quantity = (Integer) params.get("quantity");
        String remark = (String) params.get("remark");
        cartService.add(dishId, quantity, remark);
        return Result.ok("已加入购物车", null);
    }

    /**
     * 获取当前用户的购物车列表
     * <p>
     * 功能：返回购物车中所有菜品项、总数量和总金额。
     * 权限：仅顾客（CUSTOMER）可操作。
     *
     * @return Result — code=200，data=包含 items（购物项列表）、totalCount（总数量）、
     *         totalAmount（总金额）的 Map
     */
    @GetMapping("/list")
    public Result list() {
        String role = LoginInterceptor.getCurrentUserRole();
        if (!"CUSTOMER".equals(role)) {
            return Result.fail(403, "仅顾客可操作购物车");
        }
        Map<String, Object> cartData = cartService.list();
        return Result.ok(cartData);
    }

    /**
     * 更新购物车中某项菜品的数量和备注
     * <p>
     * 功能：修改购物车中指定菜品的购买数量和备注信息。若数量设为0，则自动移除该项。
     * 权限：仅顾客（CUSTOMER）可操作。
     *
     * @param params 请求体，包含以下字段：
     *               dishId（Long，必填，菜品ID）、
     *               quantity（Integer，必填，新的购买数量，为0时移除）、
     *               remark（String，可选，新的备注信息）
     * @return Result — code=200，message="修改成功"，data=null
     */
    @PutMapping
    public Result update(@RequestBody Map<String, Object> params) {
        String role = LoginInterceptor.getCurrentUserRole();
        if (!"CUSTOMER".equals(role)) {
            return Result.fail(403, "仅顾客可操作购物车");
        }
        Long dishId = Long.valueOf(params.get("dishId").toString());
        Integer quantity = (Integer) params.get("quantity");
        String remark = (String) params.get("remark");
        cartService.update(dishId, quantity, remark);
        return Result.ok("修改成功", null);
    }

    /**
     * 从购物车中移除指定菜品
     * <p>
     * 功能：删除购物车中指定的菜品项。
     * 权限：仅顾客（CUSTOMER）可操作。
     *
     * @param dishId 菜品ID（路径参数）
     * @return Result — code=200，message="已移除"，data=null
     */
    @DeleteMapping("/{dishId}")
    public Result remove(@PathVariable Long dishId) {
        String role = LoginInterceptor.getCurrentUserRole();
        if (!"CUSTOMER".equals(role)) {
            return Result.fail(403, "仅顾客可操作购物车");
        }
        cartService.remove(dishId);
        return Result.ok("已移除", null);
    }

    /**
     * 清空当前用户的购物车
     * <p>
     * 功能：删除 Redis 中当前用户的购物车 key，清空所有购物项。
     * 权限：仅顾客（CUSTOMER）可操作。
     *
     * @return Result — code=200，message="已清空"，data=null
     */
    @DeleteMapping("/clear")
    public Result clear() {
        String role = LoginInterceptor.getCurrentUserRole();
        if (!"CUSTOMER".equals(role)) {
            return Result.fail(403, "仅顾客可操作购物车");
        }
        cartService.clear();
        return Result.ok("已清空", null);
    }
}
