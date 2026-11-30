package com.lab.module.device.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lab.common.BusinessException;
import com.lab.common.ErrorCode;
import com.lab.module.device.dto.CategoryRequest;
import com.lab.module.device.entity.Category;
import com.lab.module.device.entity.Device;
import com.lab.module.device.mapper.CategoryMapper;
import com.lab.module.device.mapper.DeviceMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryMapper categoryMapper;
    private final DeviceMapper deviceMapper;

    public List<Category> list() {
        return categoryMapper.selectList(new LambdaQueryWrapper<Category>().orderByAsc(Category::getId));
    }

    public Long create(CategoryRequest request) {
        String name = request.name().trim();
        if (categoryMapper.selectCount(new LambdaQueryWrapper<Category>().eq(Category::getName, name)) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "分类名称已存在");
        }
        Category category = new Category();
        category.setName(name);
        category.setDescription(request.description());
        categoryMapper.insert(category);
        return category.getId();
    }

    public void update(Long id, CategoryRequest request) {
        Category exists = categoryMapper.selectById(id);
        if (exists == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "分类不存在");
        }
        String name = request.name().trim();
        Long sameName = categoryMapper.selectCount(new LambdaQueryWrapper<Category>()
                .eq(Category::getName, name).ne(Category::getId, id));
        if (sameName > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "分类名称已存在");
        }
        Category update = new Category();
        update.setId(id);
        update.setName(name);
        update.setDescription(request.description());
        categoryMapper.updateById(update);
    }

    /** 分类下还有设备时不允许删除，避免设备变成"孤儿" */
    public void delete(Long id) {
        if (categoryMapper.selectById(id) == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "分类不存在");
        }
        long deviceCount = deviceMapper.selectCount(new LambdaQueryWrapper<Device>().eq(Device::getCategoryId, id));
        if (deviceCount > 0) {
            throw new BusinessException(ErrorCode.BUSINESS_ERROR,
                    "该分类下还有 " + deviceCount + " 台设备，请先移除设备");
        }
        categoryMapper.deleteById(id);
        log.info("删除设备分类 id={}", id);
    }
}
