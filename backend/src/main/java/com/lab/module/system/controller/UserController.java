package com.lab.module.system.controller;

import com.lab.common.PageResult;
import com.lab.common.Result;
import com.lab.common.audit.AuditLog;
import com.lab.module.system.dto.IdsRequest;
import com.lab.module.system.dto.StatusRequest;
import com.lab.module.system.dto.UserCreateRequest;
import com.lab.module.system.dto.UserUpdateRequest;
import com.lab.module.system.dto.UserVO;
import com.lab.module.system.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "用户管理")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "分页查询用户")
    @PreAuthorize("hasAuthority('user:list')")
    @GetMapping
    public Result<PageResult<UserVO>> page(@RequestParam(defaultValue = "1") long page,
                                           @RequestParam(defaultValue = "10") long size,
                                           @RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) Integer status) {
        return Result.ok(userService.page(page, size, keyword, status));
    }

    @Operation(summary = "用户详情")
    @PreAuthorize("hasAuthority('user:list')")
    @GetMapping("/{id}")
    public Result<UserVO> detail(@PathVariable Long id) {
        return Result.ok(userService.detail(id));
    }

    @Operation(summary = "维修员列表（派单下拉用）")
    @PreAuthorize("hasAuthority('repair:assign')")
    @GetMapping("/repairers")
    public Result<java.util.List<com.lab.module.system.dto.RepairerVO>> repairers() {
        return Result.ok(userService.listRepairers());
    }

    @Operation(summary = "新增用户")
    @PreAuthorize("hasAuthority('user:create')")
    @AuditLog(action = "USER_CREATE", targetType = "USER", detail = "新增用户")
    @PostMapping
    public Result<Long> create(@Valid @RequestBody UserCreateRequest request) {
        return Result.ok(userService.create(request));
    }

    @Operation(summary = "修改用户基本信息")
    @PreAuthorize("hasAuthority('user:update')")
    @AuditLog(action = "USER_UPDATE", targetType = "USER", detail = "修改用户信息")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody UserUpdateRequest request) {
        userService.update(id, request);
        return Result.ok();
    }

    @Operation(summary = "删除用户")
    @PreAuthorize("hasAuthority('user:delete')")
    @AuditLog(action = "USER_DELETE", targetType = "USER", detail = "删除用户")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "禁用/启用用户（禁用会让该用户立即掉线）")
    @PreAuthorize("hasAuthority('user:status')")
    @AuditLog(action = "USER_STATUS", targetType = "USER", detail = "禁用/启用用户")
    @PatchMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        userService.updateStatus(id, request.status());
        return Result.ok();
    }

    @Operation(summary = "分配角色（覆盖式）")
    @PreAuthorize("hasAuthority('user:assign-role')")
    @AuditLog(action = "USER_ASSIGN_ROLE", targetType = "USER", detail = "调整用户角色")
    @PutMapping("/{id}/roles")
    public Result<Void> assignRoles(@PathVariable Long id, @Valid @RequestBody IdsRequest request) {
        userService.assignRoles(id, request.ids());
        return Result.ok();
    }
}
