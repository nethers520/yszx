package com.yunshu.zhixue.modules.content.vo;

import java.util.List;

/**
 * A24 课程编排响应：{ routeId, courses: [{ courseId, name, sortOrder }] }。
 */
public record RouteArrangeVO(Long routeId, List<RouteCourseItemVO> courses) {
}
