package com.yunshu.zhixue.modules.system.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * A58 配置角色权限请求体。
 */
@Data
public class RolePermissionUpdateRequest {

    /** 权限点编码列表（可为空数组；每个编码必须存在于 permissions.code，重复项自动去重） */
    @NotNull(message = "权限点列表不能为空")
    private List<String> permissionCodes;
}
