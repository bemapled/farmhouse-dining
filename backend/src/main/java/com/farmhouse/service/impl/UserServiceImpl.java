package com.farmhouse.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.farmhouse.config.LoginInterceptor;
import com.farmhouse.dto.LoginDto;
import com.farmhouse.dto.RegisterDto;
import com.farmhouse.entity.User;
import com.farmhouse.exception.BusinessException;
import com.farmhouse.mapper.UserMapper;
import com.farmhouse.service.UserService;
import com.farmhouse.utils.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 用户服务实现类
 * 处理用户注册、登录、个人信息管理的核心业务逻辑
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    /** 用户数据访问层 */
    private final UserMapper userMapper;

    /** JWT令牌生成工具 */
    private final JwtUtil jwtUtil;

    /**
     * 用户注册
     * 1. 校验手机号是否已被注册
     * 2. 对密码进行MD5哈希处理
     * 3. 生成默认昵称（格式：游客+手机号后4位）
     * 4. 默认角色为普通顾客（CUSTOMER）
     * 5. 保存用户记录并返回
     *
     * @param dto 注册信息传输对象，包含手机号和明文密码
     * @return 注册成功后的用户实体（含自增主键ID）
     * @throws BusinessException 手机号已被注册时抛出
     */
    @Override
    public User register(RegisterDto dto) {
        // 校验手机号唯一性：查询数据库中是否已存在相同手机号的用户
        LambdaQueryWrapper<User> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(User::getPhone, dto.getPhone());
        User existUser = userMapper.selectOne(queryWrapper);
        if (existUser != null) {
            // 手机号已被注册，抛出业务异常供全局异常处理器统一处理
            throw new BusinessException("该手机号已被注册");
        }

        // 构建新用户对象
        User user = new User();
        user.setPhone(dto.getPhone());
        // 密码使用MD5哈希存储，不保存明文
        user.setPassword(DigestUtils.md5DigestAsHex(dto.getPassword().getBytes(StandardCharsets.UTF_8)));
        // 生成默认昵称：游客 + 手机号后4位
        String phone = dto.getPhone();
        user.setName("游客" + phone.substring(phone.length() - 4));
        // 默认角色为普通顾客
        user.setRole("CUSTOMER");
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());

        // 插入数据库
        userMapper.insert(user);
        log.info("用户注册成功：phone={}, userId={}", user.getPhone(), user.getId());
        return user;
    }

    /**
     * 用户登录
     * 1. 根据手机号查询用户
     * 2. 验证密码（MD5比对）
     * 3. 生成JWT令牌
     * 4. 返回令牌和用户基本信息
     *
     * @param dto 登录信息传输对象，包含手机号和明文密码
     * @return 包含token（JWT令牌）和userinfo（用户实体，密码字段已置空）的Map
     * @throws BusinessException 手机号不存在或密码错误时抛出
     */
    @Override
    public Map<String, Object> login(LoginDto dto) {
        // 根据手机号查询用户
        LambdaQueryWrapper<User> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(User::getPhone, dto.getPhone());
        User user = userMapper.selectOne(queryWrapper);
        if (user == null) {
            // 手机号未注册
            throw new BusinessException("手机号未注册");
        }

        // 比对密码：将明文密码MD5后与数据库中的哈希值比较
        String inputPasswordMd5 = DigestUtils.md5DigestAsHex(dto.getPassword().getBytes(StandardCharsets.UTF_8));
        if (!user.getPassword().equals(inputPasswordMd5)) {
            // 密码不匹配
            throw new BusinessException("密码错误");
        }

        // 检查账号状态
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException("账号已被禁用，请联系管理员");
        }

        // 生成JWT令牌，有效期默认7天
        // 生成JWT令牌，传入用户ID和角色
        String token = jwtUtil.generateToken(user.getId(), user.getRole());

        // 清除密码字段，避免敏感信息返回前端
        user.setPassword(null);

        // 组装返回数据
        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("userinfo", user);
        log.info("用户登录成功：phone={}, userId={}", user.getPhone(), user.getId());
        return result;
    }

    /**
     * 获取当前登录用户信息
     * 从LoginContext（基于ThreadLocal的请求上下文）中读取当前用户
     *
     * @return 当前登录用户的完整实体（从数据库重新查询以确保数据最新）
     * @throws BusinessException 未登录或用户不存在时抛出
     */
    @Override
    public User getCurrentUser() {
        // 从ThreadLocal中获取当前登录用户的ID
        Long currentUserId = LoginInterceptor.getCurrentUserId();
        if (currentUserId == null) {
            throw new BusinessException("请先登录");
        }
        // 从数据库重新查询，确保返回最新的用户信息
        User user = userMapper.selectById(currentUserId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        // 清除敏感字段后返回
        user.setPassword(null);
        return user;
    }

    /**
     * 更新当前用户个人信息
     * 支持修改昵称、头像，以及通过旧密码验证后修改新密码
     *
     * @param params 参数Map，可包含以下key：
     *               - name: 新昵称
     *               - avatar: 头像URL
     *               - oldPassword: 旧密码（修改密码时必须提供）
     *               - newPassword: 新密码（修改密码时必须提供）
     * @return 更新后的用户实体（不含密码）
     * @throws BusinessException 旧密码不正确时抛出
     */
    @Override
    public User updateUser(Map<String, Object> params) {
        // 获取当前登录用户
        Long currentUserId = LoginInterceptor.getCurrentUserId();
        User user = userMapper.selectById(currentUserId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        // 更新昵称
        if (params.containsKey("name")) {
            user.setName((String) params.get("name"));
        }

        // 更新头像
        if (params.containsKey("avatar")) {
            user.setAvatar((String) params.get("avatar"));
        }

        // 修改密码：需要提供旧密码验证通过后才允许修改
        if (params.containsKey("oldPassword") && params.containsKey("newPassword")) {
            String oldPasswordMd5 = DigestUtils.md5DigestAsHex(
                    ((String) params.get("oldPassword")).getBytes(StandardCharsets.UTF_8));
            // 验证旧密码是否正确
            if (!user.getPassword().equals(oldPasswordMd5)) {
                throw new BusinessException("原密码不正确");
            }
            // 设置新密码（MD5哈希后存储）
            user.setPassword(DigestUtils.md5DigestAsHex(
                    ((String) params.get("newPassword")).getBytes(StandardCharsets.UTF_8)));
        }

        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);

        // 清除密码字段后返回
        user.setPassword(null);
        log.info("用户信息更新成功：userId={}", currentUserId);
        return user;
    }
}
