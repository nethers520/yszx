package com.yunshu.zhixue.modules.content.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 学习路线内的课程项：{ courseId, name, sortOrder }（sortOrder 为课程在路线内的顺序，从 1 开始）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RouteCourseItemVO {

    private Long courseId;

    private String name;

    private Integer sortOrder;
}
