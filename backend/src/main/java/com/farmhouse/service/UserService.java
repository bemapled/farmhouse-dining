package com.farmhouse.service;

import com.farmhouse.dto.RegisterDto;
import com.farmhouse.dto.LoginDto;
import com.farmhouse.entity.User;

import java.util.Map;

/**
 * 用户服务接口
 * 定义用户注册、登录、个人信息查询与修改的核心能力
 */
public interface UserService {

    /**
     * 用户注册
     * 校验手机号唯一性，对密码进行MD5加密后保存
     *
     * @param dto 注册信息传输对象，包含手机号和密码
     * @return 注册成功后的用户实体
     */
    User register(RegisterDto dto);

    /**
     * 用户登录
     * 校验手机号和密码，验证通过后生成JWT令牌返回
     *
     * @param dto 登录信息传输对象，包含手机号和密码
     * @return 包含token令牌和用户信息的Map
     */
    Map<String, Object> login(LoginDto dto);

    /**
     * 获取当前登录用户信息
     * 从LoginInterceptor的ThreadLocal中读取当前请求的用户身份
     *
     * @return 当前登录的用户实体
     */
    User getCurrentUser();

    /**
     * 更新当前用户个人信息
     * 支持修改昵称、头像和密码
     *
     * @param params 要更新的字段键值对，key支持：name、avatar、oldPassword、newPassword
     * @return 更新后的用户实体
     */
    User updateUser(Map<String, Object> params);
}
