package com.yunshu.zhixue.common.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 账号状态（学员 / 系统用户）（取值与 docs/design/03.数据库设计.md 第 5 章枚举一致）。
 */
@Getter
@RequiredArgsConstructor
public enum AccountStatus {
    ENABLED("enabled"),
    DISABLED("disabled");

    @EnumValue
    @JsonValue
    private final String code;
}
