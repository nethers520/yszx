package com.yunshu.zhixue.modules.system.service;

import com.yunshu.zhixue.modules.system.mapper.AdminUserMapper;
import com.yunshu.zhixue.security.AdminPermissionProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * S3 权限点加载实现：从数据库加载系统用户多角色权限点并集，
 * 由安全层的 JwtAuthenticationFilter 调用并缓存到 Redis。
 */
@Service
@RequiredArgsConstructor
public class SystemAdminPermissionProvider implements AdminPermissionProvider {

    private final AdminUserMapper adminUserMapper;

    @Override
    public Set<String> loadPermissions(Long adminUserId) {
        List<String> codes = adminUserMapper.selectPermissionCodesByUserId(adminUserId);
        return codes == null ? Set.of() : new LinkedHashSet<>(codes);
    }
}
