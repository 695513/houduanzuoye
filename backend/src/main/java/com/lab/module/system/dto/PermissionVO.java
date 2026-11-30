package com.lab.module.system.dto;

public record PermissionVO(
        Long id,
        String permCode,
        String permName,
        String permType
) {
}
