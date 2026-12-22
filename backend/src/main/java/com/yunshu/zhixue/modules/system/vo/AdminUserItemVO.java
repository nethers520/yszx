package com.yunshu.zhixue.modules.system.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 系统用户列表项 / 详情（A49～A51 响应对象 AdminUserItem，不含密码哈希）。
 */
@Data
public class AdminUserItemVO {

    private Long id;

    private String account;

    private String name;

    private Boolean isBuiltin;

    /** 账号状态：enabled / disabled */
    private String status;

    private List<AdminRoleVO> roles;

    private LocalDateTime createdAt;

    private LocalDateTime lastLoginAt;
}
