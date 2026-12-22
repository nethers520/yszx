package com.yunshu.zhixue.common.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 简答题 AI 三档判定（取值与 docs/design/03.数据库设计.md 第 5 章枚举一致）。
 */
@Getter
@RequiredArgsConstructor
public enum AiJudge {
    CORRECT("correct"),
    PARTIAL("partial"),
    WRONG("wrong");

    @EnumValue
    @JsonValue
    private final String code;
}
