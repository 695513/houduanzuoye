package com.lab.module.device.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DeviceRequest(

        @NotBlank(message = "资产编号不能为空")
        @Size(max = 50, message = "资产编号不能超过 50 字")
        String assetNo,

        @NotBlank(message = "设备名称不能为空")
        @Size(max = 100, message = "设备名称不能超过 100 字")
        String name,

        @Size(max = 100, message = "型号不能超过 100 字")
        String model,

        @Size(max = 100, message = "存放位置不能超过 100 字")
        String location,

        @NotNull(message = "必须选择分类")
        Long categoryId,

        @Size(max = 200, message = "备注不能超过 200 字")
        String remark
) {
}
