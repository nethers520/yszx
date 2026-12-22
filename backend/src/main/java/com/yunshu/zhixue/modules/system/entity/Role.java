package com.yunshu.zhixue.modules.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 角色（roles 表）。
 */
@Data
@TableName("roles")
public class Role {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 角色名称（全局唯一） */
    private String name;

    /** 描述 */
    private String description;

    /** 是否内置：1=超级管理员（不可删除、不可修改权限），0=自定义角色 */
    private Integer isBuiltin;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
