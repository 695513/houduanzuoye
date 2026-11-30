package com.lab.module.repair.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RepairCreateRequest(

        @NotNull(message = "必须选择设备")
        Long deviceId,

        @NotBlank(message = "故障描述不能为空")
        @Size(max = 500, message = "故障描述不能超过 500 字")
        String faultDesc
) {
}
