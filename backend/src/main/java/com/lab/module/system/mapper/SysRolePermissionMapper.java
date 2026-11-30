package com.lab.module.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.module.system.entity.SysRolePermission;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface SysRolePermissionMapper extends BaseMapper<SysRolePermission> {

    @Select("SELECT perm_id FROM sys_role_permission WHERE role_id = #{roleId} ORDER BY perm_id")
    List<Long> selectPermIdsByRoleId(@Param("roleId") Long roleId);

    @Insert("INSERT INTO sys_role_permission(role_id, perm_id) VALUES(#{roleId}, #{permId})")
    int insertRolePermission(@Param("roleId") Long roleId, @Param("permId") Long permId);
}
