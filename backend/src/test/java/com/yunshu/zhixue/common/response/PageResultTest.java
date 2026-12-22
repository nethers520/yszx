package com.yunshu.zhixue.common.response;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PageResultTest {

    @Test
    void totalPages_roundsUp() {
        PageResult<String> result = PageResult.of(List.of("a"), 1, 10, 21);
        assertEquals(3L, result.getTotalPages());
        assertEquals(1, result.getPage());
        assertEquals(10, result.getSize());
        assertEquals(21L, result.getTotal());
    }

    @Test
    void totalPages_whenTotalIsZero_isZero() {
        PageResult<String> result = PageResult.empty(1, 10);
        assertEquals(0L, result.getTotalPages());
        assertTrue(result.getList().isEmpty());
    }

    @Test
    void from_mybatisPlusPage_mapsRecords() {
        Page<Integer> page = Page.of(2, 5);
        page.setRecords(List.of(1, 2, 3));
        page.setTotal(12);
        PageResult<String> result = PageResult.from(page, String::valueOf);
        assertEquals(List.of("1", "2", "3"), result.getList());
        assertEquals(2, result.getPage());
        assertEquals(5, result.getSize());
        assertEquals(12L, result.getTotal());
        assertEquals(3L, result.getTotalPages());
    }
}
