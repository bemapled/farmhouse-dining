/*
 * ============================================================
 * WebConfig.java — Web 层全局配置
 * ============================================================
 * 功能说明：
 *   1. 配置 CORS 跨域：允许前端 Vue 开发服务器 (localhost:5173) 访问后端 API
 *   2. 配置文件上传的静态资源映射：将 /upload/** 映射到本地 uploads 目录
 * ============================================================
 */

package com.farmhouse.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${upload.path:./uploads}")
    private String uploadPath;

    /**
     * CORS 跨域配置
     * 允许前端开发服务器 (localhost:5173) 的跨域请求
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")           // 对所有 /api/** 路径启用 CORS
                .allowedOriginPatterns("*")       // 允许所有来源（开发环境）
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")              // 允许所有请求头
                .allowCredentials(true)           // 允许携带 Cookie/Token
                .maxAge(3600);                    // 预检请求缓存 1 小时
    }

    /**
     * 静态资源映射
     * 将 /upload/** 的 HTTP 请求映射到本地 uploads 文件夹
     * 例如：/upload/dish/xxx.jpg → ./uploads/dish/xxx.jpg
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/upload/**")
                .addResourceLocations("file:" + uploadPath + "/");
    }
}
