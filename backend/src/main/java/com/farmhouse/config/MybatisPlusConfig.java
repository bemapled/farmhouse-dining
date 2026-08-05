/*
 * ============================================================
 * MybatisPlusConfig.java — MyBatis-Plus 插件配置
 * ============================================================
 * 功能说明：
 *   1. 注册分页插件：使 MyBatis-Plus 的 Page 对象正常工作
 *   2. 没有此配置时，Page 分页查询会退化为全量查询
 * ============================================================
 */

package com.farmhouse.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MybatisPlusConfig {

    /**
     * MyBatis-Plus 拦截器
     * 添加分页内部拦截器，指定数据库类型为 MySQL
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // 分页插件：DbType.MYSQL
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}
