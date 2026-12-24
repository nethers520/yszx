package com.yunshu.zhixue.modules.studentadmin.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * A45 面试报告基础信息查询投影（不含题目明细）。
 */
@Data
public class StudentReportBaseVO {

    private Long interviewId;

    private Long subjectId;

    private String subjectName;

    private String status;

    private LocalDateTime startedAt;

    private LocalDateTime expireAt;

    private LocalDateTime submittedAt;

    private LocalDateTime finishedAt;

    private Integer totalScore;

    private String grade;

    private String summary;

    private String failReason;
}
