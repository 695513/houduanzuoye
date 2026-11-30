package com.lab.security;

import com.lab.common.BusinessException;
import com.lab.common.ErrorCode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 取当前登录用户的工具类，避免每个 Service 都写一遍 SecurityContextHolder。
 */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static LoginUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof LoginUser loginUser)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "未登录或登录已失效");
        }
        return loginUser;
    }

    public static Long currentUserId() {
        return currentUser().id();
    }

    /** 管理员（拥有全局查看类权限）直接放行归属校验 */
    public static boolean isAdmin() {
        LoginUser user = currentUser();
        return user.hasRole("SUPER_ADMIN") || user.hasRole("LAB_ADMIN");
    }
}
