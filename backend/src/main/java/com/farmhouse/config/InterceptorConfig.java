/*
 * ============================================================
 * InterceptorConfig.java — 拦截器注册配置
 * ============================================================
 * 功能说明：
 *   1. 注册 LoginInterceptor 拦截器
 *   2. 放行登录、注册等无需认证的接口
 * ============================================================
 */

package com.farmhouse.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class InterceptorConfig implements WebMvcConfigurer {

    @Autowired
    private LoginInterceptor loginInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loginInterceptor)
                .addPathPatterns("/api/**")                          // 拦截所有 /api/** 请求
                .excludePathPatterns(
                        "/api/user/register",                       // 注册不需要登录
                        "/api/user/login",                          // 登录不需要登录
                        "/api/upload/**",                           // 静态资源
                        "/api/common/**",                           // 公共接口
                        "/api/dish/list",                           // 菜品列表（游客可浏览）
                        "/api/dish/category/**",                    // 菜品分类（游客可浏览）
                        "/api/dish/*"                               // 菜品详情（游客可浏览；删除等写操作由控制器内角色校验拦截）
                );
    }
}
