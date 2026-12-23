package com.yunshu.zhixue.modules.questionbank.vo;

import lombok.Data;

/**
 * 刷题题目删除前引用校验结果（作答记录 / 错题记录）。
 */
@Data
public class QuestionRefCheckVO {

    private Long answerCount;

    private Long wrongQuestionCount;

    public boolean hasAnyReference() {
        return (answerCount != null && answerCount > 0)
                || (wrongQuestionCount != null && wrongQuestionCount > 0);
    }
}
