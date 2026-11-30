package com.lab.common;

/**
 * 分页参数归一化。
 * <p>
 * 各列表接口的 page/size 直接来自查询串，不设上限时 {@code ?size=1000000}
 * 会让一次列表请求把整张表读进内存。这里统一收口：
 * <ul>
 *   <li>page 小于 1 时按第 1 页处理</li>
 *   <li>size 小于 1 时用默认值 10，大于 100 时按 100（MAX_SIZE）处理</li>
 * </ul>
 * 采用"静默收口"而不是抛参数错误，是为了让前端传 0 之类的脏值时仍能拿到正常结果。
 */
public final class PageQuery {

    /** 单页最大条数 */
    public static final long MAX_SIZE = 100;
    /** size 缺省或非法时的兜底条数，与各 Controller 的 defaultValue 保持一致 */
    public static final long DEFAULT_SIZE = 10;

    private PageQuery() {
    }

    public static long page(long page) {
        return page < 1 ? 1 : page;
    }

    public static long size(long size) {
        if (size < 1) {
            return DEFAULT_SIZE;
        }
        return Math.min(size, MAX_SIZE);
    }
}
