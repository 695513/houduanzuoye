package com.lab.module.system.dto;

import java.time.LocalDateTime;

public record OperationLogVO(
        Long id,
        Long userId,
        String username,
        String action,
        String targetType,
        Long targetId,
        String detail,
        String ip,
        LocalDateTime createdAt
) {
}
