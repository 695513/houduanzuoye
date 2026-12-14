package com.lab.module.device.controller;

import com.lab.common.PageResult;
import com.lab.common.Result;
import com.lab.common.audit.AuditLog;
import com.lab.module.device.dto.DeviceRequest;
import com.lab.module.device.dto.DeviceVO;
import com.lab.module.device.service.DeviceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "设备")
@RestController
@RequestMapping("/api/devices")
@RequiredArgsConstructor
public class DeviceController {

    private final DeviceService deviceService;

    @Operation(summary = "分页查询设备（支持关键字、状态、分类）")
    @PreAuthorize("hasAuthority('device:list')")
    @GetMapping
    public Result<PageResult<DeviceVO>> page(@RequestParam(defaultValue = "1") long page,
                                             @RequestParam(defaultValue = "10") long size,
                                             @RequestParam(required = false) String keyword,
                                             @RequestParam(required = false) String status,
                                             @RequestParam(required = false) Long categoryId) {
        return Result.ok(deviceService.page(page, size, keyword, status, categoryId));
    }

    @Operation(summary = "设备详情")
    @PreAuthorize("hasAuthority('device:list')")
    @GetMapping("/{id}")
    public Result<DeviceVO> detail(@PathVariable Long id) {
        return Result.ok(deviceService.detail(id));
    }

    @Operation(summary = "新增设备")
    @PreAuthorize("hasAuthority('device:create')")
    @AuditLog(action = "DEVICE_CREATE", targetType = "DEVICE", detail = "新增设备")
    @PostMapping
    public Result<Long> create(@Valid @RequestBody DeviceRequest request) {
        return Result.ok(deviceService.create(request));
    }

    @Operation(summary = "修改设备")
    @PreAuthorize("hasAuthority('device:update')")
    @AuditLog(action = "DEVICE_UPDATE", targetType = "DEVICE", detail = "修改设备")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody DeviceRequest request) {
        deviceService.update(id, request);
        return Result.ok();
    }

    @Operation(summary = "删除设备（借出中或维修中拒绝）")
    @PreAuthorize("hasAuthority('device:delete')")
    @AuditLog(action = "DEVICE_DELETE", targetType = "DEVICE", detail = "删除设备")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        deviceService.delete(id);
        return Result.ok();
    }
}
