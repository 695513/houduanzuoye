package com.lab.module.device.dto;

import java.time.LocalDateTime;

public record DeviceVO(
        Long id,
        String assetNo,
        String name,
        String model,
        String location,
        Long categoryId,
        String categoryName,
        String status,
        String remark,
        LocalDateTime createdAt
) {
}
