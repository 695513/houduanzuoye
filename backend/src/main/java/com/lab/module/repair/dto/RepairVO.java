package com.lab.module.repair.dto;

import java.time.LocalDateTime;

public record RepairVO(
        Long id,
        String ticketNo,
        Long deviceId,
        String deviceName,
        String assetNo,
        Long reporterId,
        String reporterName,
        Long assigneeId,
        String assigneeName,
        String faultDesc,
        String status,
        LocalDateTime assignedAt,
        LocalDateTime fixedAt,
        LocalDateTime closedAt,
        String repairResult,
        LocalDateTime createdAt
) {
}
