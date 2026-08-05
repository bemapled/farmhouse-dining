package com.farmhouse.dto;

import lombok.Data;

/**
 * 用户信息更新请求数据传输对象
 * 所有字段均为可选，仅更新传入的非空字段
 */
@Data
public class UpdateUserDto {

    /** 新的用户昵称，可选 */
    private String name;

    /** 新的头像URL地址，可选 */
    private String avatar;

    /** 当前密码（旧密码），修改密码时必须提供，用于验证身份 */
    private String oldPassword;

    /** 新密码，修改密码时必须提供，需与oldPassword同时传入 */
    private String newPassword;
}
