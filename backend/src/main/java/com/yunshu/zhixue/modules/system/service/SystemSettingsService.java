package com.yunshu.zhixue.modules.system.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.yunshu.zhixue.common.enums.OperationAction;
import com.yunshu.zhixue.common.enums.OperationModule;
import com.yunshu.zhixue.common.exception.BizException;
import com.yunshu.zhixue.common.exception.ErrorCode;
import com.yunshu.zhixue.config.properties.StorageProperties;
import com.yunshu.zhixue.modules.system.dto.SystemSettingUpdateRequest;
import com.yunshu.zhixue.modules.system.entity.AdminUser;
import com.yunshu.zhixue.modules.system.entity.SystemSetting;
import com.yunshu.zhixue.modules.system.mapper.AdminUserMapper;
import com.yunshu.zhixue.modules.system.mapper.SystemSettingMapper;
import com.yunshu.zhixue.modules.system.vo.PublicSettingsVO;
import com.yunshu.zhixue.modules.system.vo.SystemSettingVO;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/**
 * 系统设置：平台名称、平台描述、Logo、默认头像。
 *
 * <p>按业务方确认（Q1 选 B）：不新增权限点，管理端读写仅允许内置超级管理员（admin_users.is_builtin=1）；
 * 公共读取接口免登录，供登录页、学员端外壳与浏览器标题使用。</p>
 */
@Service
@RequiredArgsConstructor
public class SystemSettingsService {

    /** 单行配置固定主键 */
    private static final long SETTINGS_ID = 1L;
    private static final String DEFAULT_PLATFORM_NAME = "云枢智学";
    private static final String LOG_TARGET = "系统设置";

    private final SystemSettingMapper systemSettingMapper;
    private final AdminUserMapper adminUserMapper;
    private final AdminOperationLogger adminOperationLogger;
    private final StorageProperties storageProperties;

    /** 管理端读取系统设置（仅内置超级管理员） */
    public SystemSettingVO getForAdmin(Long operatorId) {
        requireBuiltinAdmin(operatorId);
        return toVO(loadSettings());
    }

    /** 公共读取平台设置（免登录） */
    public PublicSettingsVO getPublic() {
        SystemSetting setting = loadSettings();
        return new PublicSettingsVO(
                setting.getPlatformName(),
                setting.getPlatformDescription(),
                setting.getLogoUrl(),
                setting.getDefaultAvatarUrl());
    }

    /** 保存系统设置（仅内置超级管理员），写入操作日志 setting/update */
    public SystemSettingVO update(SystemSettingUpdateRequest request, Long operatorId, String clientIp) {
        requireBuiltinAdmin(operatorId);
        String platformName = request.getPlatformName().trim();
        if (platformName.isEmpty()) {
            throw BizException.validation("platformName", "请输入平台名称");
        }
        String description = trimToNull(request.getPlatformDescription());
        String logoUrl = validateImageUrl(request.getLogoUrl(), "logoUrl");
        String defaultAvatarUrl = validateImageUrl(request.getDefaultAvatarUrl(), "defaultAvatarUrl");

        loadSettings();
        systemSettingMapper.update(null, Wrappers.<SystemSetting>update()
                .eq("id", SETTINGS_ID)
                .set("platform_name", platformName)
                .set("platform_description", description)
                .set("logo_url", logoUrl)
                .set("default_avatar_url", defaultAvatarUrl));

        adminOperationLogger.record(operatorId, OperationModule.SETTING, OperationAction.UPDATE, LOG_TARGET, clientIp);
        return toVO(loadSettings());
    }

    // ---------------- 私有辅助 ----------------

    /** 仅内置超级管理员可访问系统设置 */
    private void requireBuiltinAdmin(Long adminUserId) {
        AdminUser user = adminUserId == null ? null : adminUserMapper.selectById(adminUserId);
        if (user == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        if (user.getIsBuiltin() == null || user.getIsBuiltin() != 1) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
    }

    /** 读取单行配置，配置行不存在时自动补建默认行 */
    private SystemSetting loadSettings() {
        SystemSetting setting = systemSettingMapper.selectById(SETTINGS_ID);
        if (setting != null) {
            return setting;
        }
        SystemSetting defaultSetting = new SystemSetting();
        defaultSetting.setId(SETTINGS_ID);
        defaultSetting.setPlatformName(DEFAULT_PLATFORM_NAME);
        try {
            systemSettingMapper.insert(defaultSetting);
        } catch (DuplicateKeyException ignored) {
            // 并发下由主键兜底，重新查询即可
        }
        setting = systemSettingMapper.selectById(SETTINGS_ID);
        if (setting == null) {
            setting = defaultSetting;
        }
        return setting;
    }

    /** 图片地址允许为空，或必须为本站上传接口返回的 /uploads/** 地址 */
    private String validateImageUrl(String value, String field) {
        String url = trimToNull(value);
        if (url == null) {
            return null;
        }
        String prefix = trimTrailingSlash(storageProperties.getPublicPath()) + "/";
        if (!url.startsWith(prefix) || url.contains("..") || url.contains("\\")
                || url.chars().anyMatch(Character::isWhitespace)) {
            throw BizException.validation(field, "图片地址不合法，请重新上传");
        }
        return url;
    }

    private String trimTrailingSlash(String path) {
        if (path == null) {
            return "";
        }
        return path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private SystemSettingVO toVO(SystemSetting setting) {
        return new SystemSettingVO(
                setting.getPlatformName(),
                setting.getPlatformDescription(),
                setting.getLogoUrl(),
                setting.getDefaultAvatarUrl(),
                setting.getUpdatedAt());
    }
}
