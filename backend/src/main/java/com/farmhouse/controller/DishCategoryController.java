package com.farmhouse.controller;

import com.farmhouse.config.LoginInterceptor;
import com.farmhouse.dto.Result;
import com.farmhouse.entity.DishCategory;
import com.farmhouse.service.DishCategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 菜品分类控制器
 * <p>
 * 处理菜品分类的查询、新增、修改和删除操作。
 * 所有接口路径以 /api/dish/category 为前缀。
 * 查询接口对所有角色开放，写操作仅管理员可执行。
 *
 * @author 小A
 */
@RestController
@RequestMapping("/api/dish/category")
@RequiredArgsConstructor
public class DishCategoryController {

    private final DishCategoryService dishCategoryService;

    /**
     * 查询所有菜品分类列表
     * <p>
     * 功能：返回系统中全部菜品分类，按排序字段升序排列。
     * 权限：需登录（任何角色均可访问）。
     *
     * @return Result — code=200，data=所有分类实体列表
     */
    @GetMapping("/list")
    public Result list() {
        List<DishCategory> categories = dishCategoryService.list();
        return Result.ok(categories);
    }

    /**
     * 新增菜品分类
     * <p>
     * 功能：创建新的菜品分类（如"热菜"、"凉菜"、"汤品"等）。
     * 权限：仅管理员（ADMIN）可操作。
     *
     * @param dishCategory 分类实体，包含分类名称和排序字段
     * @return Result — code=200，message="新增成功"，data=null
     */
    @PostMapping
    public Result add(@RequestBody DishCategory dishCategory) {
        String role = LoginInterceptor.getCurrentUserRole();
        if (!"ADMIN".equals(role)) {
            return Result.fail(403, "无操作权限，仅管理员可新增分类");
        }
        dishCategoryService.add(dishCategory);
        return Result.ok("新增成功", null);
    }

    /**
     * 修改菜品分类信息
     * <p>
     * 功能：更新分类名称、排序等字段。
     * 权限：仅管理员（ADMIN）可操作。
     *
     * @param dishCategory 分类实体（含待更新的字段）
     * @return Result — code=200，message="修改成功"，data=null
     */
    @PutMapping
    public Result update(@RequestBody DishCategory dishCategory) {
        String role = LoginInterceptor.getCurrentUserRole();
        if (!"ADMIN".equals(role)) {
            return Result.fail(403, "无操作权限，仅管理员可修改分类");
        }
        dishCategoryService.update(dishCategory);
        return Result.ok("修改成功", null);
    }

    /**
     * 删除菜品分类
     * <p>
     * 功能：删除指定分类。若该分类下仍有菜品引用，则服务层返回409冲突状态，阻止删除。
     * 权限：仅管理员（ADMIN）可操作。
     *
     * @param id 分类主键ID
     * @return Result — code=200，message="删除成功"，data=null
     */
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Long id) {
        String role = LoginInterceptor.getCurrentUserRole();
        if (!"ADMIN".equals(role)) {
            return Result.fail(403, "无操作权限，仅管理员可删除分类");
        }
        dishCategoryService.delete(id);
        return Result.ok("删除成功", null);
    }
}
