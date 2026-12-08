package com.itheima.reggie.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itheima.reggie.entity.Employee;
import org.apache.ibatis.annotations.Mapper;

/**
 * 员工 Mapper（PPT 第38页 文件10-3）
 * 继承 MyBatis-Plus 的 BaseMapper，获得通用增删改查功能。
 */
@Mapper
public interface EmployeeMapper extends BaseMapper<Employee> {
}
