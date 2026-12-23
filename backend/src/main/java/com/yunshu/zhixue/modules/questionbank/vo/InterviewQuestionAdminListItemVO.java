package com.yunshu.zhixue.modules.questionbank.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 面试题列表项（A37 响应对象 InterviewQuestionAdminListItem）。
 */
@Data
public class InterviewQuestionAdminListItemVO {

    private Long id;

    private Long subjectId;

    private String subjectName;

    private String content;

    /** 状态：on=上架，off=下架 */
    private String status;

    private LocalDateTime updatedAt;
}
