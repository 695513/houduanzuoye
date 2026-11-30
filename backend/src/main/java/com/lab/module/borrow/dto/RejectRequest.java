package com.lab.module.borrow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectRequest(
        @NotBlank(message = "驳回原因不能为空")
        @Size(max = 200, message = "驳回原因不能超过 200 字")
        String reason
) {
}
