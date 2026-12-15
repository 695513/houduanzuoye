package com.lab.module.borrow.controller;

import com.lab.common.PageResult;
import com.lab.common.Result;
import com.lab.common.audit.AuditLog;
import com.lab.common.ratelimit.RateLimit;
import com.lab.common.ratelimit.RateLimitKey;
import com.lab.module.borrow.dto.BorrowCreateRequest;
import com.lab.module.borrow.dto.BorrowVO;
import com.lab.module.borrow.dto.RejectRequest;
import com.lab.module.borrow.service.BorrowService;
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
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "设备借用")
@RestController
@RequestMapping("/api/borrows")
@RequiredArgsConstructor
public class BorrowController {

    private final BorrowService borrowService;

    @Operation(summary = "提交借用申请")
    @PreAuthorize("hasAuthority('borrow:create')")
    @RateLimit(limit = 10, windowSeconds = 60, key = RateLimitKey.USER)
    @AuditLog(action = "BORROW_CREATE", targetType = "BORROW_ORDER", detail = "提交借用申请")
    @PostMapping
    public Result<Long> create(@Valid @RequestBody BorrowCreateRequest request,
                               @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        return Result.ok(borrowService.create(request, idempotencyKey));
    }

    @Operation(summary = "我的借用单")
    @PreAuthorize("hasAuthority('borrow:mine')")
    @GetMapping("/mine")
    public Result<PageResult<BorrowVO>> mine(@RequestParam(defaultValue = "1") long page,
                                             @RequestParam(defaultValue = "10") long size) {
        return Result.ok(borrowService.mine(page, size));
    }

    @Operation(summary = "全部借用单（管理员）")
    @PreAuthorize("hasAuthority('borrow:list')")
    @GetMapping
    public Result<PageResult<BorrowVO>> pageAll(@RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "10") long size,
                                                @RequestParam(required = false) String status,
                                                @RequestParam(required = false) String keyword) {
        return Result.ok(borrowService.pageAll(page, size, status, keyword));
    }

    @Operation(summary = "借用单详情（本人或有全局查看权限）")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public Result<BorrowVO> detail(@PathVariable Long id) {
        return Result.ok(borrowService.detail(id));
    }

    @Operation(summary = "审批通过")
    @PreAuthorize("hasAuthority('borrow:approve')")
    @AuditLog(action = "BORROW_APPROVE", targetType = "BORROW_ORDER", detail = "审批通过借用单")
    @PutMapping("/{id}/approve")
    public Result<Void> approve(@PathVariable Long id) {
        borrowService.approve(id);
        return Result.ok();
    }

    @Operation(summary = "驳回申请")
    @PreAuthorize("hasAuthority('borrow:reject')")
    @AuditLog(action = "BORROW_REJECT", targetType = "BORROW_ORDER", detail = "驳回借用申请")
    @PutMapping("/{id}/reject")
    public Result<Void> reject(@PathVariable Long id, @Valid @RequestBody RejectRequest request) {
        borrowService.reject(id, request.reason());
        return Result.ok();
    }

    @Operation(summary = "确认领用（审批通过后，设备交到学生手上）")
    @PreAuthorize("hasAuthority('borrow:approve')")
    @AuditLog(action = "BORROW_PICKUP", targetType = "BORROW_ORDER", detail = "确认领用，设备借出")
    @PutMapping("/{id}/pickup")
    public Result<Void> pickup(@PathVariable Long id) {
        borrowService.pickup(id);
        return Result.ok();
    }

    @Operation(summary = "确认归还")
    @PreAuthorize("hasAuthority('borrow:return')")
    @AuditLog(action = "BORROW_RETURN", targetType = "BORROW_ORDER", detail = "确认归还借用单")
    @PutMapping("/{id}/return")
    public Result<Void> giveBack(@PathVariable Long id) {
        borrowService.giveBack(id);
        return Result.ok();
    }

    @Operation(summary = "续借（已借出且未逾期，最多 2 次，每次顺延 7 天）")
    @PreAuthorize("hasAuthority('borrow:renew')")
    @AuditLog(action = "BORROW_RENEW", targetType = "BORROW_ORDER", detail = "续借借用单")
    @PutMapping("/{id}/renew")
    public Result<BorrowVO> renew(@PathVariable Long id) {
        return Result.ok(borrowService.renew(id));
    }

    @Operation(summary = "手动触发逾期标记（定时任务的兜底入口，返回本次标记条数）")
    @PreAuthorize("hasAuthority('borrow:list')")
    @PostMapping("/overdue/mark")
    public Result<Integer> markOverdue() {
        return Result.ok(borrowService.markOverdue());
    }

    @Operation(summary = "撤销自己的借用单")
    @PreAuthorize("hasAuthority('borrow:cancel')")
    @AuditLog(action = "BORROW_CANCEL", targetType = "BORROW_ORDER", detail = "撤销借用单")
    @PutMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        borrowService.cancel(id);
        return Result.ok();
    }

    @Operation(summary = "提交归还申请（学生，借用中/逾期 -> 待验收）")
    @AuditLog(action = "BORROW_RETURN_APPLY", targetType = "BORROW_ORDER", detail = "学生提交归还申请")
    @PreAuthorize("hasAuthority('borrow:return-apply')")
    @PutMapping("/{id}/return-apply")
    public Result<Void> applyReturn(@PathVariable Long id) {
        borrowService.applyReturn(id);
        return Result.ok();
    }

    @Operation(summary = "归还验收通过（管理员，待验收 -> 已归还，设备回可借）")
    @AuditLog(action = "BORROW_RETURN_ACCEPT", targetType = "BORROW_ORDER", detail = "归还验收通过")
    @PreAuthorize("hasAuthority('borrow:return')")
    @PutMapping("/{id}/return-accept")
    public Result<Void> acceptReturn(@PathVariable Long id) {
        borrowService.acceptReturn(id);
        return Result.ok();
    }

    @Operation(summary = "归还验收不通过（管理员，待验收 -> 借用中，学生继续保管）")
    @AuditLog(action = "BORROW_RETURN_REJECT", targetType = "BORROW_ORDER", detail = "归还验收不通过")
    @PreAuthorize("hasAuthority('borrow:return')")
    @PutMapping("/{id}/return-reject")
    public Result<Void> rejectReturn(@PathVariable Long id) {
        borrowService.rejectReturn(id);
        return Result.ok();
    }
}
