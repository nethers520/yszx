package com.yunshu.zhixue.modules.content.vo;

import lombok.Data;

/**
 * 课程删除前引用校验结果（完成记录 / 最近学习记录 / 学习路线引用）。
 */
@Data
public class CourseRefCheckVO {

    private Long completionCount;

    private Long recentLearningCount;

    private Long routeReferenceCount;

    public boolean hasAnyReference() {
        return (completionCount != null && completionCount > 0)
                || (recentLearningCount != null && recentLearningCount > 0)
                || (routeReferenceCount != null && routeReferenceCount > 0);
    }
}
