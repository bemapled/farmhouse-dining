package com.farmhouse.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.farmhouse.config.LoginInterceptor;
import com.farmhouse.dto.Result;
import com.farmhouse.entity.Dish;
import com.farmhouse.service.DishService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 菜品控制器
 * <p>
 * 处理菜品的查询、新增、修改、删除及上下架管理。
 * 所有接口路径以 /api/dish 为前缀。
 * 顾客可浏览菜品列表和详情；员工和管理员可进行菜品管理；仅管理员可删除菜品。
 *
 * @author 小A
 */
@RestController
@RequestMapping("/api/dish")
@RequiredArgsConstructor
public class DishController {

    private final DishService dishService;

    /**
     * 分页查询菜品列表（支持动态筛选和排序）
     * <p>
     * 功能：按分类、名称、状态、时令标记等条件筛选菜品，支持按价格或销量排序。
     * 权限：需登录（任何角色均可访问）。
     *
     * @param page       当前页码（从1开始），默认1
     * @param pageSize   每页数量，默认10
     * @param categoryId 菜品分类ID（可选，用于按分类筛选）
     * @param name       菜品名称模糊搜索关键词（可选）
     * @param status     菜品状态筛选（可选，0=下架 1=上架）
     * @param isSeasonal 是否时令菜品（可选，0=非时令 1=时令）
     * @param sortBy     排序方式（可选，price_asc=价格升序 / price_desc=价格降序 / sales_desc=销量降序）
     * @return Result — code=200，data=包含分类名称的菜品分页数据（Page对象）
     */
    @GetMapping("/list")
    public Result list(@RequestParam(defaultValue = "1") Integer page,
                       @RequestParam(defaultValue = "10") Integer pageSize,
                       @RequestParam(required = false) Long categoryId,
                       @RequestParam(required = false) String name,
                       @RequestParam(required = false) Integer status,
                       @RequestParam(required = false) Integer isSeasonal,
                       @RequestParam(required = false) String sortBy) {
        Page<Map<String, Object>> pageResult = dishService.getPage(page, pageSize,
                categoryId, name, status, isSeasonal, sortBy);
        return Result.ok(pageResult);
    }

    /**
     * 根据ID查询菜品详情
     * <p>
     * 功能：返回菜品的完整信息，包括关联的食材列表。
     * 权限：需登录（任何角色均可访问）。
     *
     * @param id 菜品主键ID
     * @return Result — code=200，data=包含食材列表的菜品完整信息
     */
    @GetMapping("/{id}")
    public Result getById(@PathVariable Long id) {
        Dish dish = dishService.getById(id);
        return Result.ok(dish);
    }

    /**
     * 新增菜品
     * <p>
     * 功能：保存菜品基本信息及其关联的食材列表。
     * 权限：仅管理员（ADMIN）和员工（STAFF）可操作。
     *
     * @param dish 菜品实体（含食材列表 ingredients 字段）
     * @return Result — code=200，message="新增成功"，data=null
     */
    @PostMapping
    public Result add(@RequestBody Dish dish) {
        String role = LoginInterceptor.getCurrentUserRole();
        if (!"ADMIN".equals(role) && !"STAFF".equals(role)) {
            return Result.fail(403, "无操作权限");
        }
        dishService.add(dish);
        return Result.ok("新增成功", null);
    }

    /**
     * 修改菜品信息
     * <p>
     * 功能：更新菜品基本字段及食材关联关系。
     * 权限：仅管理员（ADMIN）和员工（STAFF）可操作。
     *
     * @param dish 菜品实体（含更新后的食材列表）
     * @return Result — code=200，message="修改成功"，data=null
     */
    @PutMapping
    public Result update(@RequestBody Dish dish) {
        String role = LoginInterceptor.getCurrentUserRole();
        if (!"ADMIN".equals(role) && !"STAFF".equals(role)) {
            return Result.fail(403, "无操作权限");
        }
        dishService.update(dish);
        return Result.ok("修改成功", null);
    }

    /**
     * 删除菜品
     * <p>
     * 功能：删除指定菜品（若有关联订单则执行逻辑删除）。
     * 权限：仅管理员（ADMIN）可操作。
     *
     * @param id 菜品主键ID
     * @return Result — code=200，message="删除成功"，data=null
     */
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Long id) {
        String role = LoginInterceptor.getCurrentUserRole();
        if (!"ADMIN".equals(role)) {
            return Result.fail(403, "无操作权限，仅管理员可删除菜品");
        }
        dishService.delete(id);
        return Result.ok("删除成功", null);
    }

    /**
     * 切换菜品上下架状态
     * <p>
     * 功能：将指定菜品状态切换为上架（1）或下架（0）。
     * 权限：仅管理员（ADMIN）和员工（STAFF）可操作。
     *
     * @param id  菜品主键ID
     * @param map 请求体，包含 key="status" 的整数值（0=下架 1=上架）
     * @return Result — code=200，message="操作成功"，data=null
     */
    @PutMapping("/status/{id}")
    public Result updateStatus(@PathVariable Long id, @RequestBody Map<String, Integer> map) {
        String role = LoginInterceptor.getCurrentUserRole();
        if (!"ADMIN".equals(role) && !"STAFF".equals(role)) {
            return Result.fail(403, "无操作权限");
        }
        Integer status = map.get("status");
        dishService.updateStatus(id, status);
        return Result.ok("操作成功", null);
    }
}
