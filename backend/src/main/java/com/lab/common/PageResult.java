package com.lab.common;

import java.util.List;

/**
 * 分页返回结构：{ total, page, size, records }
 */
public record PageResult<T>(long total, long page, long size, List<T> records) {

    public static <T> PageResult<T> of(long total, long page, long size, List<T> records) {
        return new PageResult<>(total, page, size, records);
    }
}
