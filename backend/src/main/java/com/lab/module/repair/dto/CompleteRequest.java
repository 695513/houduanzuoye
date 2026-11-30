package com.lab.module.repair.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CompleteRequest(
        @NotBlank(message = "请填写维修结果")
        @Size(max = 500, message = "维修结果不能超过 500 字")
        String repairResult
) {
}
