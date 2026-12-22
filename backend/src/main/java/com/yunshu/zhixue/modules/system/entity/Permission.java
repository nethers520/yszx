package com.yunshu.zhixue.modules.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 权限点（permissions 表，系统预置数据，不提供增删改）。
 */
@Data
@TableName("permissions")
public class Permission {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 权限点编码：{module_key}:{action_key}，如 subject:add */
    private String code;

    private String moduleKey;

    private String moduleName;

    private String actionKey;

    private String actionName;

    private Integer sortOrder;

    private LocalDateTime createdAt;
}
