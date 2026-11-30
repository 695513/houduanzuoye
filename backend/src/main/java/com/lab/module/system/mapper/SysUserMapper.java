package com.lab.module.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.module.system.entity.SysUser;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface SysUserMapper extends BaseMapper<SysUser> {

    /**
     * 令牌版本 +1：退出登录、禁用用户、变更角色权限时调用。
     * 用 SQL 自增而不是先查再写，避免并发下互相覆盖。
     */
    @Update("UPDATE sys_user SET token_version = token_version + 1 WHERE id = #{userId}")
    int bumpTokenVersion(@Param("userId") Long userId);

    /** 按角色编码查在职用户，派单时选维修员用 */
    @Select("SELECT u.id, u.username, u.real_name FROM sys_user u " +
            "JOIN sys_user_role ur ON ur.user_id = u.id " +
            "JOIN sys_role r ON r.id = ur.role_id " +
            "WHERE r.role_code = #{roleCode} AND u.status = 1 ORDER BY u.id")
    List<SysUser> selectByRoleCode(@Param("roleCode") String roleCode);
}
