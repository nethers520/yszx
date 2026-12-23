package com.yunshu.zhixue.modules.questionbank.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 刷题题目详情（A32～A34 响应对象 QuestionAdminDetail）。
 */
@Data
public class QuestionAdminDetailVO {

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

    private String analysis;

    /** 仅简答题有值，其他题型为 null */
    private String referenceAnswer;

    /** 仅简答题有值，其他题型为 null */
    private String scoringPoints;

    private QuestionAssetsVO assets;

    /** 选项：judge / short 为空数组 */
    private List<QuestionOptionVO> options;

    /** 正确选项标识：judge 为 ["T"] / ["F"]，short 为 [] */
    private List<String> correctOptionKeys;

    private Integer sortOrder;

    /** 状态：on=上架，off=下架 */
    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
