package com.yunshu.zhixue.modules.studentadmin.vo;

import lombok.Data;

import java.util.List;

/**
 * A44 学员详情 · 刷题部分。
 */
@Data
public class StudentPracticeVO {

    private Integer totalAnswers;

    private Integer correctAnswers;

    /** 正确率（0～100，四舍五入；无作答记录时为 null） */
    private Integer correctRate;

    /** 当前错题数（status=active） */
    private Integer wrongQuestionCount;

    /** 已完成的练习记录（按完成时间倒序） */
    private List<FinishedPracticeVO> finishedPractices;
}
