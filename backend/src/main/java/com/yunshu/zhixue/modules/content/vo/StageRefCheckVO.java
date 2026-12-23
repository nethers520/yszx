package com.yunshu.zhixue.modules.content.vo;

import lombok.Data;

/**
 * 阶段删除前引用校验结果（刷题题目 / 练习记录）。
 */
@Data
public class StageRefCheckVO {

    private Long questionCount;

    private Long practiceCount;

    /** 是否存在任一引用 */
    public boolean hasAnyReference() {
        return positive(questionCount) || positive(practiceCount);
    }

    private boolean positive(Long value) {
        return value != null && value > 0;
    }
}
