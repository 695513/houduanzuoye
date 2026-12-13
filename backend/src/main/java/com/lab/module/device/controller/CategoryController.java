package com.lab.module.device.controller;

import com.lab.common.Result;
import com.lab.common.audit.AuditLog;
import com.lab.module.device.dto.CategoryRequest;
import com.lab.module.device.entity.Category;
import com.lab.module.device.service.CategoryService;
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

@Tag(name = "设备分类")
@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @Operation(summary = "分类列表")
    @PreAuthorize("hasAuthority('category:list')")
    @GetMapping
    public Result<List<Category>> list() {
        return Result.ok(categoryService.list());
    }

    @Operation(summary = "新增分类")
    @PreAuthorize("hasAuthority('category:create')")
    @AuditLog(action = "CATEGORY_CREATE", targetType = "CATEGORY", detail = "新增设备分类")
    @PostMapping
    public Result<Long> create(@Valid @RequestBody CategoryRequest request) {
        return Result.ok(categoryService.create(request));
    }

    @Operation(summary = "修改分类")
    @PreAuthorize("hasAuthority('category:update')")
    @AuditLog(action = "CATEGORY_UPDATE", targetType = "CATEGORY", detail = "修改设备分类")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        categoryService.update(id, request);
        return Result.ok();
    }

    @Operation(summary = "删除分类（分类下有设备时拒绝）")
    @PreAuthorize("hasAuthority('category:delete')")
    @AuditLog(action = "CATEGORY_DELETE", targetType = "CATEGORY", detail = "删除设备分类")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return Result.ok();
    }
}
