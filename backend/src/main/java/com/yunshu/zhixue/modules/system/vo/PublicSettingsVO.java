package com.yunshu.zhixue.modules.system.vo;

/**
 * 公共平台设置响应对象（免登录读取，供登录页、学员端外壳与浏览器标题使用）。
 */
public record PublicSettingsVO(
        String platformName,
        String platformDescription,
        String logoUrl,
        String defaultAvatarUrl) {
}
