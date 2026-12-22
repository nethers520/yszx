package com.yunshu.zhixue.modules.system.vo;

import lombok.Data;

/**
 * 角色简要信息（A01 / A03 响应中的 roles 元素）。
 */
@Data
public class AdminRoleVO {

    /** 角色 ID（JSON 输出为字符串） */
    private Long id;

    /** 角色名称 */
    private String name;
}
