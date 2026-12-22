package com.yunshu.zhixue.common.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 面试等级（取值与 docs/design/03.数据库设计.md 第 5 章枚举一致）。
 */
@Getter
@RequiredArgsConstructor
public enum InterviewGrade {
    EXCELLENT("excellent"),
    GOOD("good"),
    PASS("pass"),
    WEAK("weak");

    @EnumValue
    @JsonValue
    private final String code;
}
