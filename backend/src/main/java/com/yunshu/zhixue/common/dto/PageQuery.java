package com.yunshu.zhixue.common.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

/**
 * 通用分页查询参数（查询参数绑定对象）：page 从 1 开始，默认 1；size 默认 10，最大 50。
 */
@Getter
@Setter
public class PageQuery {

    public static final int DEFAULT_PAGE = 1;
    public static final int DEFAULT_SIZE = 10;
    public static final int MAX_SIZE = 50;

    @Min(value = 1, message = "页码最小为 1")
    private Integer page = DEFAULT_PAGE;

    @Min(value = 1, message = "每页条数最小为 1")
    @Max(value = MAX_SIZE, message = "每页条数最大为 50")
    private Integer size = DEFAULT_SIZE;
}
