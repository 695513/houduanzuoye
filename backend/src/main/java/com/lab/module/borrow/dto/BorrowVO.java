package com.lab.module.borrow.dto;

import java.time.LocalDateTime;

public record BorrowVO(
        Long id,
        String orderNo,
        Long deviceId,
        String deviceName,
        String assetNo,
        Long userId,
        String userName,
        String purpose,
        String status,
        Long approveBy,
        LocalDateTime approveAt,
        String rejectReason,
        LocalDateTime dueAt,
        LocalDateTime returnAt,
        Integer renewCount,
        LocalDateTime createdAt
) {
}
