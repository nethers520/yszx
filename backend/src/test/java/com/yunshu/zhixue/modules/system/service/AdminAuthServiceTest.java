package com.yunshu.zhixue.modules.system.service;

import com.yunshu.zhixue.common.enums.OperationAction;
import com.yunshu.zhixue.common.enums.OperationModule;
import com.yunshu.zhixue.common.enums.OperationResult;
import com.yunshu.zhixue.common.exception.BizException;
import com.yunshu.zhixue.common.exception.ErrorCode;
import com.yunshu.zhixue.modules.system.dto.AdminLoginRequest;
import com.yunshu.zhixue.modules.system.entity.AdminUser;
import com.yunshu.zhixue.modules.system.mapper.AdminUserMapper;
import com.yunshu.zhixue.modules.system.vo.AdminLoginVO;
import com.yunshu.zhixue.modules.system.vo.AdminMeVO;
import com.yunshu.zhixue.modules.system.vo.AdminRoleVO;
import com.yunshu.zhixue.security.JwtTokenService;
import com.yunshu.zhixue.security.LoginUser;
import com.yunshu.zhixue.security.Realm;
import com.yunshu.zhixue.security.SessionManager;
import com.yunshu.zhixue.support.audit.OperationLogRecorder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminAuthServiceTest {

    private static final String RAW_PASSWORD = "admin123";

    @Mock
    private AdminUserMapper adminUserMapper;
    @Mock
    private JwtTokenService jwtTokenService;
    @Mock
    private SessionManager sessionManager;
    @Mock
    private OperationLogRecorder operationLogRecorder;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private AdminAuthService service;

    @BeforeEach
    void setUp() {
        service = new AdminAuthService(adminUserMapper, jwtTokenService, sessionManager,
                passwordEncoder, operationLogRecorder);
    }

    private AdminUser buildUser(String status) {
        AdminUser user = new AdminUser();
        user.setId(1L);
        user.setAccount("admin");
        user.setName("系统管理员");
        user.setPasswordHash(passwordEncoder.encode(RAW_PASSWORD));
        user.setIsBuiltin(1);
        user.setStatus(status);
        return user;
    }

    private AdminLoginRequest request(String account, String password) {
        AdminLoginRequest request = new AdminLoginRequest();
        request.setAccount(account);
        request.setPassword(password);
        return request;
    }

    private AdminRoleVO superAdminRole() {
        AdminRoleVO role = new AdminRoleVO();
        role.setId(1L);
        role.setName("超级管理员");
        return role;
    }

    @Test
    void login_success_returnsTokenAndWritesSessionAndLog() {
        AdminUser user = buildUser("enabled");
        when(adminUserMapper.selectOne(any())).thenReturn(user);
        when(adminUserMapper.selectRolesByUserId(1L)).thenReturn(List.of(superAdminRole()));
        Instant expiresAt = Instant.parse("2026-12-21T12:00:00Z");
        when(jwtTokenService.issue(Realm.ADMIN, 1L))
                .thenReturn(new JwtTokenService.IssuedToken("jwt-token", "jti-1", expiresAt, Duration.ofHours(12)));

        AdminLoginVO result = service.login(request("  admin  ", RAW_PASSWORD), "127.0.0.1");

        assertEquals("jwt-token", result.token());
        assertEquals(expiresAt, result.expiresAt());
        assertEquals(1L, result.user().getId());
        assertEquals("admin", result.user().getAccount());
        assertTrue(result.user().getIsBuiltin());
        assertEquals(1, result.user().getRoles().size());

        verify(adminUserMapper).updateById(any(AdminUser.class));
        verify(sessionManager).saveSession(Realm.ADMIN, 1L, "jti-1", Duration.ofHours(12));

        ArgumentCaptor<OperationLogRecorder.Command> captor = ArgumentCaptor.forClass(OperationLogRecorder.Command.class);
        verify(operationLogRecorder).record(captor.capture());
        OperationLogRecorder.Command command = captor.getValue();
        assertEquals(1L, command.operatorAdminId());
        assertEquals("admin", command.operatorAccount());
        assertEquals(OperationModule.AUTH, command.module());
        assertEquals(OperationAction.LOGIN, command.action());
        assertEquals(OperationResult.SUCCESS, command.result());
    }

    @Test
    void login_wrongPassword_throwsInvalidCredentialsAndLogsFailure() {
        when(adminUserMapper.selectOne(any())).thenReturn(buildUser("enabled"));

        BizException ex = assertThrows(BizException.class, () -> service.login(request("admin", "wrong-pass"), "10.0.0.1"));
        assertEquals(ErrorCode.INVALID_CREDENTIALS, ex.getErrorCode());
        assertEquals("账号或密码错误", ex.getMessage());

        ArgumentCaptor<OperationLogRecorder.Command> captor = ArgumentCaptor.forClass(OperationLogRecorder.Command.class);
        verify(operationLogRecorder).record(captor.capture());
        assertEquals(OperationResult.FAILURE, captor.getValue().result());
        assertEquals("admin", captor.getValue().operatorAccount());
        verify(sessionManager, never()).saveSession(any(), any(), any(), any());
    }

    @Test
    void login_accountNotFound_throwsInvalidCredentialsAndLogsSubmittedAccount() {
        when(adminUserMapper.selectOne(any())).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> service.login(request("ghost", "any-pass"), "10.0.0.1"));
        assertEquals(ErrorCode.INVALID_CREDENTIALS, ex.getErrorCode());

        ArgumentCaptor<OperationLogRecorder.Command> captor = ArgumentCaptor.forClass(OperationLogRecorder.Command.class);
        verify(operationLogRecorder).record(captor.capture());
        assertNull(captor.getValue().operatorAdminId());
        assertEquals("ghost", captor.getValue().operatorAccount());
        assertEquals("", captor.getValue().operatorName());
        assertEquals(OperationResult.FAILURE, captor.getValue().result());
    }

    @Test
    void login_disabledAccount_throwsAccountDisabled() {
        when(adminUserMapper.selectOne(any())).thenReturn(buildUser("disabled"));

        BizException ex = assertThrows(BizException.class, () -> service.login(request("admin", RAW_PASSWORD), "10.0.0.1"));
        assertEquals(ErrorCode.ACCOUNT_DISABLED, ex.getErrorCode());
        assertEquals("账号已被禁用，请联系管理员", ex.getMessage());
        verify(sessionManager, never()).saveSession(any(), any(), any(), any());
    }

    @Test
    void me_returnsUserAndPermissions() {
        when(adminUserMapper.selectById(1L)).thenReturn(buildUser("enabled"));
        when(adminUserMapper.selectRolesByUserId(1L)).thenReturn(List.of(superAdminRole()));
        when(adminUserMapper.selectPermissionCodesByUserId(1L)).thenReturn(List.of("dashboard:view", "subject:view"));

        AdminMeVO result = service.me(1L);

        assertEquals("admin", result.user().getAccount());
        assertFalse(result.user().getRoles().isEmpty());
        assertEquals(List.of("dashboard:view", "subject:view"), result.permissions());
    }

    @Test
    void me_userNotFound_throwsUserNotFound() {
        when(adminUserMapper.selectById(99L)).thenReturn(null);
        BizException ex = assertThrows(BizException.class, () -> service.me(99L));
        assertEquals(ErrorCode.USER_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void logout_revokesCurrentSession() {
        service.logout(new LoginUser(1L, Realm.ADMIN, "jti-1"));
        verify(sessionManager).revokeSession(Realm.ADMIN, 1L, "jti-1");
    }

    @Test
    void logout_studentRealm_rejected() {
        BizException ex = assertThrows(BizException.class,
                () -> service.logout(new LoginUser(1L, Realm.STUDENT, "jti-1")));
        assertEquals(ErrorCode.UNAUTHORIZED, ex.getErrorCode());
    }
}
