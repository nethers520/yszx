package com.yunshu.zhixue.modules.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统用户-角色关联（admin_user_roles 表，支持多角色）。
 */
@Data
@TableName("admin_user_roles")
public class AdminUserRole {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long adminUserId;

    private Long roleId;

    private LocalDateTime createdAt;
}
