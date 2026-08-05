package com.farmhouse.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户实体类
 * <p>
 * 对应数据库中的 user 表，存储农家院餐饮系统的所有用户信息。
 * 用户角色分为：顾客（CUSTOMER）、员工（STAFF）、管理员（ADMIN）。
 * 使用 MyBatis-Plus 的注解进行ORM映射。
 */
@Data
@TableName("user")
public class User {

    /**
     * 用户主键ID
     * 使用雪花算法（ASSIGN_ID）自动生成全局唯一ID，保证分布式环境下的唯一性
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 用户手机号
     * 同时作为登录账号使用，全局唯一，支持中国大陆手机号格式
     */
    private String phone;

    /**
     * 用户密码
     * 存储经过BCrypt等算法加密后的密文，禁止明文存储
     */
    private String password;

    /**
     * 用户姓名/昵称
     * 用于前端页面展示、订单联系人信息的默认填充
     */
    private String name;

    /**
     * 用户角色
     * 可选值：
     * - CUSTOMER：普通顾客，可以浏览菜品、下单预订
     * - STAFF：员工，可以管理订单状态、查看菜品信息
     * - ADMIN：管理员，拥有系统的全部管理权限
     */
    private String role;

    /**
     * 用户头像URL
     * 存储头像图片的访问地址，可为空
     */
    private String avatar;

    /**
     * 用户状态
     * 1 表示启用（正常状态），0 表示禁用（无法登录和使用系统）
     */
    private Integer status;

    /**
     * 记录创建时间
     * 由 MyBatis-Plus 在插入数据时自动填充当前时间，无需手动设置
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 记录最后更新时间
     * 由 MyBatis-Plus 在插入和更新时自动填充当前时间，无需手动设置
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
