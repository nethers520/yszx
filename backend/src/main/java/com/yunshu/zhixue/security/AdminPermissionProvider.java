package com.yunshu.zhixue.security;

import java.util.Set;

/**
 * 后台系统用户权限点加载接口（S3 扩展点）。
 *
 * <p>由 {@code modules/system}（B9 / B10 角色与权限）提供实现：
 * 系统用户权限 = 多角色权限点并集。实现类注册为 Spring Bean 后，
 * {@link JwtAuthenticationFilter} 会自动通过它加载并缓存权限点。</p>
 */
public interface AdminPermissionProvider {

    /**
     * 加载指定系统用户的全部权限点编码（如 {@code subject:add}）。
     */
    Set<String> loadPermissions(Long adminUserId);
}
