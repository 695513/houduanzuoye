package com.lab.module.device.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank(message = "分类名称不能为空")
        @Size(max = 50, message = "分类名称不能超过 50 字")
        String name,

        @Size(max = 200, message = "描述不能超过 200 字")
        String description
) {
}
