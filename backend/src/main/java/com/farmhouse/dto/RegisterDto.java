package com.farmhouse.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 注册请求数据传输对象（DTO）
 * <p>
 * 用于接收用户注册时提交的手机号、密码和姓名。
 * 各字段都带有校验注解，确保数据的合法性和完整性。
 */
@Data
public class RegisterDto {

    /**
     * 用户手机号，作为登录账号
     * 不能为空，且必须符合中国大陆手机号格式（11位数字，以1开头）
     */
    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    /**
     * 用户密码
     * 不能为空，长度至少为6位，确保基本的安全性
     */
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, message = "密码长度不能少于6位")
    private String password;

    /**
     * 用户姓名/昵称
     * 不能为空，用于在前端展示和订单关联
     */
    @NotBlank(message = "姓名不能为空")
    private String name;
}
