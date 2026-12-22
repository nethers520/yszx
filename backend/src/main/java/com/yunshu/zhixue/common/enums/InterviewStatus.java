package com.yunshu.zhixue.common.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 面试状态机：ongoing -> scoring -> done / failed；ongoing 超时或放弃 -> expired（取值与 docs/design/03.数据库设计.md 第 5 章枚举一致）。
 */
@Getter
@RequiredArgsConstructor
public enum InterviewStatus {
    ONGOING("ongoing"),
    SCORING("scoring"),
    DONE("done"),
    FAILED("failed"),
    EXPIRED("expired");

    @EnumValue
    @JsonValue
    private final String code;
}
