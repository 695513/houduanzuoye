package com.lab.module.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RoleCreateRequest(

        @NotBlank(message = "角色编码不能为空")
        @Pattern(regexp = "^[A-Z][A-Z0-9_]{2,29}$", message = "角色编码需为大写字母、数字和下划线，例如 REPAIRER")
        String roleCode,

        @NotBlank(message = "角色名称不能为空")
        @Size(max = 50, message = "角色名称不能超过 50 字")
        String roleName,

        @Size(max = 200, message = "描述不能超过 200 字")
        String description
) {
}
