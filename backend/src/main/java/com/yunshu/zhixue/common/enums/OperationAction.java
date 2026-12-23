package com.yunshu.zhixue.common.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 操作日志动作编码（取值与 docs/design/03.数据库设计.md 第 5 章枚举一致）。
 */
@Getter
@RequiredArgsConstructor
public enum OperationAction {
    LOGIN("login", "登录"),
    CREATE("create", "新增"),
    UPDATE("update", "编辑"),
    DELETE("delete", "删除"),
    ONLINE("online", "上架"),
    OFFLINE("offline", "下架"),
    ENABLE("enable", "启用"),
    DISABLE("disable", "禁用"),
    RESET_PASSWORD("reset_password", "重置密码"),
    EXPORT("export", "导出"),
    IMPORT("import", "批量导入"),
    ARRANGE("arrange", "课程编排"),
    GRANT_PERMISSION("grant_permission", "配置权限"),
    CLEAR("clear", "清空");

    @EnumValue
    @JsonValue
    private final String code;

    /** 中文名称（用于操作日志导出等展示场景） */
    private final String label;

    /** 按编码查找枚举，不存在返回 null（用于入参枚举校验） */
    public static OperationAction fromCode(String code) {
        for (OperationAction value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }

    /** 编码转中文名称，未知编码原样返回 */
    public static String labelOf(String code) {
        OperationAction value = fromCode(code);
        return value == null ? code : value.label;
    }
}
