package com.lab.module.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.module.system.entity.SysUser;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface SysUserMapper extends BaseMapper<SysUser> {

    /**
     * 令牌版本 +1：退出登录、禁用用户、变更角色权限时调用。
     * 用 SQL 自增而不是先查再写，避免并发下互相覆盖。
     */
    @Update("UPDATE sys_user SET token_version = token_version + 1 WHERE id = #{userId}")
    int bumpTokenVersion(@Param("userId") Long userId);
}
