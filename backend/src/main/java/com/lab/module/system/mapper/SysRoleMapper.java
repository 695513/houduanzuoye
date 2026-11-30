package com.lab.module.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.module.system.entity.SysRole;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface SysRoleMapper extends BaseMapper<SysRole> {

    @Select("SELECT r.role_code FROM sys_role r " +
            "JOIN sys_user_role ur ON ur.role_id = r.id " +
            "WHERE ur.user_id = #{userId} ORDER BY r.sort_order")
    List<String> selectRoleCodesByUserId(@Param("userId") Long userId);
}
