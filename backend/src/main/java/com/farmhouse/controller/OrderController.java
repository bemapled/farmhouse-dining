package com.farmhouse.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.farmhouse.config.LoginInterceptor;
import com.farmhouse.dto.OrderSubmitDto;
import com.farmhouse.dto.Result;
import com.farmhouse.entity.Orders;
import com.farmhouse.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 订单控制器
 * <p>
 * 处理订单的提交、查询、详情查看和取消操作。
 * 所有接口路径以 /api/order 为前缀。
 * 顾客可提交和查看自己的订单，员工和管理员可查看全部订单。
 *
 * @author 小A
 */
@RestController
@RequestMapping("/api/order")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    /**
     * 提交订单
     * <p>
     * 功能：从 Redis 读取当前用户购物车数据，生成订单及订单明细，同时清空购物车。
     * 权限：仅顾客（CUSTOMER）可操作。
     *
     * @param dto 订单提交信息，包含就餐日期、时间段、人数、桌型、联系人及电话、可选备注
     * @return Result — code=200，message="下单成功"，data=创建成功的订单实体
     */
    @PostMapping
    public Result submit(@RequestBody OrderSubmitDto dto) {
        String role = LoginInterceptor.getCurrentUserRole();
        if (!"CUSTOMER".equals(role)) {
            return Result.fail(403, "仅顾客可提交订单");
        }
        Orders order = orderService.submit(dto);
        return Result.ok("下单成功", order);
    }

    /**
     * 分页查询订单列表
     * <p>
     * 功能：按状态、订单号、日期范围等条件查询订单。普通顾客只能查看自己的订单，
     *       管理员和员工可查看全部订单。
     * 权限：需登录（任何角色均可访问，但数据范围按角色区分）。
     *
     * @param page      当前页码（从1开始），默认1
     * @param pageSize  每页数量，默认10
     * @param status    订单状态筛选（可选，如 PENDING_CONFIRM / CONFIRMED / COOKING / COMPLETED / CANCELLED）
     * @param orderNo   订单编号模糊搜索（可选）
     * @param startDate 查询开始日期（可选，格式 yyyy-MM-dd）
     * @param endDate   查询结束日期（可选，格式 yyyy-MM-dd）
     * @return Result — code=200，data=包含用户信息的订单分页数据
     */
    @GetMapping("/list")
    public Result list(@RequestParam(defaultValue = "1") Integer page,
                       @RequestParam(defaultValue = "10") Integer pageSize,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false) String orderNo,
                       @RequestParam(required = false) String startDate,
                       @RequestParam(required = false) String endDate) {
        String role = LoginInterceptor.getCurrentUserRole();
        Long userId = null;
        // 顾客只能查看自己的订单，管理员和员工可查看全部
        if ("CUSTOMER".equals(role)) {
            userId = LoginInterceptor.getCurrentUserId();
        }
        Page<Map<String, Object>> pageData = orderService.getPage(page, pageSize, userId,
                status, orderNo, startDate, endDate);
        return Result.ok(pageData);
    }

    /**
     * 根据ID查询订单详情
     * <p>
     * 功能：返回订单的完整信息，包含订单明细列表（菜品名称、数量、单价、小计等）。
     * 权限：需登录（任何角色均可访问）。
     *
     * @param id 订单主键ID
     * @return Result — code=200，data=包含订单明细的订单完整信息
     */
    @GetMapping("/{id}")
    public Result getById(@PathVariable Long id) {
        Orders orderDetail = orderService.getById(id);
        return Result.ok(orderDetail);
    }

    /**
     * 取消订单
     * <p>
     * 功能：取消指定订单，需提供取消原因。仅在订单状态非 COOKING 和 COMPLETED 时允许取消。
     * 权限：需登录（任何角色均可操作，但状态流转逻辑由服务层控制）。
     *
     * @param id  订单主键ID
     * @param map 请求体，包含 key="reason" 的取消原因字符串
     * @return Result — code=200，message="订单已取消"，data=null
     */
    @PutMapping("/cancel/{id}")
    public Result cancel(@PathVariable Long id, @RequestBody Map<String, String> map) {
        String reason = map.get("reason");
        orderService.cancel(id, reason);
        return Result.ok("订单已取消", null);
    }

    /**
     * 顾客确认订单
     * <p>
     * 功能：顾客确认自己提交的预订订单，将订单状态从 PENDING_CONFIRM（待确认）
     *       变更为 CONFIRMED（已确认）。
     * 权限：需登录，仅订单本人可操作（归属校验在服务层进行）。
     *
     * @param id 订单主键ID
     * @return Result — code=200，message="订单已确认"，data=null
     */
    @PutMapping("/customer/confirm/{id}")
    public Result customerConfirm(@PathVariable Long id) {
        orderService.customerConfirm(id);
        return Result.ok("订单已确认", null);
    }
}
