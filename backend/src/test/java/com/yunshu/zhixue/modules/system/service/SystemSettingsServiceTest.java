package com.yunshu.zhixue.modules.system.service;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SystemSettingsServiceTest {

    private static final Long ADMIN_ID = 1L;
    private static final String IP = "127.0.0.1";

    @Mock
    private SystemSettingMapper systemSettingMapper;
    @Mock
    private AdminUserMapper adminUserMapper;
    @Mock
    private AdminOperationLogger adminOperationLogger;

    private SystemSettingsService service;

    @BeforeEach
    void setUp() {
        service = new SystemSettingsService(systemSettingMapper, adminUserMapper, adminOperationLogger, new StorageProperties());
    }

    private AdminUser user(int builtin) {
        AdminUser user = new AdminUser();
        user.setId(builtin == 1 ? 1L : 2L);
        user.setAccount(builtin == 1 ? "admin" : "yunying");
        user.setIsBuiltin(builtin);
        return user;
    }

    private SystemSetting setting() {
        SystemSetting setting = new SystemSetting();
        setting.setId(1L);
        setting.setPlatformName("云枢智学");
        return setting;
    }

    @Test
    void getForAdmin_nonBuiltinAdmin_forbidden() {
        when(adminUserMapper.selectById(2L)).thenReturn(user(0));
        BizException ex = assertThrows(BizException.class, () -> service.getForAdmin(2L));
        assertEquals(ErrorCode.FORBIDDEN, ex.getErrorCode());
        verify(systemSettingMapper, never()).selectById(any());
    }

    @Test
    void getForAdmin_builtinAdmin_returnsSettings() {
        when(adminUserMapper.selectById(ADMIN_ID)).thenReturn(user(1));
        SystemSetting setting = setting();
        setting.setPlatformDescription("平台描述");
        setting.setLogoUrl("/uploads/images/logo.png");
        when(systemSettingMapper.selectById(1L)).thenReturn(setting);

        SystemSettingVO vo = service.getForAdmin(ADMIN_ID);
        assertEquals("云枢智学", vo.platformName());
        assertEquals("平台描述", vo.platformDescription());
        assertEquals("/uploads/images/logo.png", vo.logoUrl());
        assertNull(vo.defaultAvatarUrl());
    }

    @Test
    void getPublic_createsDefaultRowWhenMissing() {
        when(systemSettingMapper.selectById(1L)).thenReturn(null, setting());
        PublicSettingsVO vo = service.getPublic();
        assertEquals("云枢智学", vo.platformName());
        assertNull(vo.logoUrl());
        verify(systemSettingMapper).insert(any(SystemSetting.class));
    }

    @Test
    void update_nonBuiltinAdmin_forbidden() {
        when(adminUserMapper.selectById(2L)).thenReturn(user(0));
        SystemSettingUpdateRequest request = new SystemSettingUpdateRequest();
        request.setPlatformName("新平台");
        BizException ex = assertThrows(BizException.class, () -> service.update(request, 2L, IP));
        assertEquals(ErrorCode.FORBIDDEN, ex.getErrorCode());
        verify(systemSettingMapper, never()).update(any(), any());
    }

    @Test
    void update_builtinAdmin_success_trimsAndLogs() {
        when(adminUserMapper.selectById(ADMIN_ID)).thenReturn(user(1));
        SystemSetting saved = setting();
        saved.setPlatformName("云枢智学新版");
        saved.setPlatformDescription("新描述");
        saved.setLogoUrl("/uploads/images/logo.png");
        when(systemSettingMapper.selectById(1L)).thenReturn(setting(), saved);

        SystemSettingUpdateRequest request = new SystemSettingUpdateRequest();
        request.setPlatformName("  云枢智学新版  ");
        request.setPlatformDescription("  新描述  ");
        request.setLogoUrl("  /uploads/images/logo.png  ");
        request.setDefaultAvatarUrl("   ");

        SystemSettingVO vo = service.update(request, ADMIN_ID, IP);
        assertEquals("云枢智学新版", vo.platformName());
        assertNull(vo.defaultAvatarUrl());
        verify(systemSettingMapper).update(any(), any());
        verify(adminOperationLogger).record(ADMIN_ID, OperationModule.SETTING, OperationAction.UPDATE, "系统设置", IP);
    }

    @Test
    void update_invalidImageUrl_throwsValidationError() {
        when(adminUserMapper.selectById(ADMIN_ID)).thenReturn(user(1));
        for (String badUrl : new String[]{"https://evil.example.com/a.png", "/uploads/../secret.txt", "/other/a.png"}) {
            SystemSettingUpdateRequest request = new SystemSettingUpdateRequest();
            request.setPlatformName("云枢智学");
            request.setLogoUrl(badUrl);
            BizException ex = assertThrows(BizException.class, () -> service.update(request, ADMIN_ID, IP));
            assertEquals(ErrorCode.VALIDATION_ERROR, ex.getErrorCode());
            assertEquals("logoUrl", ex.getErrors().get(0).field());
        }
        verify(systemSettingMapper, never()).update(any(), any());
    }

    @Test
    void update_blankPlatformName_throwsValidationError() {
        when(adminUserMapper.selectById(ADMIN_ID)).thenReturn(user(1));
        SystemSettingUpdateRequest request = new SystemSettingUpdateRequest();
        request.setPlatformName("   ");
        BizException ex = assertThrows(BizException.class, () -> service.update(request, ADMIN_ID, IP));
        assertEquals(ErrorCode.VALIDATION_ERROR, ex.getErrorCode());
        assertEquals("platformName", ex.getErrors().get(0).field());
    }
}
