package com.yunshu.zhixue.modules.content.vo;

import lombok.Data;

/**
 * 学科删除前引用校验结果（阶段 / 路线 / 课程 / 面试题 / 面试记录）。
 */
@Data
public class SubjectRefCheckVO {

    private Long stageCount;

    private Long routeCount;

    private Long courseCount;

    private Long interviewQuestionCount;

    private Long interviewCount;

    /** 是否存在任一引用 */
    public boolean hasAnyReference() {
        return positive(stageCount) || positive(routeCount)
                || positive(courseCount) || positive(interviewQuestionCount) || positive(interviewCount);
    }

    private boolean positive(Long value) {
        return value != null && value > 0;
    }
}
