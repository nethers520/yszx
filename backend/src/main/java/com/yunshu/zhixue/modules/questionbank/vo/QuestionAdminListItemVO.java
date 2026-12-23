package com.yunshu.zhixue.modules.questionbank.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 刷题题目列表项（A31 响应对象 QuestionAdminListItem）。
 */
@Data
public class QuestionAdminListItemVO {

    private Long id;

    private Long stageId;

    private String stageName;

    private Long subjectId;

    private String subjectName;

    /** 题型：judge / single / multi / short */
    private String type;

    /** 难度：basic / advanced */
    private String level;

    private String stem;

    private Integer sortOrder;

    /** 状态：on=上架，off=下架 */
    private String status;

    private LocalDateTime updatedAt;
}
