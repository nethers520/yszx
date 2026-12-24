package com.yunshu.zhixue.modules.studentadmin.vo;

import lombok.Data;

import java.util.List;

/**
 * A44 学员详情 · 学习部分。
 */
@Data
public class StudentLearningVO {

    /** 已学完课程数（历史完成记录总数，含已下架课程） */
    private Integer completedCourseCount;

    /** 路线进度（仅含上架路线） */
    private List<RouteProgressVO> routeProgress;

    /** 课程完成记录（历史记录，含已下架课程） */
    private List<StudentCompletionVO> completions;
}
