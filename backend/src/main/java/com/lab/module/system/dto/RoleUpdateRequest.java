package com.lab.module.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RoleUpdateRequest(

        @NotBlank(message = "角色名称不能为空")
        @Size(max = 50, message = "角色名称不能超过 50 字")
        String roleName,

        @Size(max = 200, message = "描述不能超过 200 字")
        String description
) {
}
