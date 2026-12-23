package com.yunshu.zhixue.modules.content.vo;

import lombok.Data;

/**
 * A67 学科管理全局统计（不区分上下架；计数使用基本类型 long，JSON 保持数字）。
 */
@Data
public class SubjectStatsVO {

    /** 学科总数（全部学科） */
    private long subjectTotal;

    /** 有阶段的学科数（存在至少 1 个阶段的学科） */
    private long subjectWithStageCount;

    /** 阶段总数（全部学科下全部阶段） */
    private long stageTotal;

    /** 题目总数（全部阶段下全部刷题题目） */
    private long questionTotal;
}
