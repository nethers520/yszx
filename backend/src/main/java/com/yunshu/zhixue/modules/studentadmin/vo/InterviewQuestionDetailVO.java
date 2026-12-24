package com.yunshu.zhixue.modules.studentadmin.vo;

import lombok.Data;

import java.util.List;

/**
 * A45 面试报告逐题明细（InterviewQuestionItemDetail）。
 */
@Data
public class InterviewQuestionDetailVO {

    private Integer seq;

    private Long interviewQuestionId;

    private String content;

    private List<String> images;

    private String answerText;

    /** 单题得分（仅 done 状态返回，其他状态为 null） */
    private Integer score;

    /** 单题点评（仅 done 状态返回） */
    private String comment;

    /** 参考答案要点（仅 done 状态返回） */
    private String referencePoints;
}
