package com.yunshu.zhixue.modules.studentadmin.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * A45 面试报告（公共结构 InterviewReport）。
 */
@Data
public class InterviewReportVO {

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

    private List<InterviewQuestionDetailVO> questions;
}
