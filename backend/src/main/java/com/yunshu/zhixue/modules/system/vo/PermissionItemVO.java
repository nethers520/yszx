package com.yunshu.zhixue.modules.system.vo;

import lombok.Data;

/**
 * A60 权限点字典中的单个权限点。
 */
@Data
public class PermissionItemVO {

    private String code;

    private String actionKey;

    private String actionName;

    private Integer sortOrder;
}
