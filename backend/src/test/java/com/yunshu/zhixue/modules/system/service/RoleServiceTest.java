package com.yunshu.zhixue.modules.system.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yunshu.zhixue.common.dto.PageQuery;
import com.yunshu.zhixue.common.enums.OperationAction;
import com.yunshu.zhixue.common.enums.OperationModule;
import com.yunshu.zhixue.common.exception.BizException;
import com.yunshu.zhixue.common.exception.ErrorCode;
import com.yunshu.zhixue.common.response.PageResult;
import com.yunshu.zhixue.modules.system.dto.RoleSaveRequest;
import com.yunshu.zhixue.modules.system.entity.Permission;
import com.yunshu.zhixue.modules.system.entity.Role;
import com.yunshu.zhixue.modules.system.entity.RolePermission;
import com.yunshu.zhixue.modules.system.mapper.AdminUserRoleMapper;
import com.yunshu.zhixue.modules.system.mapper.PermissionMapper;
import com.yunshu.zhixue.modules.system.mapper.RoleMapper;
import com.yunshu.zhixue.modules.system.mapper.RolePermissionMapper;
import com.yunshu.zhixue.modules.system.vo.DeletedVO;
import com.yunshu.zhixue.modules.system.vo.PermissionDictVO;
import com.yunshu.zhixue.modules.system.vo.RoleItemVO;
import com.yunshu.zhixue.modules.system.vo.RolePermissionCodeVO;
import com.yunshu.zhixue.modules.system.vo.RolePermissionVO;
import com.yunshu.zhixue.modules.system.vo.RoleUserCountVO;
import com.yunshu.zhixue.security.SessionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RoleServiceTest {

    private static final Long OPERATOR_ID = 1L;
    private static final String IP = "127.0.0.1";

    @Mock
    private RoleMapper roleMapper;
    @Mock
    private PermissionMapper permissionMapper;
    @Mock
    private RolePermissionMapper rolePermissionMapper;
    @Mock
    private AdminUserRoleMapper adminUserRoleMapper;
    @Mock
    private SessionManager sessionManager;
    @Mock
    private AdminOperationLogger adminOperationLogger;

    private RoleService service;

    @BeforeEach
    void setUp() {
        service = new RoleService(roleMapper, permissionMapper, rolePermissionMapper,
                adminUserRoleMapper, sessionManager, adminOperationLogger);
    }

    private Role role(Long id, String name, int builtin) {
        Role role = new Role();
        role.setId(id);
        role.setName(name);
        role.setDescription("desc");
        role.setIsBuiltin(builtin);
        return role;
    }

    private Permission permission(long id, String code, String moduleKey, String moduleName,
                                  String actionKey, String actionName, int sortOrder) {
        Permission p = new Permission();
        p.setId(id);
        p.setCode(code);
        p.setModuleKey(moduleKey);
        p.setModuleName(moduleName);
        p.setActionKey(actionKey);
        p.setActionName(actionName);
        p.setSortOrder(sortOrder);
        return p;
    }

    private List<Permission> samplePermissions() {
        return List.of(
                permission(2, "subject:view", "subject", "学科管理", "view", "查看", 2),
                permission(3, "subject:add", "subject", "学科管理", "add", "新增", 3),
                permission(4, "subject:edit", "subject", "学科管理", "edit", "编辑", 4),
                permission(44, "role:view", "role", "角色管理", "view", "查看", 44));
    }

    @Test
    void create_success_logsCreate() {
        when(roleMapper.selectCount(any())).thenReturn(0L);
        when(roleMapper.insert(any(Role.class))).thenAnswer(invocation -> {
            Role r = invocation.getArgument(0);
            r.setId(3L);
            return 1;
        });
        when(roleMapper.selectById(3L)).thenReturn(role(3L, "运营人员", 0));
        when(roleMapper.selectPermissionCodesByRoleIds(any())).thenReturn(List.of());
        when(adminUserRoleMapper.selectCount(any())).thenReturn(0L);

        RoleSaveRequest request = new RoleSaveRequest();
        request.setName(" 运营人员 ");
        request.setDescription(" 负责内容运营 ");
        RoleItemVO result = service.create(request, OPERATOR_ID, IP);

        assertEquals("运营人员", result.getName());
        assertTrue(result.getPermissionCodes().isEmpty());
        verify(adminOperationLogger).record(OPERATOR_ID, OperationModule.ROLE, OperationAction.CREATE, "角色「运营人员」", IP);
    }

    @Test
    void create_duplicateName_throwsRoleNameExists() {
        when(roleMapper.selectCount(any())).thenReturn(1L);
        RoleSaveRequest request = new RoleSaveRequest();
        request.setName("运营人员");
        BizException ex = assertThrows(BizException.class, () -> service.create(request, OPERATOR_ID, IP));
        assertEquals(ErrorCode.ROLE_NAME_EXISTS, ex.getErrorCode());
    }

    @Test
    void update_builtinRole_rejected() {
        when(roleMapper.selectById(1L)).thenReturn(role(1L, "超级管理员", 1));
        RoleSaveRequest request = new RoleSaveRequest();
        request.setName("超级管理员2");
        BizException ex = assertThrows(BizException.class, () -> service.update(1L, request, OPERATOR_ID, IP));
        assertEquals(ErrorCode.BUILTIN_ROLE_PROTECTED, ex.getErrorCode());
    }

    @Test
    void updatePermissions_dedupesAndKeepsCanonicalOrder_evictsAffectedUsers() {
        when(roleMapper.selectById(2L)).thenReturn(role(2L, "运营人员", 0));
        when(permissionMapper.selectList(any())).thenReturn(samplePermissions());
        when(adminUserRoleMapper.selectUserIdsByRoleId(2L)).thenReturn(List.of(5L, 6L));

        RolePermissionVO result = service.updatePermissions(2L,
                List.of("subject:edit", "subject:view", "subject:edit"), OPERATOR_ID, IP);

        assertEquals(List.of("subject:view", "subject:edit"), result.permissionCodes());
        verify(rolePermissionMapper, times(2)).insert(any(RolePermission.class));
        verify(sessionManager).evictAdminPermissions(5L);
        verify(sessionManager).evictAdminPermissions(6L);
        verify(adminOperationLogger).record(OPERATOR_ID, OperationModule.ROLE, OperationAction.GRANT_PERMISSION,
                "角色「运营人员」（2 项权限）", IP);
    }

    @Test
    void updatePermissions_invalidCode_throwsValidationError() {
        when(roleMapper.selectById(2L)).thenReturn(role(2L, "运营人员", 0));
        when(permissionMapper.selectList(any())).thenReturn(samplePermissions());
        BizException ex = assertThrows(BizException.class,
                () -> service.updatePermissions(2L, List.of("subject:view", "unknown:code"), OPERATOR_ID, IP));
        assertEquals(ErrorCode.VALIDATION_ERROR, ex.getErrorCode());
        verify(rolePermissionMapper, never()).delete(any());
    }

    @Test
    void updatePermissions_emptyList_clearsPermissions() {
        when(roleMapper.selectById(2L)).thenReturn(role(2L, "运营人员", 0));
        when(permissionMapper.selectList(any())).thenReturn(samplePermissions());
        when(adminUserRoleMapper.selectUserIdsByRoleId(2L)).thenReturn(List.of());
        RolePermissionVO result = service.updatePermissions(2L, List.of(), OPERATOR_ID, IP);
        assertTrue(result.permissionCodes().isEmpty());
        verify(rolePermissionMapper).delete(any());
        verify(rolePermissionMapper, never()).insert(any(RolePermission.class));
    }

    @Test
    void updatePermissions_builtinRole_rejected() {
        when(roleMapper.selectById(1L)).thenReturn(role(1L, "超级管理员", 1));
        BizException ex = assertThrows(BizException.class,
                () -> service.updatePermissions(1L, List.of("subject:view"), OPERATOR_ID, IP));
        assertEquals(ErrorCode.BUILTIN_ROLE_PROTECTED, ex.getErrorCode());
    }

    @Test
    void delete_builtinRole_rejected() {
        when(roleMapper.selectById(1L)).thenReturn(role(1L, "超级管理员", 1));
        BizException ex = assertThrows(BizException.class, () -> service.delete(1L, OPERATOR_ID, IP));
        assertEquals(ErrorCode.BUILTIN_ROLE_PROTECTED, ex.getErrorCode());
    }

    @Test
    void delete_roleInUse_throwsRoleInUse() {
        when(roleMapper.selectById(2L)).thenReturn(role(2L, "运营人员", 0));
        when(adminUserRoleMapper.selectCount(any())).thenReturn(2L);
        BizException ex = assertThrows(BizException.class, () -> service.delete(2L, OPERATOR_ID, IP));
        assertEquals(ErrorCode.ROLE_IN_USE, ex.getErrorCode());
        verify(roleMapper, never()).deleteById(anyLong());
    }

    @Test
    void delete_unusedRole_removesRolePermissionsAndRole() {
        when(roleMapper.selectById(2L)).thenReturn(role(2L, "运营人员", 0));
        when(adminUserRoleMapper.selectCount(any())).thenReturn(0L);
        DeletedVO result = service.delete(2L, OPERATOR_ID, IP);
        assertTrue(result.deleted());
        verify(rolePermissionMapper).delete(any());
        verify(roleMapper).deleteById(2L);
        verify(adminOperationLogger).record(OPERATOR_ID, OperationModule.ROLE, OperationAction.DELETE, "角色「运营人员」", IP);
    }

    @Test
    void permissionDict_groupsByModuleInOrder() {
        when(permissionMapper.selectList(any())).thenReturn(samplePermissions());
        PermissionDictVO dict = service.permissionDict();
        assertEquals(2, dict.modules().size());
        assertEquals("subject", dict.modules().get(0).getModuleKey());
        assertEquals("学科管理", dict.modules().get(0).getModuleName());
        assertEquals(3, dict.modules().get(0).getPermissions().size());
        assertEquals("subject:view", dict.modules().get(0).getPermissions().get(0).getCode());
        assertEquals("role", dict.modules().get(1).getModuleKey());
    }

    @Test
    void list_includesUserCountAndCodes_builtinGetsAllPermissions() {
        Page<Role> page = Page.of(1, 10);
        page.setRecords(List.of(role(1L, "超级管理员", 1), role(2L, "运营人员", 0)));
        page.setTotal(2);
        when(roleMapper.selectPage(any(), any())).thenReturn(page);
        when(permissionMapper.selectList(any())).thenReturn(samplePermissions());

        RoleUserCountVO count1 = new RoleUserCountVO();
        count1.setRoleId(1L);
        count1.setUserCount(1);
        RoleUserCountVO count2 = new RoleUserCountVO();
        count2.setRoleId(2L);
        count2.setUserCount(3);
        when(roleMapper.selectUserCountsByRoleIds(any())).thenReturn(List.of(count1, count2));

        RolePermissionCodeVO code = new RolePermissionCodeVO();
        code.setRoleId(2L);
        code.setCode("subject:view");
        when(roleMapper.selectPermissionCodesByRoleIds(any())).thenReturn(List.of(code));

        PageResult<RoleItemVO> result = service.list(new PageQuery());

        assertEquals(2, result.getList().size());
        RoleItemVO builtin = result.getList().get(0);
        assertEquals(1, builtin.getUserCount());
        assertEquals(4, builtin.getPermissionCodes().size());
        RoleItemVO custom = result.getList().get(1);
        assertEquals(3, custom.getUserCount());
        assertEquals(List.of("subject:view"), custom.getPermissionCodes());
    }
}
