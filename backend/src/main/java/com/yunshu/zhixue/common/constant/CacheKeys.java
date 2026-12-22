package com.yunshu.zhixue.common.constant;

/**
 * Redis 缓存键统一约定（前缀 yszx:，避免与其他应用冲突）。
 */
public final class CacheKeys {

    private CacheKeys() {
    }

    private static final String PREFIX = "yszx:";

    /** 登录会话：yszx:session:{realm}:{userId}:{jti}，TTL = Token 剩余有效期 */
    public static String session(String realm, Long userId, String jti) {
        return PREFIX + "session:" + realm + ":" + userId + ":" + jti;
    }

    /** 某账号全部会话的匹配模式（用于禁用 / 改密 / 重置密码后使全部会话失效） */
    public static String sessionPattern(String realm, Long userId) {
        return PREFIX + "session:" + realm + ":" + userId + ":*";
    }

    /** 后台系统用户权限点集合缓存：yszx:perms:admin:{userId}（JSON 数组） */
    public static String adminPermissions(Long adminUserId) {
        return PREFIX + "perms:admin:" + adminUserId;
    }
}
