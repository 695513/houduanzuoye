package com.lab.module.system.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * 分配角色 / 分配权限共用：覆盖式提交。
 */
public record IdsRequest(
        @NotNull(message = "id 列表不能为空")
        List<Long> ids
) {
}
