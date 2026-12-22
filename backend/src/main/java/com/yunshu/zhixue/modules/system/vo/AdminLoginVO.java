package com.yunshu.zhixue.modules.system.vo;

import java.time.Instant;

/**
 * A01 后台登录响应：{ token, expiresAt, user }。
 */
public record AdminLoginVO(String token, Instant expiresAt, AdminUserVO user) {
}
