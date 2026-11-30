package com.lab.module.auth.dto;

import java.util.List;
import java.util.Set;

/**
 * 当前用户信息，供前端渲染菜单与按钮。注意：不含密码字段。
 */
public record UserInfoVO(
        Long id,
        String username,
        String realName,
        String email,
        List<String> roles,
        Set<String> permissions
) {
}
