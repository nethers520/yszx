package com.yunshu.zhixue.modules.system.vo;

import lombok.Data;

/**
 * 批量查询用户角色时的中间结果（用户 ID + 角色简要信息）。
 */
@Data
public class UserRoleRefVO {

    private Long userId;

    private Long id;

    private String name;
}
