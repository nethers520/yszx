package com.yunshu.zhixue.modules.content.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * A24 课程编排请求体：有序的课程 ID 列表（可为空数组，不允许重复，每门课程须归属该路线所属学科）。
 */
@Data
public class RouteCoursesUpdateRequest {

    @NotNull(message = "课程列表不能为空，如清空请传空数组")
    private List<@NotNull(message = "课程 ID 不能为空") Long> courseIds;
}
