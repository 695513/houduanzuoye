package com.lab.common;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 分页参数收口的边界测试：脏输入不能让列表接口把整张表读进内存。
 */
class PageQueryTest {

    @Test
    @DisplayName("page：小于 1 一律归一到第 1 页，正常值原样返回")
    void page_normalize() {
        assertEquals(1, PageQuery.page(0));
        assertEquals(1, PageQuery.page(-5));
        assertEquals(1, PageQuery.page(1));
        assertEquals(3, PageQuery.page(3));
    }

    @Test
    @DisplayName("size：小于 1 用默认值，超过上限按 MAX_SIZE 截断")
    void size_normalize() {
        assertEquals(PageQuery.DEFAULT_SIZE, PageQuery.size(0));
        assertEquals(PageQuery.DEFAULT_SIZE, PageQuery.size(-1));
        assertEquals(20, PageQuery.size(20));
        assertEquals(PageQuery.MAX_SIZE, PageQuery.size(1_000_000));
    }
}
