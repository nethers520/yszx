package com.yunshu.zhixue.modules.system.vo;

import lombok.Data;

import java.util.List;

/**
 * A60 权限点字典中的模块分组。
 */
@Data
public class PermissionModuleVO {

    private String moduleKey;

    private String moduleName;

    private List<PermissionItemVO> permissions;
}
