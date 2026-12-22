package com.yunshu.zhixue.common.response;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Getter;

import java.util.List;
import java.util.function.Function;

/**
 * 统一分页响应结构：{ list, page, size, total, totalPages }。
 *
 * <p>注意：{@code total} 使用基本类型 {@code long}，不受全局 {@code Long -> String} 序列化规则影响，
 * 在 JSON 中保持为数字（ids 为字符串，计数为数字）。</p>
 */
@Getter
public class PageResult<T> {

    private final List<T> list;
    private final int page;
    private final int size;
    private final long total;
    private final long totalPages;

    public PageResult(List<T> list, int page, int size, long total) {
        this.list = list == null ? List.of() : list;
        this.page = page;
        this.size = size;
        this.total = total;
        this.totalPages = size <= 0 ? 0 : (total + size - 1) / size;
    }

    public static <T> PageResult<T> of(List<T> list, int page, int size, long total) {
        return new PageResult<>(list, page, size, total);
    }

    public static <T> PageResult<T> empty(int page, int size) {
        return new PageResult<>(List.of(), page, size, 0);
    }

    /** 由 MyBatis-Plus 分页结果转换，并对每条记录执行映射。 */
    public static <E, T> PageResult<T> from(IPage<E> pageData, Function<E, T> mapper) {
        List<T> list = pageData.getRecords().stream().map(mapper).toList();
        return new PageResult<>(list, (int) pageData.getCurrent(), (int) pageData.getSize(), pageData.getTotal());
    }
}
