package com.yunshu.zhixue.modules.studentadmin.vo;

import lombok.Data;

/**
 * A44 学员详情 · 路线进度项。
 */
@Data
public class RouteProgressVO {

    private Long routeId;

    private String routeName;

    private Integer completedCourseCount;

    private Integer totalCourseCount;

    /** 完成百分比（0～100，四舍五入） */
    private Integer percent;
}
