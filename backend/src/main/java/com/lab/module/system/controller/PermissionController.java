package com.lab.module.system.controller;

import com.lab.common.Result;
import com.lab.module.system.dto.PermissionVO;
import com.lab.module.system.service.PermissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "权限")
@RestController
@RequestMapping("/api/permissions")
@RequiredArgsConstructor
public class PermissionController {

    private final PermissionService permissionService;

    @Operation(summary = "全部权限点（给角色分配权限时用）")
    @PreAuthorize("hasAuthority('permission:list')")
    @GetMapping
    public Result<List<PermissionVO>> list() {
        return Result.ok(permissionService.list());
    }
}
