package com.yunshu.zhixue.modules.system.vo;

import lombok.Data;

/**
 * 角色-权限点编码查询结果（批量查询用）。
 */
@Data
public class RolePermissionCodeVO {

    private Long roleId;

    private String code;
}
