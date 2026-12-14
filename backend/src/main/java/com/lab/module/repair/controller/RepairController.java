package com.lab.module.repair.controller;

import com.lab.common.PageResult;
import com.lab.common.Result;
import com.lab.common.audit.AuditLog;
import com.lab.module.repair.dto.AssignRequest;
import com.lab.module.repair.dto.CompleteRequest;
import com.lab.module.repair.dto.RepairCreateRequest;
import com.lab.module.repair.dto.RepairVO;
import com.lab.module.repair.service.RepairService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "维修工单")
@RestController
@RequestMapping("/api/repairs")
@RequiredArgsConstructor
public class RepairController {

    private final RepairService repairService;

    @Operation(summary = "提交报修")
    @PreAuthorize("hasAuthority('repair:create')")
    @AuditLog(action = "REPAIR_CREATE", targetType = "REPAIR_TICKET", detail = "提交维修工单")
    @PostMapping
    public Result<Long> create(@Valid @RequestBody RepairCreateRequest request) {
        return Result.ok(repairService.create(request));
    }

    @Operation(summary = "我上报的工单")
    @PreAuthorize("hasAuthority('repair:mine')")
    @GetMapping("/mine")
    public Result<PageResult<RepairVO>> mine(@RequestParam(defaultValue = "1") long page,
                                             @RequestParam(defaultValue = "10") long size) {
        return Result.ok(repairService.mine(page, size));
    }

    @Operation(summary = "全部工单（维修员可只看派给自己的）")
    @PreAuthorize("hasAuthority('repair:list')")
    @GetMapping
    public Result<PageResult<RepairVO>> pageAll(@RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "10") long size,
                                                @RequestParam(required = false) String status,
                                                @RequestParam(defaultValue = "false") boolean onlyMine) {
        return Result.ok(repairService.pageAll(page, size, status, onlyMine));
    }

    @Operation(summary = "派单")
    @PreAuthorize("hasAuthority('repair:assign')")
    @AuditLog(action = "REPAIR_ASSIGN", targetType = "REPAIR_TICKET", detail = "维修派单")
    @PutMapping("/{id}/assign")
    public Result<Void> assign(@PathVariable Long id, @Valid @RequestBody AssignRequest request) {
        repairService.assign(id, request.assigneeId());
        return Result.ok();
    }

    @Operation(summary = "完成维修（只有被派单的维修员能操作）")
    @PreAuthorize("hasAuthority('repair:complete')")
    @AuditLog(action = "REPAIR_COMPLETE", targetType = "REPAIR_TICKET", detail = "完成维修")
    @PutMapping("/{id}/complete")
    public Result<Void> complete(@PathVariable Long id, @Valid @RequestBody CompleteRequest request) {
        repairService.complete(id, request.repairResult());
        return Result.ok();
    }

    @Operation(summary = "验收关闭")
    @PreAuthorize("hasAuthority('repair:close')")
    @AuditLog(action = "REPAIR_CLOSE", targetType = "REPAIR_TICKET", detail = "验收关闭工单")
    @PutMapping("/{id}/close")
    public Result<Void> close(@PathVariable Long id) {
        repairService.close(id);
        return Result.ok();
    }
}
