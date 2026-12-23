package com.yunshu.zhixue.modules.questionbank.vo;

import lombok.Data;

/**
 * 面试题删除前引用校验结果（面试题目明细）。
 */
@Data
public class InterviewQuestionRefCheckVO {

    private Long itemCount;

    public boolean hasAnyReference() {
        return itemCount != null && itemCount > 0;
    }
}
