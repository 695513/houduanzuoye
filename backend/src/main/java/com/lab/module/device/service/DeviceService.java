package com.lab.module.device.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.common.BusinessException;
import com.lab.common.ErrorCode;
import com.lab.common.PageQuery;
import com.lab.common.PageResult;
import com.lab.common.cache.LocalQueryCache;
import com.lab.module.device.dto.DeviceRequest;
import com.lab.module.device.dto.DeviceVO;
import com.lab.module.device.entity.Category;
import com.lab.module.device.entity.Device;
import com.lab.module.device.entity.DeviceStatus;
import com.lab.module.device.mapper.CategoryMapper;
import com.lab.module.device.mapper.DeviceMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeviceService {

    /** 设备列表/详情缓存 TTL（秒）：读多写少，写操作由 MyBatis 拦截器主动失效 */
    private static final long CACHE_TTL_SECONDS = 30;

    private final DeviceMapper deviceMapper;
    private final CategoryMapper categoryMapper;
    private final LocalQueryCache queryCache;

    /** 服务端分页 + 关键字（资产号/名称）+ 状态 + 分类筛选 */
    public PageResult<DeviceVO> page(long page, long size, String keyword, String status, Long categoryId) {
        long current = PageQuery.page(page);
        long pageSize = PageQuery.size(size);
        String normalizedStatus = status == null ? "" : status.trim();
        if (!normalizedStatus.isEmpty() && !DeviceStatus.isValid(normalizedStatus)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "设备状态不合法");
        }
        String normalizedKeyword = keyword == null ? "" : keyword.trim();
        String cacheKey = "device:page:" + current + ":" + pageSize + ":" + normalizedKeyword
                + ":" + normalizedStatus + ":" + (categoryId == null ? "" : categoryId);
        return queryCache.get(cacheKey, CACHE_TTL_SECONDS,
                () -> loadPage(current, pageSize, normalizedKeyword, normalizedStatus, categoryId));
    }

    private PageResult<DeviceVO> loadPage(long current, long pageSize, String keyword, String status, Long categoryId) {
        LambdaQueryWrapper<Device> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(Device::getAssetNo, keyword).or().like(Device::getName, keyword));
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(Device::getStatus, status);
        }
        if (categoryId != null) {
            wrapper.eq(Device::getCategoryId, categoryId);
        }
        wrapper.orderByAsc(Device::getId);

        Page<Device> result = deviceMapper.selectPage(new Page<>(current, pageSize), wrapper);
        List<Device> devices = result.getRecords();
        Map<Long, String> categoryNames = loadCategoryNames(devices);
        List<DeviceVO> records = devices.stream()
                .map(device -> toVO(device, categoryNames.get(device.getCategoryId())))
                .toList();
        return PageResult.of(result.getTotal(), current, pageSize, records);
    }

    /**
     * 只取本页真正用到的那几个分类。
     * 原先每翻一页都 selectList(null) 把整张分类表搬进内存，分类一多就是白白多读一遍。
     */
    private Map<Long, String> loadCategoryNames(List<Device> devices) {
        List<Long> categoryIds = devices.stream()
                .map(Device::getCategoryId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (categoryIds.isEmpty()) {
            return Map.of();
        }
        return categoryMapper.selectBatchIds(categoryIds).stream()
                .collect(Collectors.toMap(Category::getId, Category::getName, (a, b) -> a));
    }

    public DeviceVO detail(Long id) {
        DeviceVO vo = queryCache.get("device:detail:" + id, CACHE_TTL_SECONDS, () -> {
            Device device = deviceMapper.selectById(id);
            if (device == null) {
                // 返回 null 会被缓存为「空值」（短 TTL），防缓存穿透
                return null;
            }
            Category category = categoryMapper.selectById(device.getCategoryId());
            return toVO(device, category == null ? null : category.getName());
        });
        if (vo == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "设备不存在");
        }
        return vo;
    }

    public Long create(DeviceRequest request) {
        checkAssetNoUnique(request.assetNo(), null);
        requireCategory(request.categoryId());

        Device device = new Device();
        device.setAssetNo(request.assetNo().trim());
        device.setName(request.name().trim());
        device.setModel(request.model());
        device.setLocation(request.location());
        device.setCategoryId(request.categoryId());
        device.setStatus(DeviceStatus.AVAILABLE.name());
        device.setRemark(request.remark());
        deviceMapper.insert(device);
        log.info("新增设备 id={} assetNo={}", device.getId(), device.getAssetNo());
        return device.getId();
    }

    public void update(Long id, DeviceRequest request) {
        requireDevice(id);
        checkAssetNoUnique(request.assetNo(), id);
        requireCategory(request.categoryId());

        Device update = new Device();
        update.setId(id);
        update.setAssetNo(request.assetNo().trim());
        update.setName(request.name().trim());
        update.setModel(request.model());
        update.setLocation(request.location());
        update.setCategoryId(request.categoryId());
        update.setRemark(request.remark());
        deviceMapper.updateById(update);
    }

    /** 借出中或维修中的设备不能删，避免单据指向不存在的设备 */
    public void delete(Long id) {
        Device device = requireDevice(id);
        if (DeviceStatus.BORROWED.name().equals(device.getStatus())
                || DeviceStatus.REPAIRING.name().equals(device.getStatus())) {
            throw new BusinessException(ErrorCode.BUSINESS_ERROR, "设备正在借出或维修中，不能删除");
        }
        deviceMapper.deleteById(id);
        log.info("删除设备 id={} assetNo={}", id, device.getAssetNo());
    }

    private void checkAssetNoUnique(String assetNo, Long excludeId) {
        LambdaQueryWrapper<Device> wrapper = new LambdaQueryWrapper<Device>()
                .eq(Device::getAssetNo, assetNo.trim());
        if (excludeId != null) {
            wrapper.ne(Device::getId, excludeId);
        }
        if (deviceMapper.selectCount(wrapper) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "资产编号已存在");
        }
    }

    private Category requireCategory(Long categoryId) {
        Category category = categoryMapper.selectById(categoryId);
        if (category == null) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "分类不存在");
        }
        return category;
    }

    private Device requireDevice(Long id) {
        Device device = deviceMapper.selectById(id);
        if (device == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "设备不存在");
        }
        return device;
    }

    private DeviceVO toVO(Device device, String categoryName) {
        return new DeviceVO(device.getId(), device.getAssetNo(), device.getName(), device.getModel(),
                device.getLocation(), device.getCategoryId(), categoryName, device.getStatus(),
                device.getRemark(), device.getCreatedAt());
    }
}
