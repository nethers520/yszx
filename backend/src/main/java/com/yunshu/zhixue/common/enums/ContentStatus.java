package com.yunshu.zhixue.common.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 内容上下架状态（取值与 docs/design/03.数据库设计.md 第 5 章枚举一致）。
 */
@Getter
@RequiredArgsConstructor
public enum ContentStatus {
    ON("on"),
    OFF("off");

    @EnumValue
    @JsonValue
    private final String code;
}
