package com.yunshu.zhixue.modules.studentadmin.vo;

import lombok.Data;

import java.util.List;

/**
 * A44 学员详情聚合响应。
 */
@Data
public class StudentDetailVO {

    private StudentBasicVO basic;

    private StudentLearningVO learning;

    private StudentPracticeVO practice;

    /** 面试记录（按开始时间倒序） */
    private List<StudentInterviewVO> interviews;
}
