/*
 * ============================================================
 * LoginInterceptor.java — JWT 登录拦截器
 * ============================================================
 * 功能说明：
 *   1. 拦截所有 /api/** 请求（除登录、注册外）
 *   2. 从 Header 中提取 Authorization: Bearer <token>
 *   3. 验证 Token 有效性，解析用户信息存入 ThreadLocal
 *   4. 提供静态方法 getCurrentUserId() / getCurrentUserRole() 供业务层获取当前用户
 * ============================================================
 */

package com.farmhouse.config;

import com.farmhouse.utils.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class LoginInterceptor implements HandlerInterceptor {

    @Autowired
    private JwtUtil jwtUtil;

    // 使用 ThreadLocal 存储当前请求的用户信息（线程安全）
    private static final ThreadLocal<Long> currentUserId = new ThreadLocal<>();
    private static final ThreadLocal<String> currentUserRole = new ThreadLocal<>();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) throws Exception {
        // 放行 OPTIONS 预检请求（CORS）
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        // 从 Header 中提取 Token
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            response.setStatus(401);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"message\":\"未登录，请先登录\"}");
            return false;
        }

        String token = authHeader.substring(7); // 去掉 "Bearer " 前缀

        // 验证 Token
        if (!jwtUtil.isTokenValid(token)) {
            response.setStatus(401);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"message\":\"Token 已过期，请重新登录\"}");
            return false;
        }

        // 解析用户信息存入 ThreadLocal
        currentUserId.set(jwtUtil.getUserId(token));
        currentUserRole.set(jwtUtil.getRole(token));

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        // 请求结束后清理 ThreadLocal，防止内存泄漏
        currentUserId.remove();
        currentUserRole.remove();
    }

    /** 获取当前登录用户 ID */
    public static Long getCurrentUserId() {
        return currentUserId.get();
    }

    /** 获取当前登录用户角色 */
    public static String getCurrentUserRole() {
        return currentUserRole.get();
    }
}
