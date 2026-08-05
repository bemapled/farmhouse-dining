package com.farmhouse.controller;

import com.farmhouse.config.LoginInterceptor;
import com.farmhouse.dto.Result;
import com.farmhouse.entity.Orders;
import com.farmhouse.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 厨房/后厨控制器
 * <p>
 * 处理订单状态流转（确认、制作中、完成）和厨房队列查询。
 * 供后厨和前台工作人员使用，控制订单从接单到出餐的完整流程。
 * 所有接口路径以 /api 为前缀，角色限制为管理员（ADMIN）和员工（STAFF）。
 *
 * @author 小A
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class KitchenController {

    private final OrderService orderService;

    /**
     * 商家确认订单
     * <p>
     * 功能：将订单状态从PENDING_CONFIRM（待确认）变更为CONFIRMED（已确认），
     *       表示商家已收到订单并开始准备。
     * 权限：仅管理员（ADMIN）和员工（STAFF）可操作。
     *
     * @param id 订单主键ID
     * @return Result — code=200，message="订单已确认"，data=null
     */
    @PutMapping("/order/confirm/{id}")
    public Result confirm(@PathVariable Long id) {
        String role = LoginInterceptor.getCurrentUserRole();
        if (!"ADMIN".equals(role) && !"STAFF".equals(role)) {
            return Result.fail(403, "无操作权限");
        }
        orderService.confirm(id);
        return Result.ok("订单已确认", null);
    }

    /**
     * 订单开始烹饪
     * <p>
     * 功能：将订单状态从CONFIRMED（已确认）变更为COOKING（烹饪中），
     *       表示厨房已开始制作该订单的菜品。
     * 权限：仅管理员（ADMIN）和员工（STAFF）可操作。
     *
     * @param id 订单主键ID
     * @return Result — code=200，message="开始制作"，data=null
     */
    @PutMapping("/order/cooking/{id}")
    public Result cooking(@PathVariable Long id) {
        String role = LoginInterceptor.getCurrentUserRole();
        if (!"ADMIN".equals(role) && !"STAFF".equals(role)) {
            return Result.fail(403, "无操作权限");
        }
        orderService.cooking(id);
        return Result.ok("开始制作", null);
    }

    /**
     * 订单完成
     * <p>
     * 功能：将订单状态从COOKING（烹饪中）变更为COMPLETED（已完成），
     *       并更新各菜品的累计销量统计。
     * 权限：仅管理员（ADMIN）和员工（STAFF）可操作。
     *
     * @param id 订单主键ID
     * @return Result — code=200，message="订单已完成"，data=null
     */
    @PutMapping("/order/complete/{id}")
    public Result complete(@PathVariable Long id) {
        String role = LoginInterceptor.getCurrentUserRole();
        if (!"ADMIN".equals(role) && !"STAFF".equals(role)) {
            return Result.fail(403, "无操作权限");
        }
        orderService.complete(id);
        return Result.ok("订单已完成", null);
    }

    /**
     * 查询厨房待制作队列
     * <p>
     * 功能：查询所有状态为CONFIRMED（已确认）或COOKING（烹饪中）的订单，
     *       按创建时间升序排列，用于厨房排单和调度。
     * 权限：仅管理员（ADMIN）和员工（STAFF）可操作。
     *
     * @return Result — code=200，data=厨房队列中的订单列表（含订单明细）
     */
    @GetMapping("/kitchen/queue")
    public Result kitchenQueue() {
        String role = LoginInterceptor.getCurrentUserRole();
        if (!"ADMIN".equals(role) && !"STAFF".equals(role)) {
            return Result.fail(403, "无操作权限");
        }
        List<Orders> queueData = orderService.kitchenQueue();
        return Result.ok(queueData);
    }
}
