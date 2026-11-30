package com.lab.module.repair.dto;

import jakarta.validation.constraints.NotNull;

public record AssignRequest(
        @NotNull(message = "必须指定维修员")
        Long assigneeId
) {
}
