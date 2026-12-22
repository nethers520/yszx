package com.yunshu.zhixue.modules.system.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yunshu.zhixue.common.dto.PageQuery;
import com.yunshu.zhixue.common.enums.OperationAction;
import com.yunshu.zhixue.common.enums.OperationModule;
import com.yunshu.zhixue.common.exception.BizException;
import com.yunshu.zhixue.common.exception.ErrorCode;
import com.yunshu.zhixue.common.response.PageResult;
import com.yunshu.zhixue.modules.system.dto.AdminUserCreateRequest;
import com.yunshu.zhixue.modules.system.dto.AdminUserUpdateRequest;
import com.yunshu.zhixue.modules.system.entity.AdminUser;
import com.yunshu.zhixue.modules.system.entity.AdminUserRole;
import com.yunshu.zhixue.modules.system.entity.Role;
import com.yunshu.zhixue.modules.system.mapper.AdminUserMapper;
import com.yunshu.zhixue.modules.system.mapper.AdminUserRoleMapper;
import com.yunshu.zhixue.modules.system.mapper.RoleMapper;
import com.yunshu.zhixue.modules.system.vo.AdminUserItemVO;
import com.yunshu.zhixue.modules.system.vo.DeletedVO;
import com.yunshu.zhixue.modules.system.vo.ResetPasswordVO;
import com.yunshu.zhixue.modules.system.vo.UserRoleRefVO;
import com.yunshu.zhixue.modules.system.vo.UserStatusVO;
import com.yunshu.zhixue.security.Realm;
import com.yunshu.zhixue.security.SessionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SystemUserServiceTest {

    private static final Long OPERATOR_ID = 1L;
    private static final String IP = "127.0.0.1";

    @Mock
    private AdminUserMapper adminUserMapper;
    @Mock
    private AdminUserRoleMapper adminUserRoleMapper;
    @Mock
    private RoleMapper roleMapper;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private SessionManager sessionManager;
    @Mock
    private AdminOperationLogger adminOperationLogger;

    private SystemUserService service;

    @BeforeEach
    void setUp() {
        service = new SystemUserService(adminUserMapper, adminUserRoleMapper, roleMapper,
                passwordEncoder, sessionManager, adminOperationLogger);
        when(passwordEncoder.encode(any())).thenReturn("encoded-hash");
    }

    private AdminUser user(Long id, String account, int builtin, String status) {
        AdminUser user = new AdminUser();
        user.setId(id);
        user.setAccount(account);
        user.setName("用户" + id);
        user.setIsBuiltin(builtin);
        user.setStatus(status);
        user.setPasswordHash("old-hash");
        return user;
    }

    private Role role(Long id, int builtin) {
        Role role = new Role();
        role.setId(id);
        role.setName(builtin == 1 ? "超级管理员" : "运营人员");
        role.setIsBuiltin(builtin);
        return role;
    }

    private AdminUserCreateRequest createRequest(List<Long> roleIds, String status) {
        AdminUserCreateRequest request = new AdminUserCreateRequest();
        request.setAccount("yunying");
        request.setName("运营小王");
        request.setPassword("Abc12345");
        request.setRoleIds(roleIds);
        request.setStatus(status);
        return request;
    }

    private AdminUserUpdateRequest updateRequest(List<Long> roleIds, String status) {
        AdminUserUpdateRequest request = new AdminUserUpdateRequest();
        request.setName("新姓名");
        request.setRoleIds(roleIds);
        request.setStatus(status);
        return request;
    }

    @Test
    void create_success_encodesPasswordAndWritesRelationsAndLog() {
        when(adminUserMapper.selectCount(any())).thenReturn(0L);
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(role(2L, 0)));
        when(adminUserMapper.insert(any(AdminUser.class))).thenAnswer(invocation -> {
            AdminUser inserted = invocation.getArgument(0);
            inserted.setId(10L);
            return 1;
        });
        AdminUser saved = user(10L, "yunying", 0, "enabled");
        when(adminUserMapper.selectById(10L)).thenReturn(saved);
        when(adminUserMapper.selectRolesByUserId(10L)).thenReturn(List.of(roleVO(2L, "运营人员")));

        AdminUserItemVO result = service.create(createRequest(List.of(2L, 2L), null), OPERATOR_ID, IP);

        assertEquals(10L, result.getId());
        assertEquals("yunying", result.getAccount());
        assertFalse(result.getIsBuiltin());
        assertEquals("enabled", result.getStatus());
        assertEquals(1, result.getRoles().size());
        verify(adminUserMapper).insert(any(AdminUser.class));
        org.mockito.ArgumentCaptor<AdminUser> insertedCaptor = org.mockito.ArgumentCaptor.forClass(AdminUser.class);
        verify(adminUserMapper).insert(insertedCaptor.capture());
        assertEquals("encoded-hash", insertedCaptor.getValue().getPasswordHash());
        // 重复的角色 ID 去重后只插入一条绑定
        verify(adminUserRoleMapper).insert(any(AdminUserRole.class));
        verify(adminOperationLogger).record(OPERATOR_ID, OperationModule.USER, OperationAction.CREATE, "系统用户 yunying", IP);
    }

    @Test
    void create_duplicateAccount_throwsAccountExists() {
        when(adminUserMapper.selectCount(any())).thenReturn(1L);
        BizException ex = assertThrows(BizException.class,
                () -> service.create(createRequest(List.of(2L), "enabled"), OPERATOR_ID, IP));
        assertEquals(ErrorCode.ACCOUNT_EXISTS, ex.getErrorCode());
        verify(adminUserMapper, never()).insert(any(AdminUser.class));
    }

    @Test
    void create_unknownRole_throwsValidationError() {
        when(adminUserMapper.selectCount(any())).thenReturn(0L);
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(role(2L, 0)));
        BizException ex = assertThrows(BizException.class,
                () -> service.create(createRequest(List.of(2L, 99L), "enabled"), OPERATOR_ID, IP));
        assertEquals(ErrorCode.VALIDATION_ERROR, ex.getErrorCode());
        verify(adminUserMapper, never()).insert(any(AdminUser.class));
    }

    @Test
    void update_builtinAccount_changeRoleOrDisable_rejected() {
        when(adminUserMapper.selectById(1L)).thenReturn(user(1L, "admin", 1, "enabled"));
        when(roleMapper.selectBatchIds(any())).thenAnswer(invocation -> {
            java.util.Collection<Long> ids = invocation.getArgument(0);
            return ids.stream().map(id -> role(id, id == 1L ? 1 : 0)).toList();
        });
        when(roleMapper.selectOne(any())).thenReturn(role(1L, 1));

        // 试图修改内置账号的角色
        BizException ex1 = assertThrows(BizException.class,
                () -> service.update(1L, updateRequest(List.of(2L), "enabled"), 2L, IP));
        assertEquals(ErrorCode.BUILTIN_USER_PROTECTED, ex1.getErrorCode());

        // 试图禁用内置账号
        BizException ex2 = assertThrows(BizException.class,
                () -> service.update(1L, updateRequest(List.of(1L), "disabled"), 2L, IP));
        assertEquals(ErrorCode.BUILTIN_USER_PROTECTED, ex2.getErrorCode());
    }

    @Test
    void update_disableSelf_rejected() {
        when(adminUserMapper.selectById(2L)).thenReturn(user(2L, "yunying", 0, "enabled"));
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(role(2L, 0)));
        BizException ex = assertThrows(BizException.class,
                () -> service.update(2L, updateRequest(List.of(2L), "disabled"), 2L, IP));
        assertEquals(ErrorCode.CANNOT_OPERATE_SELF, ex.getErrorCode());
    }

    @Test
    void update_nonBuiltin_disable_replacesRolesEvictsCacheAndRevokesSessions() {
        AdminUser existing = user(5L, "yunying", 0, "enabled");
        AdminUser updated = user(5L, "yunying", 0, "disabled");
        updated.setName("新姓名");
        when(adminUserMapper.selectById(5L)).thenReturn(existing, updated);
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(role(3L, 0)));
        when(adminUserMapper.selectRolesByUserId(5L)).thenReturn(List.of(roleVO(3L, "内容运营")));

        AdminUserItemVO result = service.update(5L, updateRequest(List.of(3L), "disabled"), OPERATOR_ID, IP);

        assertEquals("disabled", result.getStatus());
        verify(adminUserRoleMapper).delete(any());
        verify(adminUserRoleMapper).insert(any(AdminUserRole.class));
        verify(sessionManager).evictAdminPermissions(5L);
        verify(sessionManager).revokeAllSessions(Realm.ADMIN, 5L);
        verify(adminOperationLogger).record(OPERATOR_ID, OperationModule.USER, OperationAction.UPDATE, "系统用户 yunying", IP);
    }

    @Test
    void updateStatus_sameStatus_isIdempotentWithoutLog() {
        when(adminUserMapper.selectById(5L)).thenReturn(user(5L, "yunying", 0, "enabled"));
        UserStatusVO result = service.updateStatus(5L, "enabled", OPERATOR_ID, IP);
        assertEquals("enabled", result.status());
        verify(adminUserMapper, never()).update(any(), any());
        verify(adminOperationLogger, never()).record(anyLong(), any(), any(), any(), any());
    }

    @Test
    void updateStatus_disable_revokesSessionsAndLogs() {
        when(adminUserMapper.selectById(5L)).thenReturn(user(5L, "yunying", 0, "enabled"));
        UserStatusVO result = service.updateStatus(5L, "disabled", OPERATOR_ID, IP);
        assertEquals("disabled", result.status());
        verify(sessionManager).revokeAllSessions(Realm.ADMIN, 5L);
        verify(sessionManager).evictAdminPermissions(5L);
        verify(adminOperationLogger).record(OPERATOR_ID, OperationModule.USER, OperationAction.DISABLE, "系统用户 yunying", IP);
    }

    @Test
    void updateStatus_disableBuiltinOrSelf_rejected() {
        when(adminUserMapper.selectById(1L)).thenReturn(user(1L, "admin", 1, "enabled"));
        BizException ex1 = assertThrows(BizException.class, () -> service.updateStatus(1L, "disabled", 2L, IP));
        assertEquals(ErrorCode.BUILTIN_USER_PROTECTED, ex1.getErrorCode());

        when(adminUserMapper.selectById(2L)).thenReturn(user(2L, "yunying", 0, "enabled"));
        BizException ex2 = assertThrows(BizException.class, () -> service.updateStatus(2L, "disabled", 2L, IP));
        assertEquals(ErrorCode.CANNOT_OPERATE_SELF, ex2.getErrorCode());
    }

    @Test
    void resetPassword_updatesHashRevokesSessionsAndLogs() {
        when(adminUserMapper.selectById(5L)).thenReturn(user(5L, "yunying", 0, "enabled"));
        ResetPasswordVO result = service.resetPassword(5L, "NewPass123", OPERATOR_ID, IP);
        assertTrue(result.reset());
        verify(sessionManager).revokeAllSessions(Realm.ADMIN, 5L);
        verify(adminOperationLogger).record(OPERATOR_ID, OperationModule.USER, OperationAction.RESET_PASSWORD, "系统用户 yunying", IP);
    }

    @Test
    void delete_builtinOrSelf_rejected() {
        when(adminUserMapper.selectById(1L)).thenReturn(user(1L, "admin", 1, "enabled"));
        BizException ex1 = assertThrows(BizException.class, () -> service.delete(1L, 2L, IP));
        assertEquals(ErrorCode.BUILTIN_USER_PROTECTED, ex1.getErrorCode());

        when(adminUserMapper.selectById(2L)).thenReturn(user(2L, "yunying", 0, "enabled"));
        BizException ex2 = assertThrows(BizException.class, () -> service.delete(2L, 2L, IP));
        assertEquals(ErrorCode.CANNOT_OPERATE_SELF, ex2.getErrorCode());
    }

    @Test
    void delete_normalUser_removesRelationsAndUser() {
        when(adminUserMapper.selectById(5L)).thenReturn(user(5L, "yunying", 0, "enabled"));
        DeletedVO result = service.delete(5L, OPERATOR_ID, IP);
        assertTrue(result.deleted());
        verify(adminUserRoleMapper).delete(any());
        verify(adminUserMapper).deleteById(5L);
        verify(sessionManager).revokeAllSessions(Realm.ADMIN, 5L);
        verify(adminOperationLogger).record(OPERATOR_ID, OperationModule.USER, OperationAction.DELETE, "系统用户 yunying", IP);
    }

    @Test
    void delete_notFound_throwsUserNotFound() {
        when(adminUserMapper.selectById(99L)).thenReturn(null);
        BizException ex = assertThrows(BizException.class, () -> service.delete(99L, OPERATOR_ID, IP));
        assertEquals(ErrorCode.USER_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void list_mapsRolesInBatch() {
        AdminUser u1 = user(1L, "admin", 1, "enabled");
        AdminUser u2 = user(2L, "yunying", 0, "disabled");
        Page<AdminUser> page = Page.of(1, 10);
        page.setRecords(List.of(u1, u2));
        page.setTotal(2);
        when(adminUserMapper.selectPage(any(), any())).thenReturn(page);

        UserRoleRefVO ref1 = new UserRoleRefVO();
        ref1.setUserId(1L);
        ref1.setId(1L);
        ref1.setName("超级管理员");
        UserRoleRefVO ref2 = new UserRoleRefVO();
        ref2.setUserId(2L);
        ref2.setId(2L);
        ref2.setName("运营人员");
        when(adminUserMapper.selectRolesByUserIds(any())).thenReturn(List.of(ref1, ref2));

        PageResult<AdminUserItemVO> result = service.list("yun", new PageQuery());

        assertEquals(2, result.getList().size());
        assertEquals(2L, result.getTotal());
        assertEquals("超级管理员", result.getList().get(0).getRoles().get(0).getName());
        assertEquals("运营人员", result.getList().get(1).getRoles().get(0).getName());
        assertTrue(result.getList().get(1).getIsBuiltin() == false);
        verify(adminUserMapper).selectRolesByUserIds(eq(List.of(1L, 2L)));
    }

    private com.yunshu.zhixue.modules.system.vo.AdminRoleVO roleVO(Long id, String name) {
        com.yunshu.zhixue.modules.system.vo.AdminRoleVO vo = new com.yunshu.zhixue.modules.system.vo.AdminRoleVO();
        vo.setId(id);
        vo.setName(name);
        return vo;
    }
}
