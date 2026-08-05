package com.farmhouse.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;

/**
 * 登录请求数据传输对象（DTO）
 * <p>
 * 用于接收用户登录时提交的手机号和密码。
 * 使用 JSR-303 Bean Validation 进行参数校验，
 * 确保必填字段不为空。
 */
@Data
public class LoginDto {

    /**
     * 用户手机号，作为登录账号
     * 不能为空，否则校验不通过
     */
    @NotBlank(message = "手机号不能为空")
    private String phone;

    /**
     * 用户密码（明文传输，服务端进行加密比对）
     * 不能为空，否则校验不通过
     */
    @NotBlank(message = "密码不能为空")
    private String password;
}
