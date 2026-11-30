package com.lab.module.borrow.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BorrowCreateRequest(

        @NotNull(message = "必须选择设备")
        Long deviceId,

        @NotBlank(message = "借用用途不能为空")
        @Size(max = 200, message = "用途不能超过 200 字")
        String purpose,

        @Min(value = 1, message = "借用天数至少 1 天")
        @Max(value = 90, message = "借用天数最多 90 天")
        Integer borrowDays
) {
}
