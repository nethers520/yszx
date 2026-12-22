package com.yunshu.zhixue.security;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 认证域：学员端（/api/student/**）与管理后台（/api/admin/**）账号体系完全隔离，Token 互不通用。
 */
@Getter
@RequiredArgsConstructor
public enum Realm {

    STUDENT("student", "ROLE_STUDENT"),
    ADMIN("admin", "ROLE_ADMIN");

    /** JWT 载荷中的账号类型标识 */
    private final String code;

    /** Spring Security 角色名（Realm 级隔离，后台接口的权限点另行校验） */
    private final String roleAuthority;

    public static Realm fromCode(String code) {
        for (Realm realm : values()) {
            if (realm.code.equals(code)) {
                return realm;
            }
        }
        return null;
    }
}
