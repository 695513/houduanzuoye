package com.lab.module.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.module.system.entity.SysPermission;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface SysPermissionMapper extends BaseMapper<SysPermission> {

    /** 某用户最终拥有的权限码（经 用户→角色→权限 三张表） */
    @Select("SELECT DISTINCT p.perm_code FROM sys_permission p " +
            "JOIN sys_role_permission rp ON rp.perm_id = p.id " +
            "JOIN sys_user_role ur ON ur.role_id = rp.role_id " +
            "WHERE ur.user_id = #{userId} ORDER BY p.perm_code")
    List<String> selectPermCodesByUserId(@Param("userId") Long userId);
}
