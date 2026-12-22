package com.yunshu.zhixue.modules.system.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 角色列表项 / 详情（A55～A57 响应对象 RoleItem）。
 */
@Data
public class RoleItemVO {

    private Long id;

    private String name;

    private String description;

    private Boolean isBuiltin;

    /** 绑定该角色的系统用户数（Integer，JSON 保持数字） */
    private Integer userCount;

    /** 权限点编码列表（内置角色返回全部权限点编码） */
    private List<String> permissionCodes;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
