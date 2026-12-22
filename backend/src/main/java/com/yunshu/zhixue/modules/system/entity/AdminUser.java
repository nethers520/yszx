package com.yunshu.zhixue.modules.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统用户（后台人员，独立账号体系，对应 admin_users 表）。
 */
@Data
@TableName("admin_users")
public class AdminUser {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 登录账号（全局唯一，创建后不可修改） */
    private String account;

    /** 密码哈希（BCrypt） */
    private String passwordHash;

    /** 姓名 */
    private String name;

    /** 是否内置超级管理员账号：1=是（不可删除、不可禁用），0=否 */
    private Integer isBuiltin;

    /** 账号状态：enabled / disabled */
    private String status;

    /** 最近登录时间（UTC） */
    private LocalDateTime lastLoginAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
