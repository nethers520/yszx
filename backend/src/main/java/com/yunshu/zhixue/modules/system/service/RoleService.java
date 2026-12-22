package com.yunshu.zhixue.modules.system.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yunshu.zhixue.common.dto.PageQuery;
import com.yunshu.zhixue.common.enums.OperationAction;
import com.yunshu.zhixue.common.enums.OperationModule;
import com.yunshu.zhixue.common.exception.BizException;
import com.yunshu.zhixue.common.exception.ErrorCode;
import com.yunshu.zhixue.common.response.PageResult;
import com.yunshu.zhixue.common.util.PageUtils;
import com.yunshu.zhixue.modules.system.dto.RoleSaveRequest;
import com.yunshu.zhixue.modules.system.entity.AdminUserRole;
import com.yunshu.zhixue.modules.system.entity.Permission;
import com.yunshu.zhixue.modules.system.entity.Role;
import com.yunshu.zhixue.modules.system.entity.RolePermission;
import com.yunshu.zhixue.modules.system.mapper.AdminUserRoleMapper;
import com.yunshu.zhixue.modules.system.mapper.PermissionMapper;
import com.yunshu.zhixue.modules.system.mapper.RoleMapper;
import com.yunshu.zhixue.modules.system.mapper.RolePermissionMapper;
import com.yunshu.zhixue.modules.system.vo.DeletedVO;
import com.yunshu.zhixue.modules.system.vo.PermissionDictVO;
import com.yunshu.zhixue.modules.system.vo.PermissionItemVO;
import com.yunshu.zhixue.modules.system.vo.PermissionModuleVO;
import com.yunshu.zhixue.modules.system.vo.RoleItemVO;
import com.yunshu.zhixue.modules.system.vo.RolePermissionCodeVO;
import com.yunshu.zhixue.modules.system.vo.RolePermissionVO;
import com.yunshu.zhixue.modules.system.vo.RoleUserCountVO;
import com.yunshu.zhixue.security.SessionManager;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * B10 角色与权限管理（A55～A60）。
 */
@Service
@RequiredArgsConstructor
public class RoleService {

    private final RoleMapper roleMapper;
    private final PermissionMapper permissionMapper;
    private final RolePermissionMapper rolePermissionMapper;
    private final AdminUserRoleMapper adminUserRoleMapper;
    private final SessionManager sessionManager;
    private final AdminOperationLogger adminOperationLogger;

    /** A55 角色列表（含关联用户数与权限点编码） */
    public PageResult<RoleItemVO> list(PageQuery pageQuery) {
        Page<Role> page = roleMapper.selectPage(PageUtils.toPage(pageQuery), Wrappers.<Role>query().orderByAsc("id"));
        List<Role> roles = page.getRecords();
        if (roles.isEmpty()) {
            return PageResult.of(List.of(), (int) page.getCurrent(), (int) page.getSize(), page.getTotal());
        }
        List<Long> roleIds = roles.stream().map(Role::getId).toList();
        List<String> allCodes = listAllPermissions().stream().map(Permission::getCode).toList();

        Map<Long, Integer> userCountMap = new HashMap<>();
        for (RoleUserCountVO count : roleMapper.selectUserCountsByRoleIds(roleIds)) {
            userCountMap.put(count.getRoleId(), count.getUserCount() == null ? 0 : count.getUserCount());
        }
        Map<Long, List<String>> codesMap = new HashMap<>();
        for (RolePermissionCodeVO ref : roleMapper.selectPermissionCodesByRoleIds(roleIds)) {
            codesMap.computeIfAbsent(ref.getRoleId(), key -> new ArrayList<>()).add(ref.getCode());
        }

        List<RoleItemVO> items = roles.stream()
                .map(role -> toItemVO(role,
                        userCountMap.getOrDefault(role.getId(), 0),
                        isBuiltin(role) ? allCodes : codesMap.getOrDefault(role.getId(), List.of())))
                .toList();
        return PageResult.of(items, (int) page.getCurrent(), (int) page.getSize(), page.getTotal());
    }

    /** A56 新增角色（初始未配置任何权限） */
    public RoleItemVO create(RoleSaveRequest request, Long operatorId, String clientIp) {
        String name = request.getName().trim();
        if (roleMapper.selectCount(Wrappers.<Role>query().eq("name", name)) > 0) {
            throw new BizException(ErrorCode.ROLE_NAME_EXISTS);
        }
        Role role = new Role();
        role.setName(name);
        role.setDescription(trimToNull(request.getDescription()));
        role.setIsBuiltin(0);
        try {
            roleMapper.insert(role);
        } catch (DuplicateKeyException ex) {
            // 并发下由唯一约束 uk_roles_name 兜底
            throw new BizException(ErrorCode.ROLE_NAME_EXISTS);
        }
        adminOperationLogger.record(operatorId, OperationModule.ROLE, OperationAction.CREATE, target(name), clientIp);
        return loadRoleItem(roleMapper.selectById(role.getId()));
    }

    /** A57 编辑角色（内置角色不可编辑） */
    public RoleItemVO update(Long roleId, RoleSaveRequest request, Long operatorId, String clientIp) {
        Role role = requireRole(roleId);
        if (isBuiltin(role)) {
            throw new BizException(ErrorCode.BUILTIN_ROLE_PROTECTED);
        }
        String name = request.getName().trim();
        if (roleMapper.selectCount(Wrappers.<Role>query().eq("name", name).ne("id", roleId)) > 0) {
            throw new BizException(ErrorCode.ROLE_NAME_EXISTS);
        }
        try {
            roleMapper.update(null, Wrappers.<Role>update()
                    .eq("id", roleId)
                    .set("name", name)
                    .set("description", trimToNull(request.getDescription())));
        } catch (DuplicateKeyException ex) {
            throw new BizException(ErrorCode.ROLE_NAME_EXISTS);
        }
        adminOperationLogger.record(operatorId, OperationModule.ROLE, OperationAction.UPDATE, target(name), clientIp);
        return loadRoleItem(roleMapper.selectById(roleId));
    }

    /** A58 配置角色权限：事务内整体替换 role_permissions，并失效拥有该角色的系统用户权限缓存 */
    @Transactional
    public RolePermissionVO updatePermissions(Long roleId, List<String> permissionCodes, Long operatorId, String clientIp) {
        Role role = requireRole(roleId);
        if (isBuiltin(role)) {
            throw new BizException(ErrorCode.BUILTIN_ROLE_PROTECTED);
        }
        List<Permission> allPermissions = listAllPermissions();
        Map<String, Permission> permissionByCode = allPermissions.stream()
                .collect(Collectors.toMap(Permission::getCode, Function.identity()));

        LinkedHashSet<String> requestedCodes = new LinkedHashSet<>();
        if (permissionCodes != null) {
            for (String code : permissionCodes) {
                if (code == null || !permissionByCode.containsKey(code)) {
                    throw BizException.validation("permissionCodes", "权限点编码不存在：" + code);
                }
                requestedCodes.add(code);
            }
        }
        // 按权限点排序号生成规范顺序（去重后）
        List<String> canonicalCodes = allPermissions.stream()
                .map(Permission::getCode)
                .filter(requestedCodes::contains)
                .toList();

        rolePermissionMapper.delete(Wrappers.<RolePermission>query().eq("role_id", roleId));
        for (String code : canonicalCodes) {
            RolePermission relation = new RolePermission();
            relation.setRoleId(roleId);
            relation.setPermissionId(permissionByCode.get(code).getId());
            rolePermissionMapper.insert(relation);
        }

        for (Long userId : adminUserRoleMapper.selectUserIdsByRoleId(roleId)) {
            sessionManager.evictAdminPermissions(userId);
        }
        adminOperationLogger.record(operatorId, OperationModule.ROLE, OperationAction.GRANT_PERMISSION,
                target(role.getName()) + "（" + canonicalCodes.size() + " 项权限）", clientIp);
        return new RolePermissionVO(roleId, canonicalCodes);
    }

    /** A59 删除角色（内置角色 / 仍有系统用户绑定时不可删除） */
    @Transactional
    public DeletedVO delete(Long roleId, Long operatorId, String clientIp) {
        Role role = requireRole(roleId);
        if (isBuiltin(role)) {
            throw new BizException(ErrorCode.BUILTIN_ROLE_PROTECTED);
        }
        long boundUsers = adminUserRoleMapper.selectCount(Wrappers.<AdminUserRole>query().eq("role_id", roleId));
        if (boundUsers > 0) {
            throw new BizException(ErrorCode.ROLE_IN_USE);
        }
        rolePermissionMapper.delete(Wrappers.<RolePermission>query().eq("role_id", roleId));
        roleMapper.deleteById(roleId);

        adminOperationLogger.record(operatorId, OperationModule.ROLE, OperationAction.DELETE, target(role.getName()), clientIp);
        return new DeletedVO(true);
    }

    /** A60 权限点字典（按模块分组，按排序号升序） */
    public PermissionDictVO permissionDict() {
        LinkedHashMap<String, PermissionModuleVO> modules = new LinkedHashMap<>();
        for (Permission permission : listAllPermissions()) {
            PermissionModuleVO module = modules.computeIfAbsent(permission.getModuleKey(), key -> {
                PermissionModuleVO vo = new PermissionModuleVO();
                vo.setModuleKey(key);
                vo.setModuleName(permission.getModuleName());
                vo.setPermissions(new ArrayList<>());
                return vo;
            });
            PermissionItemVO item = new PermissionItemVO();
            item.setCode(permission.getCode());
            item.setActionKey(permission.getActionKey());
            item.setActionName(permission.getActionName());
            item.setSortOrder(permission.getSortOrder());
            module.getPermissions().add(item);
        }
        return new PermissionDictVO(new ArrayList<>(modules.values()));
    }

    // ---------------- 私有辅助 ----------------

    private List<Permission> listAllPermissions() {
        return permissionMapper.selectList(Wrappers.<Permission>query()
                .orderByAsc("sort_order")
                .orderByAsc("id"));
    }

    private Role requireRole(Long roleId) {
        Role role = roleMapper.selectById(roleId);
        if (role == null) {
            throw new BizException(ErrorCode.ROLE_NOT_FOUND);
        }
        return role;
    }

    private boolean isBuiltin(Role role) {
        return role.getIsBuiltin() != null && role.getIsBuiltin() == 1;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String target(String roleName) {
        return "角色「" + roleName + "」";
    }

    private RoleItemVO loadRoleItem(Role role) {
        List<String> codes;
        if (isBuiltin(role)) {
            codes = listAllPermissions().stream().map(Permission::getCode).toList();
        } else {
            codes = roleMapper.selectPermissionCodesByRoleIds(List.of(role.getId())).stream()
                    .map(RolePermissionCodeVO::getCode)
                    .toList();
        }
        int userCount = Math.toIntExact(adminUserRoleMapper.selectCount(
                Wrappers.<AdminUserRole>query().eq("role_id", role.getId())));
        return toItemVO(role, userCount, codes);
    }

    private RoleItemVO toItemVO(Role role, int userCount, List<String> permissionCodes) {
        RoleItemVO vo = new RoleItemVO();
        vo.setId(role.getId());
        vo.setName(role.getName());
        vo.setDescription(role.getDescription());
        vo.setIsBuiltin(isBuiltin(role));
        vo.setUserCount(userCount);
        vo.setPermissionCodes(permissionCodes == null ? List.of() : permissionCodes);
        vo.setCreatedAt(role.getCreatedAt());
        vo.setUpdatedAt(role.getUpdatedAt());
        return vo;
    }
}
