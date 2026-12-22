package com.yunshu.zhixue.modules.system.vo;

import java.time.LocalDateTime;

/**
 * 管理端系统设置响应对象。
 */
public record SystemSettingVO(
        String platformName,
        String platformDescription,
        String logoUrl,
        String defaultAvatarUrl,
        LocalDateTime updatedAt) {
}
