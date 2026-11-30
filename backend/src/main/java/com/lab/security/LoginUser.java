package com.lab.security;

import java.util.List;
import java.util.Set;

/**
 * 放在 SecurityContext 里的当前登录用户快照（不含密码）。
 */
public record LoginUser(
        Long id,
        String username,
        String realName,
        Integer tokenVersion,
        List<String> roles,
        Set<String> permissions
) {
    public boolean hasPermission(String permCode) {
        return permissions != null && permissions.contains(permCode);
    }

    public boolean hasRole(String roleCode) {
        return roles != null && roles.contains(roleCode);
    }
}
