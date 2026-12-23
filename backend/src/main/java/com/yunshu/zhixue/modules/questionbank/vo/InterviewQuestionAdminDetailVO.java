package com.yunshu.zhixue.modules.questionbank.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 面试题详情（A38～A40 响应对象 InterviewQuestionAdminDetail）。
 */
@Data
public class InterviewQuestionAdminDetailVO {

    private Long id;

    private Long subjectId;

    private String subjectName;

    private String content;

    /** 题目内容配图地址列表（顺序即展示顺序） */
    private List<String> images;

    private String referencePoints;

    private String scoringPoints;

    /** 状态：on=上架，off=下架 */
    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
