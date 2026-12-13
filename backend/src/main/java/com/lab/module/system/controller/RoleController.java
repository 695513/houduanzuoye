package com.lab.module.system.controller;

import com.lab.common.Result;
import com.lab.common.audit.AuditLog;
import com.lab.module.system.dto.IdsRequest;
import com.lab.module.system.dto.RoleCreateRequest;
import com.lab.module.system.dto.RoleUpdateRequest;
import com.lab.module.system.dto.RoleVO;
import com.lab.module.system.service.RoleService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "角色管理")
@RestController
@RequestMapping("/api/roles")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;

    @Operation(summary = "角色列表（含权限 id 与用户数）")
    @PreAuthorize("hasAuthority('role:list')")
    @GetMapping
    public Result<List<RoleVO>> list() {
        return Result.ok(roleService.list());
    }

    @Operation(summary = "新增角色")
    @PreAuthorize("hasAuthority('role:create')")
    @AuditLog(action = "ROLE_CREATE", targetType = "ROLE", detail = "新增角色")
    @PostMapping
    public Result<Long> create(@Valid @RequestBody RoleCreateRequest request) {
        return Result.ok(roleService.create(request));
    }

    @Operation(summary = "修改角色")
    @PreAuthorize("hasAuthority('role:update')")
    @AuditLog(action = "ROLE_UPDATE", targetType = "ROLE", detail = "修改角色")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody RoleUpdateRequest request) {
        roleService.update(id, request);
        return Result.ok();
    }

    @Operation(summary = "删除角色（内置角色或仍有用户时拒绝）")
    @PreAuthorize("hasAuthority('role:delete')")
    @AuditLog(action = "ROLE_DELETE", targetType = "ROLE", detail = "删除角色")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        roleService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "给角色分配权限（覆盖式，立即生效）")
    @PreAuthorize("hasAuthority('role:assign-perm')")
    @AuditLog(action = "ROLE_ASSIGN_PERM", targetType = "ROLE", detail = "调整角色权限")
    @PutMapping("/{id}/permissions")
    public Result<Void> assignPermissions(@PathVariable Long id, @Valid @RequestBody IdsRequest request) {
        roleService.assignPermissions(id, request.ids());
        return Result.ok();
    }
}
