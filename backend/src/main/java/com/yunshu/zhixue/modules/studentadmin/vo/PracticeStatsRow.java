package com.yunshu.zhixue.modules.studentadmin.vo;

import lombok.Data;

/**
 * 学员刷题统计查询投影。
 */
@Data
public class PracticeStatsRow {

    private Integer totalAnswers;

    private Integer correctAnswers;

    private Integer wrongQuestionCount;
}
