package com.itheima.reggie.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itheima.reggie.entity.User;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户 Mapper，继承 MyBatis-Plus 的 BaseMapper 获得通用增删改查。
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {
}
