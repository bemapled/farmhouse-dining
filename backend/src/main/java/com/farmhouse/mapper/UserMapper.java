package com.farmhouse.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.farmhouse.entity.User;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户数据访问层
 * 继承MyBatis-Plus的BaseMapper，自动获得CRUD基础能力
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {
    // BaseMapper 已提供完整的单表CRUD操作，无需额外定义
}
