package com.lab.module.device.service;

import com.lab.common.BusinessException;
import com.lab.common.ErrorCode;
import com.lab.module.device.dto.CategoryRequest;
import com.lab.module.device.entity.Category;
import com.lab.module.device.mapper.CategoryMapper;
import com.lab.module.device.mapper.DeviceMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryMapper categoryMapper;
    @Mock
    private DeviceMapper deviceMapper;

    @InjectMocks
    private CategoryService categoryService;

    private Category category() {
        Category c = new Category();
        c.setId(1L);
        c.setName("光学显微镜");
        return c;
    }

    @Test
    @DisplayName("新增分类：名称不重复时落库")
    void create_success() {
        when(categoryMapper.selectCount(any())).thenReturn(0L);

        categoryService.create(new CategoryRequest("电子测量", "示波器等"));

        verify(categoryMapper).insert(any(Category.class));
    }

    @Test
    @DisplayName("修改分类：分类不存在返回 404")
    void update_notFound() {
        when(categoryMapper.selectById(99L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> categoryService.update(99L, new CategoryRequest("新名字", null)));

        assertEquals(ErrorCode.NOT_FOUND, ex.getErrorCode());
    }

    @Test
    @DisplayName("修改分类：与其他分类重名返回 409")
    void update_duplicateName() {
        when(categoryMapper.selectById(1L)).thenReturn(category());
        when(categoryMapper.selectCount(any())).thenReturn(1L);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> categoryService.update(1L, new CategoryRequest("离心分离", null)));

        assertEquals(ErrorCode.CONFLICT, ex.getErrorCode());
        verify(categoryMapper, never()).updateById(any(Category.class));
    }

    @Test
    @DisplayName("修改分类：正常保存")
    void update_success() {
        when(categoryMapper.selectById(1L)).thenReturn(category());
        when(categoryMapper.selectCount(any())).thenReturn(0L);

        categoryService.update(1L, new CategoryRequest("光学显微镜（新）", "备注"));

        verify(categoryMapper).updateById(any(Category.class));
    }

    @Test
    @DisplayName("删除分类：分类不存在返回 404")
    void delete_notFound() {
        when(categoryMapper.selectById(2L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> categoryService.delete(2L));

        assertEquals(ErrorCode.NOT_FOUND, ex.getErrorCode());
    }

    @Test
    @DisplayName("删除分类：空分类可以删除")
    void delete_success() {
        when(categoryMapper.selectById(1L)).thenReturn(category());
        when(deviceMapper.selectCount(any())).thenReturn(0L);

        categoryService.delete(1L);

        verify(categoryMapper).deleteById(1L);
    }
}
