package com.yunshu.zhixue.modules.studentadmin.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * A44 学员详情 · 面试记录列表项。
 */
@Data
public class StudentInterviewVO {

    private Long interviewId;

    private Long subjectId;

    private String subjectName;

    private String status;

    private LocalDateTime startedAt;

    private LocalDateTime submittedAt;

    private LocalDateTime finishedAt;

    private Integer totalScore;

    private String grade;
}
