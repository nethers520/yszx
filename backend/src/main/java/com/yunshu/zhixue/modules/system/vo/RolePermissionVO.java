package com.yunshu.zhixue.modules.system.vo;

import java.util.List;

/**
 * A58 配置角色权限响应：{ roleId, permissionCodes }。
 */
public record RolePermissionVO(Long roleId, List<String> permissionCodes) {
}
