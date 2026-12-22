package com.yunshu.zhixue.modules.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统设置（system_settings 表，单行配置，固定 id=1）。
 */
@Data
@TableName("system_settings")
public class SystemSetting {

    @TableId(type = IdType.INPUT)
    private Long id;

    /** 平台名称（显示在浏览器标题和页面 Logo 旁） */
    private String platformName;

    /** 平台描述 */
    private String platformDescription;

    /** 平台 Logo 图片地址（NULL 表示使用默认渐变图标） */
    private String logoUrl;

    /** 默认头像图片地址（用户未设置头像时显示） */
    private String defaultAvatarUrl;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
