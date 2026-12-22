package com.yunshu.zhixue.security;

/**
 * 当前登录主体（存放在 Spring Security 上下文中）。
 *
 * @param userId 账号主键（学员 ID 或系统用户 ID，按 realm 区分）
 * @param realm  认证域
 * @param jti    Token 唯一标识，与 Redis 会话键对应（退出登录时据此撤销当前会话）
 */
public record LoginUser(Long userId, Realm realm, String jti) {
}
