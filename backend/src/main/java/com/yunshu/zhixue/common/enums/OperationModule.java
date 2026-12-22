package com.yunshu.zhixue.common.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 操作日志模块编码（取值与 docs/design/03.数据库设计.md 第 5 章枚举一致）。
 */
@Getter
@RequiredArgsConstructor
public enum OperationModule {
    AUTH("auth", "登录认证"),
    SUBJECT("subject", "学科管理"),
    STAGE("stage", "阶段管理"),
    ROUTE("route", "学习路线管理"),
    COURSE("course", "B 站课程库"),
    QUESTION("question", "刷题题库"),
    INTERVIEW_Q("interview_q", "面试题库"),
    STUDENT("student", "学员管理"),
    USER("user", "系统用户管理"),
    ROLE("role", "角色管理"),
    SETTING("setting", "系统设置"),
    LOG("log", "操作日志");

    @EnumValue
    @JsonValue
    private final String code;

    /** 中文名称（用于操作日志导出等展示场景） */
    private final String label;

    /** 按编码查找枚举，不存在返回 null（用于入参枚举校验） */
    public static OperationModule fromCode(String code) {
        for (OperationModule value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }

    /** 编码转中文名称，未知编码原样返回 */
    public static String labelOf(String code) {
        OperationModule value = fromCode(code);
        return value == null ? code : value.label;
    }
}
