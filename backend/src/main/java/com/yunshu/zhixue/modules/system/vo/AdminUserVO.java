package com.yunshu.zhixue.modules.system.vo;

import lombok.Data;

import java.util.List;

/**
 * 当前登录系统用户信息（A01 / A03 响应中的 user 对象，不包含密码哈希）。
 */
@Data
public class AdminUserVO {

    /** 系统用户 ID（JSON 输出为字符串） */
    private Long id;

    /** 登录账号 */
    private String account;

    /** 姓名 */
    private String name;

    /** 是否内置超级管理员账号 */
    private Boolean isBuiltin;

    /** 绑定的角色列表 */
    private List<AdminRoleVO> roles;
}
