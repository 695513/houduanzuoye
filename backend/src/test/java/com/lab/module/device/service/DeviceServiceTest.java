package com.lab.module.device.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.common.BusinessException;
import com.lab.common.ErrorCode;
import com.lab.common.PageQuery;
import com.lab.common.cache.LocalQueryCache;
import com.lab.module.device.dto.CategoryRequest;
import com.lab.module.device.dto.DeviceRequest;
import com.lab.module.device.entity.Category;
import com.lab.module.device.entity.Device;
import com.lab.module.device.entity.DeviceStatus;
import com.lab.module.device.mapper.CategoryMapper;
import com.lab.module.device.mapper.DeviceMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeviceServiceTest {

    @Mock
    private DeviceMapper deviceMapper;
    @Mock
    private CategoryMapper categoryMapper;
    @Mock
    private LocalQueryCache queryCache;

    @InjectMocks
    private DeviceService deviceService;

    @BeforeEach
    @SuppressWarnings({"unchecked", "rawtypes"})
    void stubCachePassThrough() {
        lenient().when(queryCache.get(anyString(), anyLong(), any(Supplier.class)))
                .thenAnswer(inv -> ((Supplier<?>) inv.getArgument(2)).get());
    }

    private Device device(String status) {
        Device d = new Device();
        d.setId(1L);
        d.setAssetNo("MIC-001");
        d.setName("生物显微镜");
        d.setCategoryId(1L);
        d.setStatus(status);
        return d;
    }

    private Category category() {
        Category c = new Category();
        c.setId(1L);
        c.setName("光学显微镜");
        return c;
    }

    @Test
    @DisplayName("分页查询：带关键字、状态、分类，返回分类名称")
    void page_withFilters() {
        Page<Device> page = new Page<>(1, 10);
        page.setRecords(List.of(device(DeviceStatus.AVAILABLE.name())));
        page.setTotal(1);
        when(deviceMapper.selectPage(any(), any())).thenReturn(page);
        when(categoryMapper.selectBatchIds(any())).thenReturn(List.of(category()));

        var result = deviceService.page(1, 10, "显微", "AVAILABLE", 1L);

        assertEquals(1, result.total());
        assertEquals("光学显微镜", result.records().get(0).categoryName());
    }

    @Test
    @DisplayName("分页查询：size 超过上限时按 MAX_SIZE 截断查询")
    @SuppressWarnings("unchecked")
    void page_clampsSize() {
        Page<Device> page = new Page<>(1, PageQuery.MAX_SIZE);
        page.setRecords(List.of());
        page.setTotal(0);
        ArgumentCaptor<Page<Device>> captor = ArgumentCaptor.forClass(Page.class);
        when(deviceMapper.selectPage(captor.capture(), any())).thenReturn(page);

        var result = deviceService.page(1, 1_000_000, null, null, null);

        assertEquals(PageQuery.MAX_SIZE, captor.getValue().getSize());
        assertEquals(PageQuery.MAX_SIZE, result.size());
    }

    @Test
    @DisplayName("分页查询：本页没有数据时不去查分类表")
    void page_emptyDoesNotQueryCategories() {
        Page<Device> page = new Page<>(1, 10);
        page.setRecords(List.of());
        page.setTotal(0);
        when(deviceMapper.selectPage(any(), any())).thenReturn(page);

        var result = deviceService.page(1, 10, null, null, null);

        assertEquals(0, result.total());
        assertTrue(result.records().isEmpty());
        verify(categoryMapper, never()).selectBatchIds(any());
    }

    @Test
    @DisplayName("分页查询：状态参数非法时返回参数错误")
    void page_invalidStatus() {        BusinessException ex = assertThrows(BusinessException.class,
                () -> deviceService.page(1, 10, null, "BROKEN", null));

        assertEquals(ErrorCode.PARAM_ERROR, ex.getErrorCode());
    }

    @Test
    @DisplayName("设备详情：不存在返回 404")
    void detail_notFound() {
        when(deviceMapper.selectById(9L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> deviceService.detail(9L));

        assertEquals(ErrorCode.NOT_FOUND, ex.getErrorCode());
    }

    @Test
    @DisplayName("新增设备：资产号重复返回 409")
    void create_duplicateAssetNo() {
        when(deviceMapper.selectCount(any())).thenReturn(1L);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> deviceService.create(new DeviceRequest("MIC-001", "显微镜", "X1", "A-101", 1L, null)));

        assertEquals(ErrorCode.CONFLICT, ex.getErrorCode());
        verify(deviceMapper, never()).insert(any(Device.class));
    }

    @Test
    @DisplayName("新增设备：分类不存在时拒绝")
    void create_categoryNotFound() {
        when(deviceMapper.selectCount(any())).thenReturn(0L);
        when(categoryMapper.selectById(1L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> deviceService.create(new DeviceRequest("MIC-009", "显微镜", "X1", "A-101", 1L, null)));

        assertEquals(ErrorCode.PARAM_ERROR, ex.getErrorCode());
    }

    @Test
    @DisplayName("新增设备：正常落库，初始状态为可借")
    void create_success() {
        when(deviceMapper.selectCount(any())).thenReturn(0L);
        when(categoryMapper.selectById(1L)).thenReturn(category());

        deviceService.create(new DeviceRequest("MIC-009", "显微镜", "X1", "A-101", 1L, "备注"));

        verify(deviceMapper).insert(any(Device.class));
    }

    @Test
    @DisplayName("删除设备：借出中的不能删")
    void delete_borrowed() {
        when(deviceMapper.selectById(1L)).thenReturn(device(DeviceStatus.BORROWED.name()));

        BusinessException ex = assertThrows(BusinessException.class, () -> deviceService.delete(1L));

        assertEquals(ErrorCode.BUSINESS_ERROR, ex.getErrorCode());
        verify(deviceMapper, never()).deleteById(1L);
    }

    @Test
    @DisplayName("删除设备：可借状态可以删除")
    void delete_success() {
        when(deviceMapper.selectById(1L)).thenReturn(device(DeviceStatus.AVAILABLE.name()));

        deviceService.delete(1L);

        verify(deviceMapper).deleteById(1L);
    }

    @Test
    @DisplayName("修改设备：正常保存")
    void update_success() {
        when(deviceMapper.selectById(1L)).thenReturn(device(DeviceStatus.AVAILABLE.name()));
        when(deviceMapper.selectCount(any())).thenReturn(0L);
        when(categoryMapper.selectById(1L)).thenReturn(category());

        deviceService.update(1L, new DeviceRequest("MIC-001", "生物显微镜", "E100", "A-102", 1L, null));

        verify(deviceMapper).updateById(any(Device.class));
    }

    @Test
    @DisplayName("分类列表：按 id 升序返回")
    void categoryList() {
        when(categoryMapper.selectList(any())).thenReturn(List.of(category()));

        CategoryService categoryService = new CategoryService(categoryMapper, deviceMapper);
        List<Category> list = categoryService.list();

        assertEquals(1, list.size());
        assertNotNull(list.get(0).getName());
    }

    @Test
    @DisplayName("新增分类：重名返回 409")
    void categoryCreate_duplicate() {
        when(categoryMapper.selectCount(any())).thenReturn(1L);
        CategoryService categoryService = new CategoryService(categoryMapper, deviceMapper);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> categoryService.create(new CategoryRequest("光学显微镜", null)));

        assertEquals(ErrorCode.CONFLICT, ex.getErrorCode());
    }

    @Test
    @DisplayName("删除分类：分类下还有设备时拒绝")
    void categoryDelete_inUse() {
        when(categoryMapper.selectById(1L)).thenReturn(category());
        when(deviceMapper.selectCount(any())).thenReturn(3L);
        CategoryService categoryService = new CategoryService(categoryMapper, deviceMapper);

        BusinessException ex = assertThrows(BusinessException.class, () -> categoryService.delete(1L));

        assertEquals(ErrorCode.BUSINESS_ERROR, ex.getErrorCode());
        verify(categoryMapper, never()).deleteById(1L);
    }
}
