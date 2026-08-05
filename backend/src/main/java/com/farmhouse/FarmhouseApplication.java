/*
 * ============================================================
 * FarmhouseApplication.java — SpringBoot 启动类
 * ============================================================
 * 功能说明：
 *   1. SpringBoot 应用主入口
 *   2. 通过 @MapperScan 自动扫描 MyBatis-Plus Mapper 接口
 * ============================================================
 */

package com.farmhouse;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.farmhouse.mapper")  // 扫描 Mapper 接口所在包
public class FarmhouseApplication {

    public static void main(String[] args) {
        SpringApplication.run(FarmhouseApplication.class, args);
        System.out.println("========================================");
        System.out.println("  农家乐订餐管理系统启动成功！");
        System.out.println("  Base URL: http://localhost:8080/api");
        System.out.println("========================================");
    }
}
