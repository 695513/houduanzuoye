package com.lab.module.system.dto;

import java.util.List;

public record RoleVO(
        Long id,
        String roleCode,
        String roleName,
        String description,
        List<Long> permissionIds,
        List<String> permissionCodes,
        Integer userCount
) {
}
