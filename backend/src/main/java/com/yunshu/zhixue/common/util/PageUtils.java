package com.yunshu.zhixue.common.util;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yunshu.zhixue.common.dto.PageQuery;

/**
 * 分页参数工具：把接口分页查询参数转换为 MyBatis-Plus 分页对象。
 */
public final class PageUtils {

    private PageUtils() {
    }

    public static <T> Page<T> toPage(PageQuery query) {
        return Page.of(query.getPage(), query.getSize());
    }

    public static <T> Page<T> toPage(Integer page, Integer size) {
        int p = (page == null || page < 1) ? PageQuery.DEFAULT_PAGE : page;
        int s = (size == null || size < 1) ? PageQuery.DEFAULT_SIZE : Math.min(size, PageQuery.MAX_SIZE);
        return Page.of(p, s);
    }
}
