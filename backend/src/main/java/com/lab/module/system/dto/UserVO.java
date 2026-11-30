package com.lab.module.system.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户列表/详情返回体，不含密码。
 */
public record UserVO(
        Long id,
        String username,
        String realName,
        String email,
        String phone,
        Integer status,
        List<String> roles,
        LocalDateTime createdAt
) {
}
