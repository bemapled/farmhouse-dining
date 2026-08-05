package com.farmhouse.controller;

import com.farmhouse.config.LoginInterceptor;
import com.farmhouse.dto.LoginDto;
import com.farmhouse.dto.RegisterDto;
import com.farmhouse.dto.Result;
import com.farmhouse.entity.User;
import com.farmhouse.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 用户控制器
 * <p>
 * 处理用户注册、登录、个人信息查询与修改等请求。
 * 所有接口路径以 /api/user 为前缀。
 * 除注册和登录外，其余接口需携带有效的 JWT Token。
 *
 * @author 小A
 */
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /**
     * 用户注册
     * <p>
     * 功能：创建新用户账号，手机号作为登录凭证，全局唯一。
     * 权限：无需登录。
     *
     * @param registerDto 注册信息，包含手机号（须为11位大陆手机号）、密码（至少6位）、姓名
     * @return Result — code=200，message="注册成功"，data=注册成功后的用户实体
     */
    @PostMapping("/register")
    public Result register(@RequestBody RegisterDto registerDto) {
        User user = userService.register(registerDto);
        return Result.ok("注册成功", user);
    }

    /**
     * 用户登录
     * <p>
     * 功能：校验手机号和密码，验证通过后签发 JWT Token。
     * 权限：无需登录。
     *
     * @param loginDto 登录信息，包含手机号和密码
     * @return Result — code=200，message="登录成功"，data=包含 token 令牌和用户信息的 Map
     */
    @PostMapping("/login")
    public Result login(@RequestBody LoginDto loginDto) {
        Map<String, Object> tokenInfo = userService.login(loginDto);
        return Result.ok("登录成功", tokenInfo);
    }

    /**
     * 获取当前登录用户信息
     * <p>
     * 功能：从 ThreadLocal 中读取当前请求的用户 ID，查询并返回完整的用户信息。
     * 权限：需登录（任何角色均可访问）。
     *
     * @return Result — code=200，message="操作成功"，data=当前登录用户实体
     */
    @GetMapping("/info")
    public Result info() {
        LoginInterceptor.getCurrentUserId();
        User user = userService.getCurrentUser();
        return Result.ok(user);
    }

    /**
     * 修改当前用户个人信息
     * <p>
     * 功能：支持修改昵称、头像、密码等字段。
     * 权限：需登录（任何角色均可访问）。
     *
     * @param params 要更新的字段键值对，key 支持：name（昵称）、avatar（头像URL）、
     *               oldPassword（旧密码）、newPassword（新密码）
     * @return Result — code=200，message="修改成功"，data=null
     */
    @PutMapping("/info")
    public Result updateInfo(@RequestBody Map<String, Object> params) {
        userService.updateUser(params);
        return Result.ok("修改成功", null);
    }
}
