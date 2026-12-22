package com.yunshu.zhixue.modules.system.vo;

import lombok.Data;

/**
 * 角色关联用户数统计结果（userCount 使用 Integer，JSON 保持数字）。
 */
@Data
public class RoleUserCountVO {

    private Long roleId;

    private Integer userCount;
}
